package rail380.app;

import java.nio.ByteBuffer;
import java.util.Arrays;

/** One bit per surveyed metre per track, in the first track's world direction.
 * Includes a margin for network latency, 32 m sections and the ends of coaches. */
public final class TrackWindow {
    private static final int WIDTH=768, HEADER=9, SIZE=HEADER+2*WIDTH/8;
    public static final TrackWindow OPEN=new TrackWindow(0,null);
    private static final int ARC=4+WIDTH/8;
    private final int start;
    private final int[] turns;
    private final byte[] bits;
    private TrackWindow(int start,byte[] bits){this(start,new int[0],bits);}
    private TrackWindow(int start,int[] turns,byte[] bits){this.start=start;this.turns=turns;this.bits=bits;}

    public static byte[] packet(int revision,Earthworks works,int s){
        return packet(revision,works,s,null,0,0);
    }
    /** Local 768 m windows of constructed display geometry. Vehicle safety
     * is re-checked separately. A window never grants passage to a train. */
    public static byte[] packet(int revision,Earthworks works,int s,LoopWorks loop,double x,double z){
        int[] arms=loop==null?new int[0]:loop.nearbyArcs(x,z);
        var out=ByteBuffer.allocate(works==null?5:SIZE+arms.length*ARC).put(Protocol.WINDOW).putInt(revision);
        if(works==null)return out.array();
        int start=(Math.clamp(s,0,Earthworks.LENGTH)+16)/32*32-WIDTH/2;
        out.putInt(start);
        for(int lane=0;lane<2;lane++)for(int i=0;i<WIDTH;i+=8){
            int mask=0;
            for(int b=0;b<8;b++)if(works.drawn(lane,start+i+b))mask|=1<<b;
            out.put((byte)mask);
        }
        for(int near:arms){
            int begin=near-WIDTH/2;
            out.putInt(begin);
            for(int i=0;i<WIDTH;i+=8){
                int mask=0;
                for(int b=0;b<8;b++)if(loop.drawn(begin+i+b))mask|=1<<b;
                out.put((byte)mask);
            }
        }
        return out.array();
    }

    /** Ignore stale, incomplete or unrelated updates without dropping a valid timetable. */
    TrackWindow update(byte[] packet,int revision){
        if(packet.length!=5&&packet.length!=SIZE&&packet.length!=SIZE+ARC&&packet.length!=SIZE+2*ARC)return this;
        var in=Protocol.open(packet,Protocol.WINDOW);
        if(in.getInt()!=revision)return this;
        if(!in.hasRemaining())return OPEN;
        int first=in.getInt();
        if(first< -WIDTH/2 || first>Earthworks.LENGTH || first%32!=0)return this;
        int[] starts=new int[(packet.length-SIZE)/ARC];
        for(int j=0;j<starts.length;j++){
            int v=in.getInt(SIZE+j*ARC);
            if(v<0||v>=Circuit.LENGTH||j>0&&v<=starts[j-1])return this;
            starts[j]=v;
        }
        return new TrackWindow(first,starts,Arrays.copyOfRange(packet,HEADER,packet.length));
    }

    public boolean turnReady(double from,double to){
        if(bits==null)return true;
        int low=(int)Math.floor(from),high=(int)Math.ceil(to);
        for(int j=0;j<turns.length;j++){
            int turn=turns[j];
            if(low<turn||high>turn+WIDTH)continue;
            for(int s=low;s<high;s++){
                int i=s-turn;
                if((bits[2*WIDTH/8+4+ARC*j+(i>>3)]&(1<<(i&7)))==0)return false;
            }
            return true;
        }
        return false;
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
