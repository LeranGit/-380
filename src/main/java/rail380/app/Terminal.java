package rail380.app;
import java.util.Objects;
import java.io.*;
import java.util.zip.InflaterInputStream;

/** Shared station geometry. Never sampled from blocks, identical client and server dimensions. */
public final class Terminal {
    public record Part(float x,float y,float z,float X,float Y,float Z,int rgb,boolean solid,int range){}
    public record Sign(String key,float x,float y,float z,float w,float h,int rgb,int side,int range){}
    public static final Terminal EAST=new Terminal();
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
    private Terminal(){
        try(var in=new DataInputStream(new BufferedInputStream(new InflaterInputStream(
                Objects.requireNonNull(getClass().getResourceAsStream("/assets/harmony380/terminal.bin")))))){
            int n=in.readInt(),m=in.readInt();
            if(n<1||n>16000||m<1||m>300)throw new IOException("Invalid terminal asset");
            pieces=new Part[n];signs=new Sign[m];
            for(int j=0;j<n;j++)pieces[j]=new Part(in.readFloat(),in.readFloat(),in.readFloat(),in.readFloat(),
                in.readFloat(),in.readFloat(),in.readInt(),in.readBoolean(),in.readUnsignedByte());
            glazing=java.util.Arrays.stream(pieces).filter(p->(p.rgb&0x1000000)!=0).toArray(Part[]::new);
            sectors=partition(java.util.Arrays.stream(pieces).filter(p->(p.rgb&0x1000000)==0).toArray(Part[]::new));
            for(int j=0;j<m;j++)signs[j]=new Sign(in.readUTF(),in.readFloat(),in.readFloat(),in.readFloat(),
                in.readFloat(),in.readFloat(),in.readInt(),in.readByte(),in.readUnsignedByte());
            if(in.read()!=-1)throw new IOException("Trailing terminal data");
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
}
