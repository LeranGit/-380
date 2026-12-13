package rail380.app;

import java.nio.ByteBuffer;
import java.util.Arrays;

/** One bit per surveyed metre per track, in the first track's world direction.
 * Includes a margin for network latency, 32 m sections and the ends of coaches. */
public final class TrackWindow {
    private static final int WIDTH=768, HEADER=9, SIZE=HEADER+2*WIDTH/8;
    public static final TrackWindow OPEN=new TrackWindow(0,null);
    private static final int ARC_SIZE=SIZE+4+WIDTH/8;
    private final int start,turn;
    private final byte[] bits;
    private TrackWindow(int start,byte[] bits){this(start,-1,bits);}
    private TrackWindow(int start,int turn,byte[] bits){this.start=start;this.turn=turn;this.bits=bits;}

    public static byte[] packet(int revision,Earthworks works,int s){
        return packet(revision,works,s,null,0,0);
    }
    /** A local 768 metre curve window, only sent when an observer is near
     * either balloon. Never assume the curve is cut just because it exists. */
    public static byte[] packet(int revision,Earthworks works,int s,LoopWorks loop,double x,double z){
        int near=loop==null?-1:loop.nearestArc(x,z);
        var out=ByteBuffer.allocate(works==null?5:near<0?SIZE:ARC_SIZE).put(Protocol.WINDOW).putInt(revision);
        if(works==null)return out.array();
        int start=(Math.clamp(s,0,Earthworks.LENGTH)+16)/32*32-WIDTH/2;
        out.putInt(start);
        for(int lane=0;lane<2;lane++)for(int i=0;i<WIDTH;i+=8){
            int mask=0;
            for(int b=0;b<8;b++)if(works.done(lane,start+i+b))mask|=1<<b;
            out.put((byte)mask);
        }
        if(near>=0){
            int begin=near-WIDTH/2;
            out.putInt(begin);
            for(int i=0;i<WIDTH;i+=8){
                int mask=0;
                for(int b=0;b<8;b++)if(loop.curveDone(begin+i+b))mask|=1<<b;
                out.put((byte)mask);
            }
        }
        return out.array();
    }

    /** Ignore stale, incomplete or unrelated updates without dropping a valid timetable. */
    TrackWindow update(byte[] packet,int revision){
        if(packet.length!=5&&packet.length!=SIZE&&packet.length!=ARC_SIZE)return this;
        var in=Protocol.open(packet,Protocol.WINDOW);
        if(in.getInt()!=revision)return this;
        if(!in.hasRemaining())return OPEN;
        int first=in.getInt();
        if(first< -WIDTH/2 || first>Earthworks.LENGTH || first%32!=0)return this;
        int arc=packet.length==SIZE?-1:in.getInt(SIZE);
        if(packet.length==ARC_SIZE&&(arc<0||arc>=Circuit.LENGTH))return this;
        return new TrackWindow(first,arc,Arrays.copyOfRange(packet,HEADER,packet.length));
    }

    public boolean turnReady(double from,double to){
        if(bits==null)return true;
        int low=(int)Math.floor(from),high=(int)Math.ceil(to);
        if(turn<0||low<turn||high>turn+WIDTH)return false;
        for(int s=low;s<high;s++){
            int i=s-turn;
            if((bits[2*WIDTH/8+4+(i>>3)]&(1<<(i&7)))==0)return false;
        }
        return true;
    }

    /** Input is a half-open span in the local route's own running direction. */
    public boolean ready(int lane,double from,double to){
        if(bits==null)return true;
        int low=Math.max(0,(int)Math.floor(lane==0?from:Earthworks.LENGTH-to));
        int high=Math.min(Earthworks.LENGTH,(int)Math.ceil(lane==0?to:Earthworks.LENGTH-from));
        if(low<start || high>start+WIDTH)return false;
        for(int s=low;s<high;s++){
            int i=s-start+lane*WIDTH;
            if((bits[i>>3]&(1<<(i&7)))==0)return false;
        }
        return true;
    }
}
