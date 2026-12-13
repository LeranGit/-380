package rail380.app;

import java.util.*;
import rail380.geometry.Route;
import rail380.geometry.Route.Pose;

/** Bounded moving reservation around the occupied cab. All reads are non-blocking. */
public final class Corridor {
    public interface Chunks {
        boolean ready(int x,int z);
        void acquire(int x,int z);
        void release(int x,int z);
    }
    public static final int MAX_ACTIVE=24;
    private final Chunks chunks;
    private final Map<Long,Long> pending=new HashMap<>();
    private double observedTicks=0;
    private long clock;
    private final Set<Long> held = new LinkedHashSet<>();
    private final Set<Long> desired = new LinkedHashSet<>();
    public Corridor(Chunks chunks){this.chunks=chunks;}
    public int count(){return held.size();}
    private static int coord(double x){return ((int)Math.floor(x))>>4;}
    private static long key(int x,int z){return ((long)x<<32) | (z & 0xffffffffL);}
    private static int x(long id){return (int)(id>>32);}
    private static int z(long id){return (int)id;}
    private void releaseOld(){
        for(Iterator<Long> it=held.iterator();it.hasNext();){
            long k=it.next();
            if(!desired.contains(k)){chunks.release(x(k),z(k));pending.remove(k);it.remove();}
        }
    }
    public void clear(){desired.clear();releaseOld();observedTicks=0;}
    private long add(Pose p,long prev){
        int x=coord(p.x()),z=coord(p.z());
        long here=key(x,z);
        if(desired.size()<MAX_ACTIVE)desired.add(here);
        if(prev!=here && x(prev)!=x && z(prev)!=z) {
            // A single chord may clip either side of a chunk corner.
            if(desired.size()<MAX_ACTIVE)desired.add(key(x(prev),z));
            if(desired.size()<MAX_ACTIVE)desired.add(key(x,z(prev)));
        }
        return here;
    }
    public boolean update(Service service, boolean highEnd){
        double s=service.seatS(highEnd);
        int dir=service.reverse()?-1:1;
        Route r=service.route;
        clock++;
        observedTicks*=.998;
        // A slow generator needs a longer lead. Already loaded terrain needs no extra reservations.
        for(var it=pending.entrySet().iterator();it.hasNext();){
            var request=it.next();
            long id=request.getKey();
            observedTicks=Math.max(observedTicks,Math.min(90,clock-request.getValue()));
            if(chunks.ready(x(id),z(id)))it.remove();
        }
        double leadSeconds=Math.max(1.35,observedTicks*.0575);
        int horizon=(int)Math.clamp(64+(service.motion()==null?service.pilot().v():service.motion().kmh()/3.6)*leadSeconds,64,384);
        desired.clear();
        Pose current=service.seatPose(highEnd,s),next=service.nextSeat(highEnd);
        long start=key(coord(current.x()),coord(current.z()));
        desired.add(start);
        long crossing=add(next,start),prev=crossing;
        // Use a fixed route grid. Sliding the sample phase each tick causes ticket churn on diagonals.
        double sample=(dir>0?Math.ceil((s+6)/4):Math.floor((s-6)/4))*4;
        while(Math.abs(sample-s)<=horizon && (service.motion()!=null || sample>=8.35 && sample<=r.length()-8.35)
                && desired.size()<MAX_ACTIVE){
            // The window seat can be across a chunk boundary from the centre line.
            // Project the same offset as Seat.moveTo along the full reservation.
            prev=add(service.motion()!=null?service.seatPose(highEnd,sample):r.shuttle?service.seatPose(highEnd,Math.clamp(sample,12.75,r.length()-12.75)):r.at(sample),prev);
            sample+=4*dir;
        }
        releaseOld();
        for(long k:desired)if(held.add(k)){
            chunks.acquire(x(k),z(k));pending.put(k,clock);break;
        }
        // Match the position that Seat.moveTo will actually use, including offset and grade.
        return chunks.ready(x(start),z(start)) && chunks.ready(x(crossing),z(crossing));
    }
}
