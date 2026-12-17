package rail380.server;
import net.minecraft.*;
import rail380.app.Washrooms;
import rail380.geometry.Route;
import java.util.WeakHashMap;

/** Cosmetic hand-wash with the server's actual sightline; like a fixture use
 * but does not place water, consume/generate items, or alter tickets. */
final class StationWater {
    private StationWater(){}
    private static final WeakHashMap<class_3222,Long> previous=new WeakHashMap<>();
    static boolean rinse(class_3218 w,class_3222 p,Route.Pose station,Washrooms.Tap tap,class_243 gaze){
        var eye=new class_243(p.method_23317(),p.method_23320(),p.method_23321());
        double t=tap.distance();
        var target=new class_243(eye.field_1352+gaze.field_1352*t,
                eye.field_1351+gaze.field_1351*t,eye.field_1350+gaze.field_1350*t);
        if(w.method_17742(new class_3959(eye,target,class_3959.class_3960.field_17558,
                class_3959.class_242.field_1348,p)).method_17783()!=class_239.class_240.field_1333)return false;
        long now=w.method_8510(),last=previous.getOrDefault(p,now-20);
        if(now>=last&&now-last<12)return false;
        var kind=class_7923.field_41180.method_10223(class_2960.method_60655("minecraft","splash"));
        if(!(kind instanceof class_2394 particle))return false;
        var a=tap.outlet();
        double c=Math.cos(Math.toRadians(station.yaw())),s=Math.sin(Math.toRadians(station.yaw()));
        int viewers=w.method_14199(particle,station.x()+a.x()*c-a.z()*s,station.y()+a.y()-.093,
                                   station.z()+a.x()*s+a.z()*c,13,.023,.070,.023,.008);
        if(viewers==0)return false;
        previous.put(p,now);
        p.method_17356(class_3414.method_47908(class_2960.method_60655("minecraft","block.water.ambient")),
                class_3419.field_15248,.32f,1.23f);
        return true;
    }
}
