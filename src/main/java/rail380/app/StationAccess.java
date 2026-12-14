package rail380.app;

import rail380.app.LocalStation.*;
import rail380.app.Passenger.Place;

/**
 * Shared source of truth for station-space operations. The generous envelope
 * cheaply excludes open line; it is never the definition of a ticket gate,
 * a physical platform or a volume to be excavated.
 */
public final class StationAccess {
    private StationAccess(){}
    public static final int BACK=-40,FRONT=320,HALF=176,RECALL=360;
    public static boolean vicinity(double x,double z,double margin){
        return x>BACK-margin&&x<FRONT+margin&&Math.abs(z)<HALF+margin;
    }
    public static boolean ticket(Place at,Layout hall){
        var p=hall.anchor(Spot.TICKET);
        return Math.abs(at.y()-p.y())<1.6&&Math.hypot(at.x()-p.x(),at.z()-p.z())<3.5;
    }
    /** Include contact on the sill or a normal jump, never the storey above. */
    public static boolean level(Place p,Point at){
        return p.y()>=at.y()-.20 && p.y()<at.y()+2.18;
    }
    public static boolean gate(Place p,Point gate){
        return level(p,gate)&&Math.abs(p.z()-gate.z())<2.2&&Math.abs(p.x()-gate.x())<1.9;
    }
    public static boolean restricted(Place p,Layout l){
        var gate=l.anchor(Spot.SECURITY);
        // A public mezzanine over the same x/z or a gallery underneath it
        // isn't a rail platform; only these actual floors are controlled.
        boolean rail=level(p,l.anchor(Spot.PLATFORM_0))&&Math.abs(p.z())<104&&p.x()<9;
        return rail||level(p,gate)&&p.x()<gate.x()-2.1&&Math.abs(p.z()-gate.z())<2.2;
    }
    public static boolean below(Layout l){
        return l.anchor(Spot.SECURITY).y()<l.anchor(Spot.PLATFORM_0).y()-2;
    }
    public static String instructions(Layout l){
        return below(l)?"从街面下到地下站厅，过检后沿通道分别上行至 1、2 站台。":
                  "1 站台沿检票口直行，2 站台经天桥。";
    }
    public static String shortWay(Layout l,int lane){
        if(below(l))return lane==0?"上行":"地道";
        return lane==0?"直行":"天桥";
    }
}
