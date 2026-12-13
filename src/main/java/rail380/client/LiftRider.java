package rail380.client;

import net.minecraft.class_1657;
import rail380.app.LiftMotion;
import rail380.geometry.Route;

/** Keep the local passenger aligned to the latest car position even when
 * the vanilla armour-stand tracker coalesces several position changes. */
final class LiftRider {
    static void follow(class_1657 player,Route route){
        var seat=player.method_5854();
        if(route==null||seat==null)return;
        for(int i=0;i<(route.shuttle?6:2);i++){
            var f=LiftMotion.view(i);
            if(f.mount()<=0||seat.method_5628()!=f.mount())continue;
            var p=rail380.app.Stations.site(route,i/2);
            double a=Math.toRadians(p.yaw()),c=Math.cos(a),s=Math.sin(a);
            seat.method_5814(p.x()+c*f.riderX()-s*f.z(),p.y()+f.riderY()+f.offset(),p.z()+s*f.riderX()+c*f.z());
            seat.method_24201(player);
            return;
        }
    }
}
