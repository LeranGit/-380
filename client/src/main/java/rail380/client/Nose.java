package rail380.client;

import java.io.*;
import java.util.Objects;
import java.util.zip.InflaterInputStream;

/** Quantised 0.4 mm end-cap coordinates. The rear car uses the same shell and switches lamps. */
final class Nose {
    record Spec(float[] xyz, int[] day, int[] tail, byte[] type, float[] planes) {}
    private final Spec[] levels=new Spec[8];
    Nose(){
        try(var in=new DataInputStream(new BufferedInputStream(new InflaterInputStream(
                Objects.requireNonNull(getClass().getResourceAsStream("/assets/harmony380/nose.bin")))))){
            if(in.readInt()!=0x48333846)throw new IOException("Nose schema");
            for(int k=0;k<8;k++)levels[k]=read(in);
            if(in.read()!=-1)throw new IOException("Unexpected data");
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    Spec get(String family,boolean detailed){
        return levels[2*Math.max(0,"ABCD".indexOf(family))+(detailed?0:1)];
    }
    private Spec read(DataInputStream stream)throws IOException{
        int n=stream.readInt();
        if(n<=0||n>8192)throw new IOException("Nose face count");
        var pos=new float[12*n];var day=new int[4*n];var tail=new int[4*n];
        var kind=new byte[n];var planes=new float[4*n];
        for(int i=0;i<n;i++){
            kind[i]=stream.readByte();
            for(int j=i*4;j<i*4+4;j++){
                for(int d=0;d<3;d++)pos[3*j+d]=stream.readShort()/2500f;
                day[j]=0xff000000|(stream.readUnsignedShort()<<8)|stream.readUnsignedByte();
                tail[j]=switch(kind[i]){
                    case 1->0xff758999;
                    case 2->day[j]==0xfffffdfa?0xffff937e:0xffea3027;
                    default->day[j];
                };
            }
            // Plane through both diagonals of the quad also handles collapsed ends at the tip.
            int t=i*12;
            float x=pos[t+6]-pos[t],y=pos[t+7]-pos[t+1],z=pos[t+8]-pos[t+2];
            float X=pos[t+9]-pos[t+3],Y=pos[t+10]-pos[t+4],Z=pos[t+11]-pos[t+5];
            float a=y*Z-z*Y,b=z*X-x*Z,c=x*Y-y*X;
            planes[i*4]=a;planes[i*4+1]=b;planes[i*4+2]=c;
            planes[i*4+3]=a*pos[t]+b*pos[t+1]+c*pos[t+2];
        }
        return new Spec(pos,day,tail,kind,planes);
    }
}
