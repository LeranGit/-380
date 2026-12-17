package rail380.app;

import java.util.*;
import static rail380.app.LocalStation.*;

/** Both platforms may reach the same physical outward reader, then follow
 * the same onward street route. Separate from hall-to-platform navigation
 * and from fare storage and reader plane detection. */
public final class StationEgress {
    private StationEgress(){}
    /** Paths are authored as segments/landings, not straight lines through walls. */
    static void attach(Builder b){
        var cross=b.walks.get(Walk.EAST_TO_WEST);
        var west=b.walks.get(Walk.WEST_TO_EXIT);
        boolean lower=b.anchors.get(Spot.SECURITY).y()<0;
        double y=b.anchors.get(Spot.SECURITY).y();
        var transfer=lower?new Point(17.3,y,0):new Point(19,y,-12.3);
        var onward=lower?new Point(47,y,0):transfer;
        int in=cross.indexOf(transfer),out=west.indexOf(onward);
        if(in<0||out<0)throw new IllegalStateException("Missing station egress junction "+b.index);
        var east=new ArrayList<Point>(cross.subList(0,in+1));
        east.addAll(west.subList(out+(lower?0:1),west.size()));
        b.walks.put(Walk.WEST_TO_EXIT,compact(west));
        b.walks.put(Walk.EAST_TO_EXIT,compact(east));
    }
    private static List<Point> compact(List<Point> path){
        var out=new ArrayList<Point>(path.size());
        for(var p:path)if(out.isEmpty()||!out.getLast().equals(p))out.add(p);
        return List.copyOf(out);
    }
    public static List<Point> walk(Layout l,int fromPlatform){
        if(fromPlatform==0)return l.walk(Walk.EAST_TO_EXIT);
        if(fromPlatform==1)return l.walk(Walk.WEST_TO_EXIT);
        throw new IllegalArgumentException("platform");
    }
}
