package rail380.app;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/** Rolling reservation for the leading cab, independent of the rider's coach.
 * The straight shuttle needs one centreline ticket at radius one for each
 * longitudinal chunk. Its adjacent chunks are FULL even when a tunnel wall
 * crosses a chunk seam. Availability is still checked before excavation. */
public final class LeadChunks {
    public static final int RADIUS=1, AHEAD=Earthworks.LEAD, BEHIND=12;
    private final Corridor.Chunks chunks;
    private final Set<Long> held=new HashSet<>();
    private final Set<Long> ringDesired=new java.util.LinkedHashSet<>();
    public static final int RING_LIMIT=32;
    // Stable slots (rather than a ticket in every chunk touched by a
    // diagonal). Any point within 5.5 m of the path is <= hypot(12,5.5)
    // + 12²/(2R) < 13.23 m from the nearest slot. Radius one therefore
    // covers the whole footprint, with room for voxel rounding at seams.
    // 206 m behind + at most 535 m ahead spans fewer than 31 pitches.
    private static final double PITCH=Circuit.LENGTH/Math.ceil(Circuit.LENGTH/24.0);
    private final java.util.Map<Long,Long> pending=new java.util.HashMap<>();
    private double observed;
    private long clock;
    public LeadChunks(Corridor.Chunks chunks){this.chunks=chunks;}
    public int count(){return held.size();}

    /** During a turnback, warm the departing end while the doors are open.
     * Both values are local to this line. Line.opposite() already reverses its axis. */
    public static int direction(Service t){return t.leavingReverse()?-1:1;}
    public static double nose(Service t){
        return t.nose()+(t.reverse()==t.leavingReverse()?0:direction(t)*Line.LENGTH);
    }

    private static long key(int x,int z){return ((long)x<<32)|(z&0xffffffffL);}
    private void release(long k){chunks.release((int)(k>>32),(int)k);}
    public void clear(){held.forEach(this::release);held.clear();pending.clear();observed=0;}

    /** This interval spans at most ten chunks. At 350 km/h the
     * leading edge advances less than five blocks per tick, so one new
     * ticket per tick suffices after the initial warm-up. */
    public void update(Service t){
        if(t.motion()!=null){ring(t);return;}
        if(!t.line.shuttle()){clear();return;}
        var a=t.line.points().getFirst();
        var b=t.line.points().getLast();
        int dx=(int)Math.signum(b.x()-a.x()),dz=(int)Math.signum(b.z()-a.z());
        int x=(int)Math.floor(a.x()),z=(int)Math.floor(a.z());
        // Round outward. The opposite line uses floor(length - nose),
        // which differs from length - floor(nose) at fractional positions.
        double at=Math.clamp(nose(t),0,Earthworks.LENGTH);
        int s=(int)Math.floor(at),ceil=(int)Math.ceil(at),dir=direction(t);
        int back=Math.clamp((dir>0?s:ceil)-dir*BEHIND,0,Earthworks.LENGTH);
        int front=Math.clamp((dir>0?ceil:s)+dir*AHEAD,0,Earthworks.LENGTH);
        int bx=(x+dx*back)>>4,bz=(z+dz*back)>>4;
        int fx=(x+dx*front)>>4,fz=(z+dz*front)>>4;
        for(Iterator<Long> it=held.iterator();it.hasNext();){
            long k=it.next();
            int cx=(int)(k>>32),cz=(int)k;
            if(cx<Math.min(bx,fx)||cx>Math.max(bx,fx)||cz<Math.min(bz,fz)||cz>Math.max(bz,fz)){
                release(k);it.remove();
            }
        }
        // Start at the nose. The optional rear chunk is covered by the
        // centre ticket while the front is being loaded.
        int cx=(x+dx*s)>>4,cz=(z+dz*s)>>4;
        while(true){
            if(held.add(key(cx,cz))){chunks.acquire(cx,cz);return;}
            if(cx==fx && cz==fz)break;
            cx+=dx*dir;cz+=dz*dir;
        }
        if(held.add(key(bx,bz)))chunks.acquire(bx,bz);
    }
    private void slots(Circuit.Path path,long begin,long end,int step){
        for(long j=begin;j!=end+step;j+=step){
            var p=path.at(j*PITCH);
            ringDesired.add(key(((int)Math.floor(p.x()))>>4,((int)Math.floor(p.z()))>>4));
        }
    }
    private void ring(Service t){
        var path=(Circuit.Path)t.route;
        double nose=t.motion().nose();
        // Adapt only reservation distance to observed generation latency.
        // The actual clearance checks remain non-blocking and conservative.
        ++clock;observed*=.998;
        pending.entrySet().removeIf(e->{
            long k=e.getKey();
            observed=Math.max(observed,Math.min(96,clock-e.getValue()));
            return chunks.ready((int)(k>>32),(int)k);
        });
        double horizon=Math.clamp(62+(observed+10)*t.motion().kmh()/72,272,535);
        long center=Math.round(nose/PITCH),guard=Math.round((nose-Earthworks.GUARD)/PITCH);
        ringDesired.clear();
        slots(path,center,guard,-1);
        slots(path,center+1,Math.round((nose+206)/PITCH),1);
        slots(path,guard-1,Math.round((nose-horizon)/PITCH),-1);
        for(Iterator<Long> i=held.iterator();i.hasNext();){
            long k=i.next();if(!ringDesired.contains(k)){release(k);pending.remove(k);i.remove();}
        }
        int newTickets=0;
        for(long k:ringDesired)if(held.size()<RING_LIMIT&&held.add(k)){
            chunks.acquire((int)(k>>32),(int)k);pending.put(k,clock);
            if(++newTickets==2)break;
        }
    }
}
