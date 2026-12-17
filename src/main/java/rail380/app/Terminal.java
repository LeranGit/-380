package rail380.app;
import java.util.Objects;
import java.util.ArrayList;
import java.util.BitSet;
import java.security.MessageDigest;
import java.io.*;
import java.util.zip.InflaterInputStream;

/** Shared station geometry. Never sampled from blocks, identical client and server dimensions. */
public final class Terminal {
    public static final int GLASS=0x1000000, VIEW=0x2000000;
    public record Part(float x,float y,float z,float X,float Y,float Z,int rgb,boolean solid,int range){}
    public record Sign(String key,float x,float y,float z,float w,float h,int rgb,int side,int range){}
    public static final Terminal EAST=new Terminal("terminal");
    private static final class North { static final Terminal STATION=new Terminal("shucheng"); }
    private static final class South { static final Terminal STATION=new Terminal("anqing"); }
    /** The branch index is the ordinal of a main station, not a Circuit stop. */
    public static Terminal at(int index,boolean shuttle){
        if(!shuttle)return EAST;
        return switch(index){case 0 -> North.STATION;case 2 -> South.STATION;default -> EAST;};
    }
    public final Part[] pieces;
    // Bit 24 selects the transparent railing/bridge layer. Keep collision geometry intact.
    public final Part[] glazing;
    public record Sector(double x,double y,double z,double radius,Part[] pieces){}
    public final Sector[] sectors;
    private static Sector[] partition(Part[] parts){
        var batches=new java.util.TreeMap<Integer,java.util.List<Part>>();
        for(Part p:parts){
            int x=(int)Math.floor((p.x+p.X)/40),z=(int)Math.floor((p.z+p.Z)/40);
            int key=p.X-p.x>32||p.Z-p.z>32?-100000:x*256+z;
            batches.computeIfAbsent(key,i->new java.util.ArrayList<>()).add(p);
        }
        var data=new java.util.ArrayList<Sector>();
        for(var list:batches.values()){
            double x=999,y=999,z=999,X=-999,Y=-999,Z=-999;
            for(var p:list){
                x=Math.min(x,p.x);y=Math.min(y,p.y);z=Math.min(z,p.z);
                X=Math.max(X,p.X);Y=Math.max(Y,p.Y);Z=Math.max(Z,p.Z);
            }
            data.add(new Sector((x+X)/2,(y+Y)/2,(z+Z)/2,Math.sqrt((X-x)*(X-x)+(Y-y)*(Y-y)+(Z-z)*(Z-z))/2+.02,list.toArray(Part[]::new)));
        }
        return data.toArray(Sector[]::new);
    }
    public final Sign[] signs;
    private Part[] render(String name,byte[] digest)throws IOException{
        var resource=getClass().getResourceAsStream("/assets/harmony380/"+name+"-railview.bin");
        if(resource==null)return pieces;
        try(var in=new DataInputStream(new BufferedInputStream(new InflaterInputStream(resource)))){
            if(in.readInt()!=0x48335631||!MessageDigest.isEqual(in.readNBytes(32),digest))
                throw new IOException("Rail-view patch does not match the authored terminal");
            int remove=in.readInt(),add=in.readInt();
            if(remove<1||remove>pieces.length||add<1||add>2000)throw new IOException("Rail-view limits");
            var excluded=new BitSet(pieces.length);
            for(int i=0;i<remove;i++){
                int index=in.readInt();
                if(index<0||index>=pieces.length||excluded.get(index))throw new IOException("Rail-view index");
                excluded.set(index);
            }
            var visual=new ArrayList<Part>(pieces.length-remove+add);
            for(int i=0;i<pieces.length;i++)if(!excluded.get(i))visual.add(pieces[i]);
            for(int i=0;i<add;i++){
                var q=readPart(in);
                if(q.solid()||!(q.x()<q.X()&&q.y()<q.Y()&&q.z()<q.Z()))throw new IOException("Rail-view box");
                visual.add(q);
            }
            if(in.read()!=-1)throw new IOException("Trailing rail-view data");
            return visual.toArray(Part[]::new);
        }
    }
    private static Part readPart(DataInputStream in)throws IOException{
        return new Part(in.readFloat(),in.readFloat(),in.readFloat(),in.readFloat(),in.readFloat(),in.readFloat(),
                in.readInt(),in.readBoolean(),in.readUnsignedByte());
    }
    private Terminal(String name){
        try(var raw=new InflaterInputStream(Objects.requireNonNull(getClass().getResourceAsStream("/assets/harmony380/"+name+".bin")))){
            byte[] body=raw.readAllBytes();
            var in=new DataInputStream(new ByteArrayInputStream(body));
            int n=in.readInt(),m=in.readInt();
            if(n<1||n>16000||m<1||m>300)throw new IOException("Invalid terminal asset");
            pieces=new Part[n];signs=new Sign[m];
            for(int j=0;j<n;j++)pieces[j]=readPart(in);
            byte[] digest;
            try{digest=MessageDigest.getInstance("SHA-256").digest(body);}
            catch(java.security.NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
            Part[] visuals=render(name,digest);
            glazing=java.util.Arrays.stream(visuals).filter(p->(p.rgb&GLASS)!=0).toArray(Part[]::new);
            sectors=partition(java.util.Arrays.stream(visuals).filter(p->(p.rgb&GLASS)==0).toArray(Part[]::new));
            for(int j=0;j<m;j++)signs[j]=new Sign(in.readUTF(),in.readFloat(),in.readFloat(),in.readFloat(),
                in.readFloat(),in.readFloat(),in.readInt(),in.readByte(),in.readUnsignedByte());
            if(in.read()!=-1)throw new IOException("Trailing terminal data");
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
}
