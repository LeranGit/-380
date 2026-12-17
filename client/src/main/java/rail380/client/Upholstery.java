package rail380.client;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import rail380.client.RollingStock.Part;

/** Build seat panels once per coach. The fabric atlas is also used by the Bedrock models. */
final class Upholstery {
    private Upholstery(){}
    private record UV(float u0,float v0,float u1,float v1) {}
    private record Material(int piece,UV front,UV back,UV side,UV top) {}
    private static final Map<Integer,Material> materials=read();
    private static Map<Integer,Material> read(){
        var map=new HashMap<Integer,Material>();
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                Upholstery.class.getResourceAsStream("/assets/harmony380/seats.txt")),StandardCharsets.UTF_8))){
            for(String line;(line=in.readLine())!=null;){
                var s=line.split(" ");
                if(s.length!=18)throw new IOException("Malformed upholstery coordinates");
                var uv=new UV[4];
                for(int f=0;f<4;f++){
                    int j=2+4*f,x=Integer.parseInt(s[j]),y=Integer.parseInt(s[j+1]);
                    int X=x+Integer.parseInt(s[j+2]),Y=y+Integer.parseInt(s[j+3]);
                    if(x<0||y<0||X>1024||Y>1024||X<=x||Y<=y)throw new IOException("Seat atlas bounds");
                    uv[f]=new UV(x/1024f,y/1024f,X/1024f,Y/1024f);
                }
                map.put(Integer.parseInt(s[0],16),new Material(Integer.parseInt(s[1]),uv[0],uv[1],uv[2],uv[3]));
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        if(map.size()!=32)throw new IllegalArgumentException("Incomplete upholstery");
        return Map.copyOf(map);
    }
    static boolean fabric(Part p){return materials.containsKey(p.color());}
    private record V(double x,double y,double z) {}
    record Face(double nx,double ny,double nz,double d,int rgb,float[] v){
        boolean visible(double x,double y,double z){return nx*x+ny*y+nz*z>d;}
        Face turn(double x,double z){
            float[] pts=v.clone();
            for(int i=0;i<pts.length;i+=5){
                pts[i]=(float)(2*x-pts[i]);pts[i+2]=(float)(2*z-pts[i+2]);
            }
            return new Face(-nx,ny,-nz,d-2*(x*nx+z*nz),rgb,pts);
        }
    }
    /** Each run is ordered lower left to upper left when seen from outside. */
    private static void quad(List<Face> out,V a,V b,V c,V d,UV uv,int light){
        double x=b.x-a.x,y=b.y-a.y,z=b.z-a.z;
        double u=c.x-a.x,v=c.y-a.y,w=c.z-a.z;
        double nx=y*w-z*v,ny=z*u-x*w,nz=x*v-y*u;
        float[] pts=new float[20];
        V[] corners={a,b,c,d};
        for(int n=0;n<4;n++){
            V p=corners[n];int j=n*5;
            pts[j]=(float)p.x;pts[j+1]=(float)p.y;pts[j+2]=(float)p.z;
            pts[j+3]=n==0||n==3?uv.u0:uv.u1;pts[j+4]=n<2?uv.v1:uv.v0;
        }
        out.add(new Face(nx,ny,nz,nx*a.x+ny*a.y+nz*a.z,0xff000000|light*0x10101,pts));
    }
    private static V[] ring(double x,double X,double y,double z,double Z){
        return new V[]{new V(x,y,z),new V(X,y,z),new V(X,y,Z),new V(x,y,Z)};
    }
    private static void band(List<Face> out,V[] a,V[] b,Material m){
        quad(out,a[3],a[2],b[2],b[3],m.front,249);
        quad(out,a[1],a[0],b[0],b[1],m.back,218);
        quad(out,a[0],a[3],b[3],b[0],m.side,211);
        quad(out,a[2],a[1],b[1],b[2],m.side,222);
    }
    private static void top(List<Face> out,V[] r,Material m){
        quad(out,r[3],r[2],r[1],r[0],m.top,255);
    }
    private static UV crop(UV uv,double x,double y,double X,double Y){
        float w=uv.u1-uv.u0,h=uv.v1-uv.v0;
        return new UV(uv.u0+(float)x*w,uv.v0+(float)y*h,uv.u0+(float)X*w,uv.v0+(float)Y*h);
    }
    private static final double[] CROSS={0,.065,.17,.5,.83,.935,1};
    /** A section of the back: rear shell, two stitched bolsters, central foam.
     * x positions always cover the entire upholstery tile, even at the crown. */
    private static V[] profile(double x,double half,double y,double back,double face,double bolster,double roll){
        V[] v=new V[14];
        for(int i=0;i<7;i++){
            double t=2*CROSS[i]-1,edge=Math.abs(t);
            double u=x+half*t;
            double z=face+bolster*Math.exp(-Math.pow((edge-.76)/.23,2));
            double h=y-roll*Math.pow(edge,4);
            if(i==0||i==6)z-=.037;
            v[i]=new V(u,h,z);
            v[7+i]=new V(u,h,back+.024*Math.pow(edge,8));
        }
        return v;
    }
    private static void mould(List<Face> out,V[] a,V[] b,Material mat,double v0,double v1){
        for(int i=0;i<6;i++){
            double left=CROSS[i],right=CROSS[i+1];
            int light=i==0?209:i==5?197:i==1||i==4?248:244;
            quad(out,a[i],a[i+1],b[i+1],b[i],crop(mat.front,left,v0,right,v1),light);
        }
        for(int i:new int[]{0,1,5}){
            int j=i==1?5:i+1;
            quad(out,a[7+j],a[7+i],b[7+i],b[7+j],crop(mat.back,1-CROSS[j],v0,1-CROSS[i],v1),i==1?221:194);
        }
        var side=crop(mat.side,0,v0,1,v1);
        quad(out,a[7],a[0],b[0],b[7],side,191);
        quad(out,a[6],a[13],b[13],b[6],side,201);
    }
    private static void closeCrown(List<Face> out,V[] a,Material mat){
        for(int i=0;i<6;i++)quad(out,a[i],a[i+1],a[i+8],a[i+7],
                crop(mat.top,CROSS[i],0,CROSS[i+1],1),i==0||i==5?207:255);
    }
    private static void cushion(List<Face> out,Part pad,Material m){
        double x=pad.x0(),X=pad.x1(),z=pad.z0(),Z=pad.z1(),y=pad.y0(),Y=pad.y1();
        // Front waterfall and raised outer edges echo the stitched side seams.
        double[] depths={z,z+.17,Z-.066,Z-.024,Z};
        double[] rise={-.013,0,.023,.013,-.019};
        double[] ratio={0,.24,.873,.968,1};
        double[] across={0,.082,.5,.918,1};
        V[][] pts=new V[5][5];
        for(int i=0;i<5;i++){
            for(int j=0;j<5;j++){
                double t=across[j];
                double d=j==0||j==4?-.021:j==2?-.007:.007;
                pts[i][j]=new V(x+(X-x)*t,Y+rise[i]+d,depths[i]-(i==4&&(j==0||j==4)?.014:0));
            }
        }
        for(int i=0;i<4;i++){
            for(int j=0;j<4;j++)quad(out,pts[i+1][j],pts[i+1][j+1],pts[i][j+1],pts[i][j],
                    crop(m.top,across[j],ratio[i],across[j+1],ratio[i+1]),i<3?251:234);
            for(int j:new int[]{0,4}){
                V a=pts[i][j],b=pts[i+1][j];
                V u=new V(a.x,y,a.z),v=new V(b.x,y,b.z);
                quad(out,j==0?u:v,j==0?v:u,j==0?b:a,j==0?a:b,
                    crop(m.side,ratio[i],0,ratio[i+1],1),183);
            }
        }
        for(int i:new int[]{0,4})for(int j=0;j<4;j++){
            V a=pts[i][i==4?j:4-j],b=pts[i][i==4?j+1:3-j];
            quad(out,new V(a.x,y,a.z),new V(b.x,y,b.z),b,a,
                    crop(i==4?m.front:m.back,across[j],0,across[j+1],1),i==4?211:173);
        }
        quad(out,new V(x,y,z),new V(X,y,z),new V(X,y,Z-.014),new V(x,y,Z-.014),m.side,125);
    }
    private static Face[] detail(Part pad,Part low,Part mid,Part cap,Material m0,Material m1,Material m2,Material m3){
        ArrayList<Face> out=new ArrayList<>(110);
        cushion(out,pad,m0);
        double x=(low.x0()+low.x1())*.5,w=(low.x1()-low.x0())*.5,z=low.z0();
        V[] a=profile(x,w-.013,1.553,z+.055,z+.199,.002,0);
        V[] b=profile(x,w-.010,1.721,z+.038,z+.226,.010,0);
        V[] c=profile(x,w-.005,1.942,z+.01,z+.164,.023,0);
        V[] d=profile(x,w+.006,2.076,z-.002,z+.131,.029,0);
        V[] e=profile(x,w+.011,2.132,z-.016,z+.157,.023,0);
        V[] f=profile(x,w+.010,2.222,z-.034,z+.165,.012,.005);
        V[] g=profile(x,w+.002,2.304,z-.028,z+.149,.008,.023);
        V[] h=profile(x,w-.023,2.330,z-.005,z+.121,.001,.011);
        mould(out,a,b,m1,.68,1);
        mould(out,b,c,m1,.25,.68);
        mould(out,c,d,m1,0,.25);
        mould(out,d,e,m2,.74,1);
        mould(out,e,f,m2,.31,.74);
        mould(out,f,g,m2,0,.31);
        mould(out,g,h,m3,0,1);
        closeCrown(out,h,m3);
        return out.toArray(Face[]::new);
    }
    record Seat(double x,double z,Face[] far,Face[] near) {
        Seat turn(double shift){
            return new Seat(x,z+shift,turned(far,shift),turned(near,shift));
        }
        private Face[] turned(Face[] faces,double shift){
            return Arrays.stream(faces).map(f->f.turn(x,z+shift*.5)).toArray(Face[]::new);
        }
        Face[] level(double eyeX,double eyeZ){
            double dx=x-eyeX,dz=z-eyeZ;
            return dx*dx+dz*dz<9?near:far;
        }
    }
    static Seat[] panels(List<Part> parts){
        var seats=new ArrayList<Seat>();
        var out=new ArrayList<Face>();
        for(int i=0;i<parts.size();i++){
            var pad=parts.get(i);
            if(!fabric(pad))continue;
            var low=parts.get(++i);var mid=parts.get(++i);var cap=parts.get(++i);
            var m0=materials.get(pad.color());var m1=materials.get(low.color());
            var m2=materials.get(mid.color());var m3=materials.get(cap.color());
            if(m0.piece!=0||m1.piece!=1||m2.piece!=2||m3.piece!=3)
                throw new IllegalStateException("Out-of-order seat parts");
            // A slightly raked back and narrower rolled crown. All three bands meet at shared edges.
            V[] base=ring(pad.x0()+.005,pad.x1()-.005,pad.y0(),pad.z0(),pad.z1()-.013);
            V[] seat=ring(pad.x0(),pad.x1(),pad.y1(),pad.z0(),pad.z1());
            band(out,base,seat,m0);top(out,seat,m0);
            quad(out,base[0],base[1],base[2],base[3],m0.side,142);
            V[] a=ring(low.x0(),low.x1(),low.y0(),low.z0()+.055,low.z1()+.032);
            V[] b=ring(low.x0(),low.x1(),low.y1(),low.z0(),low.z1()-.024);
            V[] c=ring(mid.x0(),mid.x1(),mid.y1(),mid.z0(),mid.z1());
            V[] d=ring(cap.x0(),cap.x1(),cap.y1(),cap.z0(),cap.z1());
            band(out,a,b,m1);band(out,b,c,m2);band(out,c,d,m3);top(out,d,m3);
            seats.add(new Seat((pad.x0()+pad.x1())*.5,(pad.z0()+pad.z1())*.5,
                    out.toArray(Face[]::new),detail(pad,low,mid,cap,m0,m1,m2,m3)));
            out.clear();
        }
        return seats.toArray(Seat[]::new);
    }
}
