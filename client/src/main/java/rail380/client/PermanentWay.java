package rail380.client;

import java.io.*;
import java.util.zip.InflaterInputStream;

/** Shared 8/3-m slab meshes. Positions are relative to two sampled end frames, never to an entity. */
final class PermanentWay {
    static final double LENGTH=8.0/3;
    private final Part[][] library=new Part[5][3];
    static final class Part {
        final float[] p;
        final int[] argb;
        Part(DataInputStream data) throws IOException {
            int count=data.readInt();
            if(count<1||count>2500)throw new IOException("Bad track size");
            p=new float[count*20];
            argb=new int[count*4];
            for(int i=0;i<argb.length;i++){
                for(int k=0;k<5;k++)p[i*5+k]=data.readFloat();
                argb[i]=data.readInt()|0xff000000;
            }
        }
    }
    PermanentWay(){
        try(var in=new DataInputStream(new BufferedInputStream(new InflaterInputStream(
                PermanentWay.class.getResourceAsStream("/assets/harmony380/track.bin"))))){
            if(in.readInt()!=0x48335431) throw new IOException("Unexpected track data");
            for(var row:library)for(int j=0;j<3;j++)row[j]=new Part(in);
            if(in.read()!=-1)throw new IOException("Trailing track data");
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    Part select(int index,double distance2,boolean riding){
        // The floor and console occlude fittings closest to a seated driver.
        int lod=(!riding&&distance2<4.9*4.9)?0:(!riding&&distance2<13*13)?1:
                distance2<38*38?2:distance2<82*82?3:4;
        return library[lod][index];
    }
}
