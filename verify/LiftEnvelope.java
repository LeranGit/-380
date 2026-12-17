import java.util.*;
import net.minecraft.class_2350.class_2351;
import net.minecraft.class_238;
import net.minecraft.class_259;
import net.minecraft.class_265;
import rail380.app.*;
import rail380.geometry.Route;
import rail380.server.Platform;
import static rail380.app.LiftMotion.*;

/** Real Minecraft collision primitives, no client or live world. Verify
 * the lift mesh independently of the route walker and test client scripts. */
public final class LiftEnvelope {
    static final double R=.3,H=1.8,EPS=1e-6;
    static int count;
    static boolean local;
    static Route.Pose site;
    static double co,si;
    static java.lang.reflect.Method apply;
    static void frame(Frame f)throws Exception{
        if(local)check(receive(f.packet()),"packet");
        else apply.invoke(null,f);
    }
    static void check(boolean c,String why){if(!c)throw new AssertionError(why+" site="+site+" client="+local);}
    static class_238 box(double x,double y,double z,double X,double Y,double Z){
        return new class_238(site.x()+co*x-si*z,site.y()+y,site.z()+si*x+co*z,
                             site.x()+co*X-si*Z,site.y()+Y,site.z()+si*X+co*Z);
    }
    static boolean sample(double x,double y,double z){
        return !Platform.shapes(local,box(x-.001,y-.001,z-.001,x+.001,y+.001,z+.001),List.of()).isEmpty();
    }
    static double drop(double x,double y,double z,double d){
        var body=box(x-R,y,z-R,x+R,y+H,z+R);
        var sweep=box(x-R,y+d-.001,z-R,x+R,y+H+.001,z+R);
        return class_259.method_1085(class_2351.valueOf("Y"),body,Platform.shapes(local,sweep,List.of()),d);
    }
    static boolean step(double x,double y,double z,double dx,double dz){
        var body=box(x-R,y,z-R,x+R,y+H,z+R);
        var sweep=box(Math.min(x,x+dx)-R,y-.005,Math.min(z,z+dz)-R,
                Math.max(x,x+dx)+R,y+H+.005,Math.max(z,z+dz)+R);
        var surfaces=Platform.shapes(local,sweep,List.of());
        double dxw=co*dx-si*dz,dzw=si*dx+co*dz;
        return Math.abs(dxw-class_259.method_1085(class_2351.valueOf("X"),body,surfaces,dxw))<EPS&&
                Math.abs(dzw-class_259.method_1085(class_2351.valueOf("Z"),body,surfaces,dzw))<EPS;
    }
    public static void main(String[] args)throws Exception{
        apply=Platform.class.getDeclaredMethod("lift",Frame.class);
        apply.setAccessible(true);
        for(int yaw=0;yaw<360;yaw+=90){
            var line=Line.shuttle("A",15.75,80.125,-16.25,yaw);
            for(boolean client:new boolean[]{false,true}){
                local=client;
                Platform.sync(local,line.route(),line.opposite().route(),false,0,false);
                for(int station=0;station<3;station++){
                    site=Stations.site(line.route(),station);
                    co=Math.rint(Math.cos(Math.toRadians(site.yaw())));
                    si=Math.rint(Math.sin(Math.toRadians(site.yaw())));
                    for(int id=2*station;id<2*station+2;id++){
                        double z=side(id);
                        for(int floor=0;floor<2;floor++){
                            double y=storey(floor);int mm=floor==0?BOTTOM:TOP;
                            frame(new Frame(id,mm,0,IDLE,false));
                            check(!step(46,y+.02,z,-3,0),"shut door admits walker");
                            check(sample(44.679,y+1,z),"landing leaf absent");
                            frame(new Frame(id,mm,OPEN_STEPS,OPEN,false));
                            check(!sample(44.679,y+1,z),"open landing contains invisible barrier");
                            check(sample(44.50,y+.001,z),"aligned sill has no support");
                            for(double delta:new double[]{-.54,-.31,0,.31,.54}){
                                check(step(46,y+.025,z+delta,-3,0),"open landing denies walker "+delta+" floor "+floor);
                                check(step(43,y+.025,z+delta,3,0),"can't walk back into lobby "+delta);
                                check(Math.abs(drop(43,y+.45,z+delta,-.8)-(.017-.45))<EPS,"cabin floor height");
                                check(Math.abs(drop(44.60,y+.45,z+delta,-.8))<.45,"sill unsupported");
                                count++;
                            }
                        }
                        var f=new Frame(id,4860,0,UP,false);
                        frame(f);
                        check(sample(44.679,LOWER+1,z)&&sample(44.679,UPPER+1,z),"midshaft unlocked a landing");
                        check(!sample(44.59,f.height()-.003,z),"floating sill midshaft");
                        check(sample(44.50,f.height()+1,z),"cab moved without locked leaf");
                        check(Math.abs(drop(43,f.height()+.45,z,-.8)-(.017-.45))<EPS,"moving floor height");
                        frame(LiftMotion.idle(id));
                    }
                }
                Platform.sync(local,null,false,0);
            }
        }
        System.out.printf(Locale.ROOT,"LiftEnvelope PASS: %d bidirectional open walking and support checks, 6 shafts x 2 floors x 4 headings x 2 layers; locked other/moving doors%n",count);
    }
}

