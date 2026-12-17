package rail380.app;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.zip.CRC32;
import static rail380.app.Circuit.*;

/**
 * The 27 train clocks exist independently of chunk residency. A train that
 * has to wait loses its own slot; neither adjacent trains nor passengers
 * teleport to catch up. Wait before the interlocked closing sequence, and
 * preserve both following distance and platform headways across restarts.
 */
public final class Fleet {
    public static final int CLEARANCE=240;
    public static final byte MAP=4,UPDATE=5;
    private static final int MAGIC=0x48395231;
    private static final int SAVED=4+1+4*TRAINS+2*STOPS+4+1+8+STOPS+61;
    private final Service[] trains=new Service[TRAINS];
    private final int[] cooldown=new int[STOPS], reserved=new int[STOPS];
    private final int[] phases=new int[TRAINS];
    public final Circuit route;
    private boolean running=true;
    private int blocked,signals,spacing;
    public Fleet(Circuit c){
        route=c;
        for(int i=0;i<TRAINS;i++){
            phases[i]=phase(START+(long)i*PER_PLATFORM);
            trains[i]=new Service(c,i);
        }
        sync();
    }
    public Service train(int i){return trains[i];}
    public int clock(int i){return phases[i];}
    public boolean running(){return running;}
    public void running(boolean run){running=run;blocked=signals=spacing=0;sync();}
    public boolean held(int i){return (blocked&(1<<i))!=0;}
    public boolean headway(int i){return (signals&(1<<i))!=0;}
    public boolean following(int i){return (spacing&(1<<i))!=0;}
    public int ahead(int i){return (i+1)%TRAINS;}
    public double gap(int i){return wrap(trains[i].nose()-trains[ahead(i)].nose());}
    public int calling(int station,int lane){
        for(int i=0;i<TRAINS;i++){
            var m=trains[i].motion();
            if(m.waiting()>0&&m.station()==station&&m.lane()==lane)return i;
        }
        return -1;
    }
    public int next(int station,int lane){
        int call=call(station,lane),min=Integer.MAX_VALUE,index=-1;
        for(int i=0;i<TRAINS;i++){
            int wait=phase(departure(call)-phases[i]);
            if(wait<min){min=wait;index=i;}
        }
        return index;
    }
    public int eta(int station,int lane){
        return phase(departure(call(station,lane))-phases[next(station,lane)]);
    }
    public void tick(int obstacles){
        if(!running)return;
        blocked=signals=spacing=0;
        Arrays.fill(reserved,-1);
        for(int s=0;s<STOPS;s++)if(cooldown[s]>0)cooldown[s]--;
        // Seats of the approaching signal are reserved in departure order.
        for(int i=0;i<TRAINS;i++){
            var m=train(i).motion();
            if(m.waiting()<=0||m.waiting()>65)continue;
            int s=m.station(),other=reserved[s];
            if(other<0 || m.left()<train(other).motion().left())reserved[s]=i;
        }
        for(int i=0;i<TRAINS;i++){
            var m=train(i).motion();
            boolean signal=m.waiting()>0&&m.waiting()<=65&&
                (reserved[m.station()]!=i||cooldown[m.station()]>=m.left());
            // Compare to the current leader, not its speculative next pose.
            boolean close=m.waiting()<=1&&gap(i)<CLEARANCE+m.step();
            if(signal)signals|=1<<i;
            if(close)spacing|=1<<i;
            if(signal || close || (m.waiting()<=1&&(obstacles&(1<<i))!=0)){
                blocked|=1<<i;continue;
            }
            if(m.waiting()==1)cooldown[m.station()]=INTERVAL;
            phases[i]=phase(phases[i]+1);
        }
        sync();
    }
    private void sync(){
        for(int i=0;i<TRAINS;i++)trains[i].sync(at(phases[i]),running,held(i));
    }
    public static byte[] map(Circuit c,int revision){
        byte[] base=Protocol.route(c.line,revision);
        return ByteBuffer.allocate(1+8+STOPS+base.length).put(MAP).putLong(c.seed).put(c.terrain()).put(base).array();
    }
    static int revision(byte[] packet){return ByteBuffer.wrap(packet).getInt(1+8+STOPS+1);}
    static Circuit readMap(byte[] packet){
        if(packet.length!=1+8+STOPS+61)throw new IllegalArgumentException("ring map size");
        var b=Protocol.open(packet,MAP);
        long seed=b.getLong();byte[] terrain=new byte[STOPS];b.get(terrain);
        if(b.get()!=Protocol.MAP)throw new IllegalArgumentException("ring map format");
        b.getInt();return new Circuit(Protocol.readLine(b),seed,terrain);
    }
    public byte[] save(boolean earth){
        var b=ByteBuffer.allocate(SAVED);
        b.putInt(MAGIC).put((byte)((running?1:0)|(earth?2:0)));
        for(int i:phases)b.putInt(i);
        for(int i:cooldown)b.putShort((short)i);
        b.put(map(route,0));
        var crc=new CRC32();crc.update(b.array(),0,b.position());
        b.putInt((int)crc.getValue());return b.array();
    }
    public static boolean saved(byte[] bytes){return bytes.length>=4&&ByteBuffer.wrap(bytes).getInt()==MAGIC;}
    public static boolean earth(byte[] bytes){return (bytes[4]&2)!=0;}
    public static Fleet restore(byte[] bytes){
        if(bytes.length!=SAVED||!saved(bytes))throw new IllegalArgumentException("ring save format");
        var crc=new CRC32();crc.update(bytes,0,SAVED-4);
        var b=ByteBuffer.wrap(bytes);
        if((int)crc.getValue()!=b.getInt(SAVED-4))throw new IllegalArgumentException("ring checksum");
        var f=new Fleet(readMap(Arrays.copyOfRange(bytes,5+TRAINS*4+STOPS*2,SAVED-4)));
        b.position(4);int flags=b.get();
        if((flags&~3)!=0)throw new IllegalArgumentException("ring flags");
        f.running=(flags&1)!=0;
        for(int i=0;i<TRAINS;i++){
            int p=b.getInt();if(p!=phase(p))throw new IllegalArgumentException("ring phase");
            f.phases[i]=p;
        }
        for(int i=0;i<STOPS;i++){
            int d=b.getShort();if(d<0||d>INTERVAL)throw new IllegalArgumentException("ring signal");
            f.cooldown[i]=d;
        }
        f.sync();
        double total=0;
        for(int i=0;i<TRAINS;i++){
            if(f.gap(i)<CLEARANCE-.001)throw new IllegalArgumentException("ring spacing");
            total+=f.gap(i);
        }
        if(Math.abs(total-LENGTH)>.01)throw new IllegalArgumentException("ring order");
        return f;
    }
    /** Each viewer receives all clocks but only one passenger/mount. */
    public byte[] packet(int revision,long seq,int focus,int mount,boolean high,int visible){
        var s=train(focus);
        byte[] rider=Protocol.state(s.sample(revision,seq,mount,high),s.passage(),null,s.tableCode(),0);
        var b=ByteBuffer.allocate(11+TRAINS*(6+Gangway.COUNT)+rider.length);
        b.put(UPDATE).put((byte)focus).putInt(visible).putInt(blocked).put((byte)(running?1:0));
        for(int i=0;i<TRAINS;i++){
            b.putInt(phases[i]).putShort((short)trains[i].tableCode());
            for(int j=0;j<Gangway.COUNT;j++)b.put((byte)trains[i].passage().progress(j));
        }
        return b.put(rider).array();
    }
}
