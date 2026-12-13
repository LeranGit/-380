package rail380.server;

import java.lang.ref.WeakReference;
import net.minecraft.class_243;
import net.minecraft.class_2743;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import rail380.app.Stations;
import rail380.geometry.Route;

/** Outward-moving belts on the four narrow flights. Only the rider receives
 * motion. Vanilla stair physics and the normal station floor supply the rise. */
final class Escalators {
    private Escalators() {}
    private record Flight(double x,double halfWidth,double start,double end,
                          double base,double top,int steps,double entry,double exit) {
        boolean supports(double offset,double height,double distance) {
            if(Math.abs(offset-x)>halfWidth || distance<entry || distance>=exit)return false;
            // The leading edge of a standing player's footprint touches the
            // next riser before the player's centre does. Never move a rider
            // walking on the lower concourse beneath the inclined flight.
            double at=(distance+.30-start)*steps/(end-start);
            double rise=(top-base)/steps;
            int step=Math.clamp(Math.round((height-base)/rise),0,steps);
            // Riser positions are float32 in the packed collision mesh.
            // Accept either tread within a centimetre of a transition.
            return Math.abs(height-(base+rise*step))<.04 &&
                   (step==0 || at>=step-1-.02) && (step==steps || at<=step+.02);
        }
    }
    // art/forecourt.py sheltered_flight and art/hall.py transverse_stair.
    private static final Flight PLAZA=new Flight(89.4,.48,29.5,40.5,-4.39,1.11,22,28.65,41.95);
    private static final Flight HALL=new Flight(54.3,.41,17.5,32.5,1.11,8.61,38,16.45,34.2);
    private static WeakReference<Route> current=new WeakReference<>(null);
    private static Route.Pose origin;
    private static double cos,sin;
    static boolean tick(class_3222 player,class_3218 world,Route route) {
        if(route==null || player.method_51469()!=world || !player.method_5805() ||
           player.method_7325() || player.method_5854()!=null || !player.method_24828() ||
           player.method_5715() || player.method_31549().field_7479 || player.method_6113() ||
           player.method_5799() || player.method_6128())return false;
        if(current.get()!=route || route.shuttle){
            current=new WeakReference<>(route);
            origin=route.shuttle?Stations.site(route,Stations.nearest(route,player.method_23317(),player.method_23321())):Stations.valid(route)?route.at(102):null;
            if(origin!=null){
                double angle=Math.toRadians(origin.yaw());
                cos=Math.cos(angle);sin=Math.sin(angle);
            }
        }
        if(origin==null)return false;
        double dx=player.method_23317()-origin.x(),dz=player.method_23321()-origin.z();
        double x=dx*cos+dz*sin, z=dz*cos-dx*sin, height=player.method_23318()-origin.y();
        if(!PLAZA.supports(x,height,Math.abs(z)) && !HALL.supports(x,height,Math.abs(z)))return false;
        // 1.4 m/s at 20 ticks/s. Keep the normal downward settling velocity
        // on the ground. A crouch relinquishes control immediately.
        double speed=Math.copySign(.070,z);
        var impulse=new class_243(-speed*sin,-.0784,speed*cos);
        player.field_13987.method_14364(new class_2743(player.method_5628(),impulse));
        return true;
    }
}
