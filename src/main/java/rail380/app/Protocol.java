package rail380.app;

import java.io.*;
import java.nio.*;
import java.util.*;
import rail380.geometry.Route.Point;
import rail380.app.Service.*;

/** Identical binary route format for persisted saves and one-time network setup. */
public final class Protocol {
    private Protocol(){}
    public static final byte CLEAR=0, MAP=1, UPDATE=2;
    private static final int MAGIC=0x48333802;
    public static byte[] route(Line line,int revision) {
        ByteBuffer b=ByteBuffer.allocate(13+24*line.points().size());
        b.put(MAP).putInt(revision).put((byte)line.variant().charAt(0)).putShort((short)line.cap())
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
        return new Line(variant,cap,compression,points);
    }
    public static byte[] state(Sample s) {
        return ByteBuffer.allocate(25).put(UPDATE).putInt(s.revision()).putLong(s.sequence())
                .putInt(Math.toIntExact(s.tick())).putShort((short)s.dwell()).put((byte)s.state().ordinal())
                .put((byte)((s.reverse()?1:0)|(s.highEnd()?4:0)|(s.coach()<<3))).putInt(s.mount()).array();
    }
    public static Sample readState(byte[] packet) {
        ByteBuffer b=open(packet,UPDATE);
        if(packet.length!=21 && packet.length!=25)throw new IllegalArgumentException("Invalid sample size");
        int rev=b.getInt();long seq=b.getLong();int tick=b.getInt(), dwell=b.getShort(), phase=b.get(), flags=b.get();
        if(tick<0||dwell<0||dwell>Service.DWELL||phase<0||phase>=State.values().length||flags<0||(flags>>3)>8)
            throw new IllegalArgumentException("Invalid sample");
        return new Sample(rev,seq,(flags&1)!=0,tick,dwell,State.values()[phase],b.remaining()==4?b.getInt():0,(flags&4)!=0,flags>>3);
    }
    public static byte[] save(Service s) {
        byte[] line=route(s.line,0), sample=state(s.sample(0,0,false,false));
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
            sample.state()!=State.PAUSED && sample.state()!=State.READY);
        return service;
    }
}
