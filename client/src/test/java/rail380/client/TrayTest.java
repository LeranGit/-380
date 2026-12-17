package rail380.client;

import java.util.Arrays;
import java.util.List;
import rail380.app.Service;
import rail380.app.Seating;
import rail380.app.Line;
import rail380.app.Playback;
import rail380.app.Protocol;

/** Always use the rendered seat centres. This catches changes to seat pitch or offset. */
public final class TrayTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    private static final class Limit implements Tray.Sink {
        final int facing;
        int vertices;
        double near=Double.POSITIVE_INFINITY;
        Limit(int facing){this.facing=facing;}
        public void put(double x,double y,double z,int argb){
            check(Double.isFinite(x+y+z)&&(argb>>>24)==255&&(argb&0xffffff)!=0);
            near=Math.min(near,z*facing);
            vertices++;
        }
    }
    private static void selection(RollingStock stock,Line line){
        int count=0;
        Service t=new Service(line);
        var observer=new Playback();
        observer.accept(Protocol.route(line,1),0);
        for(int car=1;car<=8;car++){
            t.coach(car);
            int facing=Seating.facing(car,t.reverse());
            var chairs=stock.get("A").car(8-car).seats(facing);
            boolean head=car==1||car==8;
            check(chairs.length==Seating.rows(car)*Seating.letters(car).length());
            for(int n=1;n<=5*Seating.rows(car);n++)if(Seating.valid(car,n)){
                count++;
                t.sit(n);
                var seated=t.sample(1,count,64,true);
                double x=Seating.x(car,n),z=Seating.z(car,n,facing);
                check(Arrays.stream(chairs).filter(c->Math.abs(c.x()-x)<.002&&Math.abs(c.z()-z)<.002).count()==1);
                check(t.toggleTable());
                for(int j=0;j<Tray.STROKE;j++)t.tickTable();
                int lane=car&1;
                byte[] message=Protocol.state(seated.atLane(lane),null,null,
                        lane==0?t.tableCode():0,lane==1?t.tableCode():0);
                observer.accept(message,count*50_000_000L);
                check(observer.sample().equals(seated.atLane(lane)));
                check(observer.tableSeat(lane)==n&&observer.tableStep(lane)==Tray.STROKE
                        &&observer.tableCoach(lane)==car&&observer.tableCode(1-lane)==0);
                // The lowered panel must reach the exact same local position in
                // the textured model and the server's spatial queries.
                double hinge=Tray.hinge(car,n,facing);
                boolean[] visual={false},solid={false};
                Tray.draw((a,b,c,rgb)->{
                    if(Math.abs(a-x)<.173 && Math.abs(b-Tray.HEIGHT)<.015
                            && (hinge-c)*facing>.16&&(hinge-c)*facing<.26)visual[0]=true;
                },chairs,head,Tray.STROKE,n,facing,x,2.55,z+.05*facing);
                int sign=car<=4?1:-1;
                double target=(hinge-.18*facing)*sign;
                StockGeometry.tables((a,b,c,A,B,C)->{
                    if(x*sign>=a&&x*sign<=A&&b<=Tray.HEIGHT&&B>=Tray.HEIGHT&&c<=target&&C>=target)
                        solid[0]=true;
                },8-car,n,Tray.STROKE,target-.005,target+.005,t.reverse());
                check(visual[0]&&solid[0]);
                check(t.stand(p->true));
                var stand=t.sample(1,count,64,true);
                double delta=seated.side()-stand.side();
                double pitch=Math.toDegrees(Math.atan2(2.55-1.606,Math.abs(delta)));
                for(double axis:new double[]{-90,0,90,180}){
                    double yaw=axis-Math.copySign(90,delta);
                    check(SeatTarget.pick(stand,axis,0,yaw,pitch)==n);
                    check(SeatTarget.pick(stand,axis,0,yaw,-pitch)==0);
                    check(SeatTarget.pick(seated,axis,0,yaw,pitch)==0);
                }
            }
        }
        check(count==552);
        System.out.println("Seat targeting PASS: 552 cushions, four headings, live seat IDs, matching tray meshes and collision");
    }
    public static void main(String[] args){
        Line line=Line.shuttle("A",0,64,0,0);
        Service[] services={new Service(line),new Service(line.opposite())};
        var observer=new Playback();
        observer.accept(Protocol.route(line,1),0);
        long now=0;
        var stock=new RollingStock();
        selection(stock,line);
        check(!services[0].toggleTable());
        for(int lane=0;lane<2;lane++)for(int car=1;car<=8;car++){
            Service current=services[lane];
            current.coach(car);
            var seated=current.sample(1,0,7,false).atLane(lane);
            boolean head=car==1||car==8;
            int facing=Seating.facing(car,current.reverse());
            int front=Seating.number(car,0)+5*facing;
            double ownX=Seating.x(car,front),ownZ=Seating.z(car,front,facing);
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
                    var chairs=stock.get(variant).car(8-car).seats(facing);
                    var own=Arrays.stream(chairs).filter(c->Math.abs(c.x()-ownX)<.002
                            &&Math.abs(c.z()-ownZ)<.002).toArray(Upholstery.Seat[]::new);
                    check(own.length==1);
                    Limit limit=new Limit(facing);
                    double z=(seated.along()-Service.coachOffset(car))*(car>4?-1:1);
                    Tray.draw(limit,own,head,t,0,facing,own[0].x(),2.55,z);
                    check(limit.vertices>0&&limit.vertices%4==0);
                    check(limit.near-z*facing>.29&&limit.near-z*facing<.95);
                    if(t==Tray.STROKE)check(Math.abs(limit.near-(Tray.hinge(car,0,facing)*facing-Tray.DEPTH))<.002);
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
