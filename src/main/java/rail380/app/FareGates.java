package rail380.app;

import java.util.*;
import static rail380.app.Passenger.*;

/** The local thresholds are shared by ticket logic, geometry and movement.
 * Units are metres in the station basis (positive X points to the street).
 * Physical presence, permission to open, and a completed crossing are distinct. */
public final class FareGates {
    private FareGates(){}
    public enum Kind { SECURITY, VALIDATE, EXIT }
    public static final int TRAVEL=7;
    public static final double LEAF_HALF_THICKNESS=.07;
    private static final byte MESSAGE=0x49;
    public record Lane(Kind kind,int platform,double x,double y,double z,double radius,boolean newPosts){
        public boolean near(Place p){
            return Math.abs(x-p.x())<3.8 && p.y()>=y-.23 && p.y()<y+2.20 && Math.abs(z-p.z())<radius+.34;
        }
        public boolean crossed(Place a,Place b){
            return kind==Kind.EXIT?Entrance.crosses(b,a,x,y,z,radius):Entrance.crosses(a,b,x,y,z,radius);
        }
        public double height(){return kind==Kind.SECURITY?1.56:kind==Kind.VALIDATE?1.41:1.43;}
        /** Positive x is public. Arm the reverse barrier only once the
         * traveller is fully clear of the leaf (regular body ~0.60 m).
         * Never make a check or a packet a prerequisite for walking out. */
        public boolean outsideExit(double localX,double halfWidth){
            // The stopped player's centre is exactly door edge + half
            // width. Keep them outside at that contact, including the
            // small numerical slack in Minecraft's collision solver.
            return kind==Kind.EXIT&&localX-x>=LEAF_HALF_THICKNESS+Math.max(.300,halfWidth)-.004;
        }
        public double extension(int phase){
            double f=(double)Math.clamp(phase,0,TRAVEL)/TRAVEL;
            return (radius-.045)*(1-f*f*(3-2*f));
        }
    }
    public record View(int station,int lane,int phase,byte status){
        public boolean at(int st,int i){return station==st&&lane==i;}
        public byte[] packet(){return new byte[]{MESSAGE,(byte)station,(byte)lane,(byte)phase,status};}
    }
    public static final View IDLE_VIEW=new View(-1,-1,0,IDLE);
    private static volatile View view=IDLE_VIEW;
    public static View view(){return view;}
    public static void clear(){view=IDLE_VIEW;}
    public static boolean receive(byte[] b){
        if(b.length==0||b[0]!=MESSAGE)return false;
        if(b.length==5&&b[1]>=-1&&b[1]<Circuit.STOPS&&b[2]>=-1&&b[2]<24&&b[3]>=0&&b[3]<=TRAVEL)
            view=new View(b[1],b[2],b[3],b[4]);
        return true;
    }
    private static List<Lane> terminal(boolean narrow){
        var lanes=new ArrayList<Lane>();
        lanes.add(new Lane(Kind.SECURITY,-1,FRONT,1.11,0,1.38,false));
        if(!narrow)for(int side:new int[]{-1,1})for(double z:new double[]{3.275,5.885})
            lanes.add(new Lane(Kind.SECURITY,-1,FRONT,1.11,z*side,1.11,false));
        for(int platform=0;platform<2;platform++)for(int i=-3;i<=3;i++)
            lanes.add(new Lane(Kind.VALIDATE,platform,platform==0?23.65:22.55,platform==0?1.11:8.61,i*1.56,.61,false));
        var g=ExitGate.MAIN;
        for(int i=-2;i<=2;i++)lanes.add(new Lane(Kind.EXIT,-1,g.x(),g.y(),g.z()+i*1.38,.56,false));
        return List.copyOf(lanes);
    }
    private static final List<Lane> NARROW=terminal(true),FULL=terminal(false);
    public static List<Lane> main(int ordinal){return ordinal==0?NARROW:FULL;}
    public static List<Lane> branch(LocalStation.Layout l){
        var a=l.anchor(LocalStation.Spot.SECURITY);
        var b=l.anchor(LocalStation.Spot.VALIDATE);
        var c=ExitGate.small(l);
        boolean below=StationAccess.below(l);
        return List.of(new Lane(Kind.SECURITY,-1,a.x(),a.y(),a.z(),below?1.83:1.93,false),
            new Lane(Kind.VALIDATE,-1,b.x(),b.y(),below?b.z():12.4,1.17,below),
            new Lane(Kind.EXIT,-1,c.x(),c.y(),c.z(),c.width(),false));
    }
    public static int closest(List<Lane> lanes,Place p){
        int best=-1;double min=Double.POSITIVE_INFINITY;
        for(int i=0;i<lanes.size();i++){
            var g=lanes.get(i);
            if(!g.near(p))continue;
            double d=Math.abs(p.z()-g.z())+Math.abs(p.x()-g.x());
            if(d<min){min=d;best=i;}
        }
        return best;
    }
}
