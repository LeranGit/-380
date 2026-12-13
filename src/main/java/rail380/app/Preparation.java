package rail380.app;

import java.util.*;
import rail380.geometry.Route;

/** Opt-in, incremental terrain generation. Never holds more than four centerline tickets. */
public final class Preparation {
    private final Route route;
    private final Corridor.Chunks chunks;
    private final Map<Long,Integer> pending=new LinkedHashMap<>();
    private final Set<Long> seen=new HashSet<>();
    private double s;
    private int ticks;
    private boolean active=true,failed;
    public Preparation(Route route,Corridor.Chunks chunks){this.route=route;this.chunks=chunks;}
    private static int x(long id){return (int)(id>>32);}
    private static int z(long id){return (int)id;}
    public int percent(){return active?Math.min(99,(int)(100*s/route.length())):failed?0:100;}
    public boolean active(){return active;}
    public boolean failed(){return failed;}
    public void cancel(){
        for(long key:pending.keySet())chunks.release(x(key),z(key));
        pending.clear();active=false;
    }
    public void step(){step(null);}
    public void step(Earthworks works){
        if(!active)return;
        ticks++;
        for(var it=pending.entrySet().iterator();it.hasNext();){
            var entry=it.next();
            long key=entry.getKey();int age=ticks-entry.getValue();
            if(age>1200){failed=true;cancel();return;}
            if(age>=15 && chunks.ready(x(key),z(key))){
                if(works!=null && !works.prepare(x(key),z(key)))continue;
                chunks.release(x(key),z(key));it.remove();
            }
        }
        if(pending.size()<4 && ticks%4==0){
            // Sample on the route, with a work limit even on a self-intersecting line.
            for(int n=0;n<12 && s<=route.length();n++){
                var p=route.at(s);
                s=s==route.length()?s+1:Math.min(route.length(),s+4);
                int x=(int)Math.floor(p.x())>>4,z=(int)Math.floor(p.z())>>4;
                long key=((long)x<<32)|(z&0xffffffffL);
                if(seen.add(key)){
                    chunks.acquire(x,z);pending.put(key,ticks);break;
                }
            }
        }
        if(s>route.length() && pending.isEmpty())active=false;
    }
}
