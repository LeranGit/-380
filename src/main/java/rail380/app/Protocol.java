package rail380.app;

import java.io.*;
import java.nio.*;
import java.util.*;
import rail380.geometry.Route.Point;
import rail380.app.Service.*;

/** Identical binary route format for persisted saves and one-time network setup. */
public final class Protocol {
    private Protocol(){}
    public static final byte CLEAR=0, MAP=1, UPDATE=2, WINDOW=3;
    private static final int MAGIC=0x48333802;
    public static byte[] route(Line line,int revision) {
        ByteBuffer b=ByteBuffer.allocate(13+24*line.points().size());
        b.put(MAP).putInt(revision).put((byte)line.variant().charAt(0)).putShort((short)(line.shuttle()?-line.cap():line.cap()))
            .put((byte)line.compression()).putInt(line.points().size());
        for(Point p:line.points()) b.putDouble(p.x()).putDouble(p.y()).putDouble(p.z());
        return b.array();
    }
    public static ByteBuffer open(byte[] packet, int type){
        if(packet.length<1||packet[0]!=type)throw new IllegalArgumentException("Invalid packet type");
        return ByteBuffer.wrap(packet,1,packet.length-1);
    }
    public static Line readLine(ByteBuffer b){
        String variant=String.valueOf((char)b.get());
        int cap=b.getShort(), compression=b.get(), count=b.getInt();
        if(count<2 || count>Line.MAX_POINTS || b.remaining()!=count*24)throw new IllegalArgumentException("Invalid line size");
        List<Point> points=new ArrayList<>();
        for(int i=0;i<count;i++)points.add(new Point(b.getDouble(),b.getDouble(),b.getDouble()));
        return new Line(variant,Math.abs(cap),compression,points,cap<0);
    }
    private static final int BASE=25, EXTENDED=BASE+8+2*Gangway.COUNT,
        TABLES=EXTENDED+2, POSITION=TABLES+1+8+2;
    public static byte[] state(Sample s) {return state(s,null,null);}
    /** The live aisle extension is omitted from saves and from ordinary idle updates. */
    public static byte[] state(Sample s,Gangway a,Gangway b) {
        return state(s,a,b,0,0);
    }
    private static void validateTable(int code){
        int coach=(code>>>4)&15;
        if(code!=0 && (coach<1||coach>8||(code&15)<1||(code&15)>Service.TABLE_STROKE
                || !Seating.valid(coach,code>>>8)))throw new IllegalArgumentException("Invalid table position");
    }
    public static byte[] state(Sample s,Gangway a,Gangway b,int table0,int table1){
        validateTable(table0);validateTable(table1);
        boolean tables=(table0|table1)!=0;
        boolean extended=tables || s.walk()>=0 || a!=null&&a.active() || b!=null&&b.active();
        // Preserve the existing save, gangway and default-table layouts. Live
        // riders may also supply a transverse coordinate and seat-specific tray.
        boolean positioned=s.walk()>=0||s.seat()!=0||((table0|table1)>>>8)!=0;
        var out=ByteBuffer.allocate(positioned?POSITION:tables?TABLES:extended?EXTENDED:BASE);
        out.put(UPDATE).putInt(s.revision()).putLong(s.sequence())
                .putInt(Math.toIntExact(s.tick())).putShort((short)s.dwell()).put((byte)s.state().ordinal())
                .put((byte)((s.reverse()?1:0)|(s.highEnd()?4:0)|(s.coach()<<3)|(s.second()?2:0)|(s.lane()<<7))).putInt(s.mount());
        if(extended||positioned){
            out.putDouble(s.walk());
            for(int i=0;i<Gangway.COUNT;i++)out.put((byte)(a==null?0:a.progress(i)));
            for(int i=0;i<Gangway.COUNT;i++)out.put((byte)(b==null?0:b.progress(i)));
        }
        if(tables||positioned)out.put((byte)table0).put((byte)table1);
        if(positioned)out.put((byte)s.seat()).putDouble(s.side()).put((byte)(table0>>>8)).put((byte)(table1>>>8));
        return out.array();
    }
    public static Sample readState(byte[] packet) {
        ByteBuffer b=open(packet,UPDATE);
        if(packet.length!=21 && packet.length!=BASE && packet.length!=EXTENDED && packet.length!=TABLES && packet.length!=POSITION)throw new IllegalArgumentException("Invalid sample size");
        int rev=b.getInt();long seq=b.getLong();int tick=b.getInt(), dwell=b.getShort(), phase=b.get(), flags=b.get()&255;
        int coach=(flags>>3)&15,mount=b.remaining()>=4?b.getInt():0;
        double walk=b.hasRemaining()?b.getDouble():-1;
        if(tick<0||dwell<0||dwell>Service.LONG_DWELL||phase<0||phase>=State.values().length||coach>8)
            throw new IllegalArgumentException("Invalid sample");
        if(walk!=-1 && (!Double.isFinite(walk)||mount==0||walk<Gangway.END||walk>Line.LENGTH-Gangway.END||Gangway.coachAt(walk)!=coach))
            throw new IllegalArgumentException("Invalid passenger position");
        int seat=0;
        double side=0;
        if(packet.length==POSITION){
            seat=Byte.toUnsignedInt(b.get(TABLES));
            side=b.getDouble(TABLES+1);
            if(!Double.isFinite(side)||side< -1.50||side>Service.SILL||
                    (side>1.50&&(walk<0||!Service.atPortal(coach,walk)))||!Seating.valid(coach,seat)
                    || (walk>=0 && seat!=0) || (mount==0 && (seat!=0||side!=0))
                    || (walk<0 && Math.abs(side-(coach==0?0:Seating.side(coach,seat)))>1e-6))
                throw new IllegalArgumentException("Invalid transverse position or seat");
        }
        if(packet.length>=TABLES){
            validateTable(readTable(packet,0));validateTable(readTable(packet,1));
            b.limit(EXTENDED);
        }
        while(b.hasRemaining())if((b.get()&255)>Gangway.FULL)throw new IllegalArgumentException("Invalid passage opening");
        if(packet.length!=POSITION)
            return new Sample(rev,seq,(flags&1)!=0,tick,dwell,State.values()[phase],mount,(flags&4)!=0,coach,(flags&2)!=0,flags>>7,walk);
        return new Sample(rev,seq,(flags&1)!=0,tick,dwell,State.values()[phase],mount,(flags&4)!=0,coach,(flags&2)!=0,flags>>7,walk,side,seat);
    }
    static int readTable(byte[] packet,int lane){
        int seat=packet.length==POSITION ? Byte.toUnsignedInt(packet[POSITION-2+lane]) : 0;
        return packet.length>=TABLES ? (seat<<8)|Byte.toUnsignedInt(packet[EXTENDED+lane]) : 0;
    }
    static double[] readPassage(byte[] packet,int lane) {
        var doors=new double[Gangway.COUNT];
        if(packet.length>=EXTENDED)for(int i=0;i<doors.length;i++)
            doors[i]=Gangway.opening(packet[BASE+8+lane*Gangway.COUNT+i]);
        return doors;
    }
    // The saved route's unused revision field carries the opt-in. Network revisions are unchanged.
    private static final int TERRAIN=0x54554e31;
    public static boolean earthworks(byte[] bytes){
        return bytes.length>=34 && ByteBuffer.wrap(bytes).getInt()==MAGIC
            && ByteBuffer.wrap(bytes).getInt(30)==TERRAIN;
    }
    public static byte[] save(Service s){return save(s,false);}
    public static byte[] save(Service s,boolean terrain) {
        byte[] line=route(s.line,terrain&&s.line.shuttle()?TERRAIN:0), sample=state(s.sample(0,0,false,false));
        return ByteBuffer.allocate(4+line.length+sample.length).putInt(MAGIC).put(sample).put(line).array();
    }
    public static Service load(byte[] bytes) {
        int id=bytes.length>=4?ByteBuffer.wrap(bytes).getInt():0;
        if(bytes.length<38 || bytes.length>4096 || (id!=MAGIC && id!=0x48333801))
            throw new IllegalArgumentException("Unknown Harmony380 save");
        int start=id==MAGIC?29:25;
        Sample sample=readState(Arrays.copyOfRange(bytes,4,start));
        ByteBuffer b=open(Arrays.copyOfRange(bytes,start,bytes.length),MAP);
        b.getInt();Service service=new Service(readLine(b));
        service.restore(sample.reverse(),sample.tick(),sample.dwell(),
            sample.state()!=State.PAUSED && sample.state()!=State.READY,sample.second());
        return service;
    }
}
