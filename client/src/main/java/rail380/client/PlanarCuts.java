package rail380.client;

import java.util.*;
import rail380.client.SurfaceUnion.Rect;

/** Find exact, equally oriented overlapping rectangles, then trim only
 * where the current visibility set includes a higher-priority neighbour.
 * Never bury a face behind an LOD/frustum-culled part; no width bias or
 * flattening of genuinely different planes. */
final class PlanarCuts {
    record Face(int key,int owner,int side,double plane,Rect rect){}
    private record Plane(int side,double depth){}
    private record Cut(int owner,Rect rect){}
    private static final class Cache{
        final Cut[] neighbors;
        long lastMask;
        Rect[] remnant;
        Cache(List<Cut> cuts){neighbors=cuts.toArray(Cut[]::new);}
    }
    private final Cache[] cuts;
    final int pairs;
    PlanarCuts(int keys,List<Face> faces){
        cuts=new Cache[keys];
        Map<Plane,List<Face>> layers=new HashMap<>();
        for(var f:faces){
            if(!(f.rect().area()>1e-8)||!Double.isFinite(f.plane()))continue;
            layers.computeIfAbsent(new Plane(f.side(),f.plane()==0?0:f.plane()),q->new ArrayList<>()).add(f);
        }
        Map<Integer,List<Cut>> map=new HashMap<>();
        int intersections=0;
        for(var layer:layers.values()){
            if(layer.size()<2)continue;
            layer.sort(Comparator.comparingDouble(f->f.rect().l()));
            for(int i=0;i<layer.size()-1;i++){
                Face a=layer.get(i);
                for(int j=i+1;j<layer.size();j++){
                    Face b=layer.get(j);
                    if(b.rect().l()>=a.rect().r()-1e-8)break;
                    var overlap=a.rect().intersect(b.rect());
                    if(overlap==null)continue;
                    int area=Double.compare(a.rect().area(),b.rect().area());
                    boolean left=area<0||area==0&&a.owner()>b.owner();
                    // A finer trim owns the coincident paint, ties stay
                    // deterministic in source order. Hitboxes are untouched.
                    Face high=left?a:b,low=left?b:a;
                    map.computeIfAbsent(low.key(),k->new ArrayList<>()).add(new Cut(high.owner(),overlap));
                    intersections++;
                }
            }
        }
        map.forEach((k,v)->cuts[k]=new Cache(v));
        pairs=intersections;
    }
    /** null = original face; empty = fully covered by visible faces. */
    Rect[] visible(int id,Rect original,boolean[] live){
        var c=cuts[id];if(c==null)return null;
        int n=c.neighbors.length; long mask=0;
        if(n<=64){
            for(int k=0;k<n;k++)if(live[c.neighbors[k].owner()])mask|=1L<<k;
            if(mask==0)return null;
            if(mask==c.lastMask&&c.remnant!=null)return c.remnant;
        }
        ArrayList<Rect> rest=null;
        ArrayList<Rect> next=null;
        for(Cut q:c.neighbors)if(live[q.owner()]){
            if(rest==null){
                rest=new ArrayList<>(4);
                original.subtract(q.rect(),rest);
            }else{
                if(next==null)next=new ArrayList<>(4);
                for(Rect r:rest)r.subtract(q.rect(),next);
                var swap=rest;rest=next;next=swap;next.clear();
            }
            if(rest.isEmpty())break;
        }
        if(rest==null)return null;
        Rect[] result=rest.toArray(Rect[]::new);
        if(n<=64){c.lastMask=mask;c.remnant=result;}
        return result;
    }
}
