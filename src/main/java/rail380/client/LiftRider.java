package rail380.client;

import net.minecraft.class_1657;
import net.minecraft.class_1937;
import rail380.app.LiftMotion;
import rail380.app.Passenger;
import rail380.app.Stations;
import rail380.geometry.Route;

/** Only the short vertical component follows the server's platform. Input,
 * yaw, horizontal collision and movement packets stay vanilla. */
final class LiftRider {
    static void follow(class_1657 p,Route route){
        if(route==null||p.method_5854()!=null||p.method_7325()||!p.method_5805()
            ||!p.method_37908().method_27983().equals(class_1937.field_25179))return;
        for(int i=0;i<LiftMotion.CAR_COUNT;i++)if(LiftMotion.atRoute(route,i)){
            var f=LiftMotion.view(i);
            if(!f.rider())continue;
            var site=LiftMotion.room(Stations.site(route,LiftMotion.station(i)),i);
            var q=Passenger.local(site,p.method_23317(),p.method_23318(),p.method_23321());
            if(!LiftMotion.inCabin(q.x(),q.z()-f.z())||q.y()<LiftMotion.storey(i,0)-.40||q.y()>LiftMotion.storey(i,1)+.75)continue;
            var speed=p.method_18798();
            p.method_18800(speed.field_1352,0,speed.field_1350);
            p.method_5814(p.method_23317(),site.y()+f.floorTop(),p.method_23321());
            p.method_24830(true);
            p.field_6017=0;
            return;
        }
    }
}
