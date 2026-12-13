package rail380.client;

import java.util.Arrays;
import java.util.List;
import rail380.app.Service;
import rail380.app.Line;
import rail380.app.Playback;
import rail380.app.Protocol;

/** Always use the rendered seat centres. This catches changes to seat pitch or offset. */
public final class TrayTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    private static final class Limit implements Tray.Sink {
        int vertices;
        double near=Double.POSITIVE_INFINITY;
        public void put(double x,double y,double z,int argb){
            check(Double.isFinite(x+y+z)&&(argb>>>24)==255&&(argb&0xffffff)!=0);
            near=Math.min(near,z);
            vertices++;
        }
    }
    public static void main(String[] args){
        Line line=Line.shuttle("A",0,64,0,0);
        Service[] services={new Service(line),new Service(line.opposite())};
        var observer=new Playback();
        observer.accept(Protocol.route(line,1),0);
        long now=0;
        var stock=new RollingStock();
        check(!services[0].toggleTable());
        for(int lane=0;lane<2;lane++)for(int car=1;car<=8;car++){
            Service current=services[lane];
            current.coach(car);
            var seated=current.sample(1,0,7,false).atLane(lane);
            boolean head=car==1||car==8;
            check(current.toggleTable());
            for(int t=0;t<=Tray.STROKE;t++){
                var packet=Protocol.state(current.sample(1,++now,false,false),null,null,
                        services[0].tableCode(),services[1].tableCode());
                observer.accept(packet,now*50_000_000L);
                check(observer.tableStep(lane)==t);
                check(observer.tableCoach(lane)==(t==0?0:car));
                check(observer.tableCoach(1-lane)==0);
                check(observer.sample().mount()==0);
                for(String variant:List.of("A","B","C","D")){
                    var chairs=stock.get(variant).car(8-car).seats();
                    var own=Arrays.stream(chairs).filter(c->Tray.own(head,c.x(),c.z())).toArray(Upholstery.Seat[]::new);
                    check(own.length==1);
                    Limit limit=new Limit();
                    double z=(seated.along()-Service.coachOffset(car))*(car>4?-1:1);
                    Tray.draw(limit,own,head,t,own[0].x(),2.55,z);
                    check(limit.vertices>0&&limit.vertices%4==0);
                    check(limit.near-z>.31&&limit.near-z<.95);
                    if(t==Tray.STROKE)check(Math.abs(limit.near-(own[0].z()-.424+Tray.REAR-Tray.DEPTH))<1e-6);
                }
                current.tickTable();
            }
            check(current.toggleTable());
            for(int i=0;i<5;i++)current.tickTable();
            check(current.toggleTable());current.tickTable();
            check(current.tableStep()==Tray.STROKE-4);
            current.walk(0,0,pos->true);
            check(current.walk(1,current.route.at(current.seatS(false)).yaw(),pos->true));
            check(!current.toggleTable());
            for(int i=0;i<Tray.STROKE;i++)current.tickTable();
            check(current.tableStep()==0 && current.tableCoach()==0);
            current.sit();check(current.toggleTable());current.tickTable();
            current.coach(0);check(current.tableCode()==0);
        }
        // Two different seat numbers at once, with a live door in the same update.
        services[0].passage().tick(rail380.app.Gangway.at(2));
        var two=Protocol.state(services[0].sample(1,++now,false,false),services[0].passage(),null,0x3c,0x81);
        observer.accept(two,now*50_000_000L);
        check(observer.tableStep(0)==12 && observer.tableCoach(1)==8 && observer.passage(0)[2]>0);
        for(int invalid:new int[]{0x10,0x0a,0x1d,0x91}){
            byte[] bad=two.clone();bad[bad.length-1]=(byte)invalid;
            try{Protocol.readState(bad);throw new AssertionError("corrupt table code");}
            catch(IllegalArgumentException expected){}
        }
        observer.accept(Protocol.state(services[0].sample(1,++now,false,false)),now*50_000_000L);
        check(observer.tableCode(0)==0 && observer.tableCode(1)==0);
        System.out.println("Tray PASS: 832 rendered positions, reversal, stow, mount and lane isolation");
    }
}
