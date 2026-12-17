package rail380.app;

import rail380.app.Passenger.Place;

/** Directional admission. Crossing a real sill, not standing in the volume,
 * is the event. Large warps, flying, a neighbouring floor and exits do not
 * constitute an entry. Use the intersection of the segment and the sill. */
public final class Entrance {
    private Entrance(){}
    public static boolean crosses(Place from,Place to,double x,double y,double z,double halfWidth){
        if(from==null||from.x()<=x||to.x()>x)return false;
        double dx=from.x()-to.x(),dz=to.z()-from.z(),dy=to.y()-from.y();
        if(dx*dx+dz*dz>4||Math.abs(dy)>1.5)return false;
        double f=(from.x()-x)/dx;
        double level=from.y()+f*dy-y;
        return level>=-.20&&level<2.18&&Math.abs(from.z()+f*dz-z)<halfWidth;
    }
}
