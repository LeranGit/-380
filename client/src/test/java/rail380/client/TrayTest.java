package rail380.client;

import java.util.Arrays;
import java.util.List;
import rail380.app.Service;
import rail380.geometry.Route;

/** Always use the rendered seat centres. This catches changes to seat pitch or offset. */
public final class TrayTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    private static Service.Sample ride(int lane,int coach,int mount,double walk){
        return new Service.Sample(1,0,false,0,0,Service.State.RUNNING,mount,false,coach,false,lane,walk);
    }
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
        Route line=new Route(List.of(new Route.Point(0,0,0),new Route.Point(0,0,80000)));
        Tray.Motion motion=new Tray.Motion();
        var stock=new RollingStock();
        check(!motion.toggle(line,ride(0,0,9,-1)));
        check(!motion.toggle(line,ride(0,4,0,-1)));
        for(int lane=0;lane<2;lane++)for(int car=1;car<=8;car++){
            var seated=ride(lane,car,7,-1);
            var walking=ride(lane,car,7,seated.along());
            boolean head=car==1||car==8;
            check(!motion.toggle(line,walking));
            check(motion.toggle(line,seated));
            for(int t=0;t<=Tray.STROKE;t++){
                check(motion.position(line,lane,car)==t);
                check(motion.position(line,1-lane,car)==0);
                check(motion.position(line,lane,9-car)==0);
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
                motion.tick(line,seated);
            }
            check(motion.toggle(line,seated));
            for(int i=0;i<5;i++)motion.tick(line,seated);
            check(motion.toggle(line,seated));motion.tick(line,seated);
            check(motion.position(line,lane,car)==Tray.STROKE-4);
            for(int i=0;i<Tray.STROKE;i++)motion.tick(line,walking);
            check(motion.position(line,lane,car)==0);
            motion.toggle(line,seated);motion.tick(line,seated);
            motion.tick(line,ride(lane,car,8,-1));
            check(motion.position(line,lane,car)==0);
        }
        System.out.println("Tray PASS: 832 rendered positions, reversal, stow, mount and lane isolation");
    }
}
