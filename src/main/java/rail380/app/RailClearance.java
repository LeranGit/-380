
package rail380.app;

import java.util.*;
import rail380.client.StockGeometry;

/** Continuous cross-section of reserved train solids.
 * The at-speed profile is the conservative horizontal hull at each vertical
 * band across all cars and (on the ring) all departure variants. It is open
 * at tangency to the envelope, after a small allowance for numeric rounding.
 * Interior pockets along the length do not make a safe place for a block. */
public final class RailClearance {
    private static final double SKIN=.00002;
    // R>4096 m; enough for the chord/sweep of a rigid 17.5m-bogie car,
    // including the overhang to the end of a 25.5m coach.
    private static final double BEND=.031;
    private record Band(double lo,double base,double hi,double top){}
    private final Band[] bands;
    private final double left,right,min,max;
    private RailClearance(Collection<Band> rectangles){
        var edges=new TreeSet<Double>();
        for(var b:rectangles){edges.add(b.base);edges.add(b.top);}
        var cuts=new ArrayList<>(edges);
        var slices=new ArrayList<Band>();
        double X=Double.POSITIVE_INFINITY,Z=Double.NEGATIVE_INFINITY;
        for(int i=1;i<cuts.size();i++){
            double lo=cuts.get(i-1),hi=cuts.get(i);
            double a=Double.POSITIVE_INFINITY,b=Double.NEGATIVE_INFINITY;
            for(var r:rectangles)if(r.base<hi&&r.top>lo){
                a=Math.min(a,r.lo);b=Math.max(b,r.hi);
            }
            if(a>=b)continue;
            X=Math.min(X,a);Z=Math.max(Z,b);
            var last=slices.isEmpty()?null:slices.getLast();
            if(last!=null&&last.top==lo&&last.lo==a&&last.hi==b)
                slices.set(slices.size()-1,new Band(a,last.base,b,hi));
            else slices.add(new Band(a,lo,b,hi));
        }
        if(slices.isEmpty())throw new IllegalArgumentException("No rolling-stock clearance geometry");
        bands=slices.toArray(Band[]::new);left=X;right=Z;min=bands[0].base;max=bands[bands.length-1].top;
    }
    private static final class Profiles {
        static final Map<String,RailClearance> VALUES=make();
        private static Map<String,RailClearance> make(){
            var rects=new HashMap<String,Set<Band>>();
            for(String variant:List.of("A","B","C","D"))rects.put(variant,new HashSet<>());
            for(boolean reverse:new boolean[]{false,true})
                StockGeometry.read((v,car)->collect(rects.get(v)),reverse);
            for(var set:rects.values()){
                var put=collect(set);
                StockGeometry.gangway(put);
                double[] doors=new double[Gangway.COUNT];
                for(int car=0;car<8;car++){
                    StockGeometry.doors(put,car,0,doors); // moving train: closed outer doors
                    StockGeometry.tables(put,car,0,0,-13,13);
                    StockGeometry.tables(put,car,0,0,-13,13,true);
                }
            }
            var result=new HashMap<String,RailClearance>();
            var all=new HashSet<Band>();
            rects.forEach((key,value)->{result.put(key,new RailClearance(value));all.addAll(value);});
            result.put("ABCD",new RailClearance(all));
            return Map.copyOf(result);
        }
        private static StockGeometry.Boxes collect(Set<Band> result){
            return (x,y,z,X,Y,Z)->{
                if(x<X&&y<Y)result.add(new Band(x-SKIN,y-SKIN,X+SKIN,Y+SKIN));
            };
        }
    }
    public static RailClearance of(String variant,boolean ring){
        var profile=Profiles.VALUES.get(ring?"ABCD":variant);
        if(profile==null)throw new IllegalArgumentException("Unknown train type");
        return profile;
    }
    public boolean vertical(double y,double Y){return y<max&&Y>min;}
    public boolean straight(double x,double y,double X,double Y,boolean opposite){
        return straight(x,y,X,Y,opposite,false);
    }
    public boolean straight(double x,double y,double X,double Y,boolean opposite,boolean joiningBend){
        if(!vertical(y,Y))return false;
        if(joiningBend){x-=BEND;X+=BEND;}
        if(opposite){double old=x;x=-X;X=-old;}
        if(x>=right||X<=left)return false;
        for(var b:bands){
            if(b.base>=Y)break;
            if(b.top>y&&x<b.hi&&X>b.lo)return true;
        }
        return false;
    }
    /** Shape bounds are world X/Z and rail-relative Y. Check positive-area
     * intersection with the rotated one-metre slice; no axis-aligned
     * enlargement of the actual protected block shape. */
    public boolean curve(double px,double pz,double c,double s,double halfAlong,
                         double x,double y,double z,double X,double Y,double Z){
        if(!vertical(y,Y)||!horizontal(px,pz,c,s,halfAlong,x,z,X,Z))return false;
        for(var b:bands){
            if(b.base>=Y)break;
            if(b.top>y&&LoopWorks.intersectsBox(px,pz,c,s,x,z,X,Z,halfAlong,b.lo-BEND,b.hi+BEND))
                return true;
        }
        return false;
    }
    public boolean horizontal(double px,double pz,double c,double s,double halfAlong,double x,double z,double X,double Z){
        return LoopWorks.intersectsBox(px,pz,c,s,x,z,X,Z,halfAlong,left-BEND,right+BEND);
    }
}

