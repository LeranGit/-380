package rail380.app;

import java.util.*;
import rail380.app.LocalStation.Point;

/** Working positions lie outside the operating gate lanes. Both levels of
 * a terminal use their own post; small stations have one check desk. */
public final class DutyRoster {
    public enum Post { SECURITY, CHECK_1, CHECK_2, EXIT }
    public enum Signal { SCREENED, TICKET_OK, HOLD, ALARM, EXITED }
    private DutyRoster(){}
    public static List<FareGates.Lane> lanes(Circuit c,int st){
        return Circuit.main(st)?FareGates.main(st/Circuit.MID):FareGates.branch(c.layout(st));
    }
    public static Post post(FareGates.Lane lane){
        return switch(lane.kind()){
            case SECURITY->Post.SECURITY;
            case VALIDATE->lane.platform()==1?Post.CHECK_2:Post.CHECK_1;
            case EXIT->Post.EXIT;
        };
    }
    /** A preferred list, not a claim that a position is standable. Production
     * checks the actual local collision and the live world before spawning. */
    public static List<Point> candidates(List<FareGates.Lane> lanes,Post post){
        var row=lanes.stream().filter(g->post(g)==post).toList();
        if(row.isEmpty())return List.of();
        double lo=Double.POSITIVE_INFINITY,hi=-lo;
        var first=row.getFirst();
        for(var g:row){lo=Math.min(lo,g.z()-g.radius());hi=Math.max(hi,g.z()+g.radius());}
        var points=new ArrayList<Point>(48);
        if(post==Post.EXIT){
            // The wide terminal exit is a real corridor: its walls are
            // immediately outside the outer readers. Do not pick a nearby
            // ledge on the far side of a wall. Keep staff *inside* the
            // paid-side corridor and upstream of the entire sensor range.
            for(double s:new double[]{4.2,5.25,6.4,7.85})for(double gap:new double[]{.66,.91,1.19,1.42}){
                double d=Math.min(gap,(hi-lo)*.5-.18);
                points.add(new Point(first.x()-s,first.y(),lo+d));
                points.add(new Point(first.x()-s,first.y(),hi-d));
            }
        }else{
            for(double s:new double[]{1.9,2.8,3.9,5.15,6.4,8.25})for(double d:new double[]{.86,1.27,1.88,2.65}){
                points.add(new Point(first.x()+s,first.y(),lo-d));
                points.add(new Point(first.x()+s,first.y(),hi+d));
            }
        }
        return List.copyOf(points);
    }
}
