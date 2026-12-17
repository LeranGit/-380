package rail380.client;

import rail380.app.LocalStation.*;
import java.util.Arrays;

/** A light study in station coordinates. Bake only the visible faces of the
 * nearest immutable layout, not the world. No block lights, tickets, hidden
 * barriers or second simulation clock. Solids use their real winding and
 * dimensions; breaking a wide face up is solely for mortar and light falloff. */
final class StationLight {
    interface Ink { void point(double x,double y,double z,int c,float u,float v); }
    static double daylight(long time){
        double a=2*Math.PI*Math.floorMod(time,24000L)/24000.;
        double t=Math.clamp(.54+1.67*Math.sin(a),0.,1.);
        return t*t*(3-2*t);
    }

    private record Light(Box source,Light next){}
    private static final int WHITE=0,PAVING=1,PLASTER=2,BRICK=3,WOOD=4,TILES=5,
        CLOUD=6,KEY=7,COFFER=8,JALI=9,PIER=10,POOL=11,FRAME=12,STEP=13,REED=14,LANTERN=15;
    private static final int R=11;
    private final int x0,z0,width,height;
    private final float[] top;
    private final long[] layers;
    private final Light[] nearby;
    private final Face[] faces;
    final SurfaceUnion skin;
    final Layout layout;
    private int sun;
    private static int grid(double v){return ((int)Math.floor(v))>>3;}
    private static int bed(double y){return Math.clamp((int)Math.floor(y+24),0,126);}

    StationLight(Layout layout){
        this.layout=layout;skin=new SurfaceUnion(layout);
        var bounds=layout.bounds();
        x0=(grid(bounds.x0())-1)*8;z0=(grid(bounds.z0())-1)*8;
        width=(grid(bounds.x1())+2)*8-x0;height=(grid(bounds.z1())+2)*8-z0;
        top=new float[width*height];
        layers=new long[2*top.length];Arrays.fill(top,Float.NEGATIVE_INFINITY);
        nearby=new Light[top.length>>6];
        faces=new Face[6*layout.boxes().size()];
        for(var p:layout.boxes())switch(p.part()){
            case LIGHT->{
                int a=Math.max(0,grid(p.x0()-x0-R)),b=Math.min(width/8-1,grid(p.x1()-x0+R));
                int z=Math.max(0,grid(p.z0()-z0-R)),Z=Math.min(height/8-1,grid(p.z1()-z0+R));
                for(int j=z;j<=Z;j++)for(int i=a;i<=b;i++){
                    int at=i+j*(width/8);
                    nearby[at]=new Light(p,nearby[at]);
                }
            }
            case WALKABLE,ROOF,EAVE,STAIR,WALL->{
                if(p.x1()-p.x0()<.32||p.z1()-p.z0()<.32)continue;
                int d=bed(p.y1());
                for(int j=(int)Math.ceil(p.z0()-.5);j<p.z1()-.5;j++){
                    for(int i=(int)Math.ceil(p.x0()-.5);i<p.x1()-.5;i++){
                        int t=i-x0+(j-z0)*width;
                        top[t]=Math.max(top[t],(float)p.y1());
                        if(p.part()!=Part.WALL)layers[2*t+(d>>6)]|=1L<<d;
                    }
                }
            }
            default->{}
        }
    }
    void time(double daylight){sun=(int)Math.round(256*Math.clamp(daylight,0,1));}

    // Reject a lamp separated by an overlying / underlying slab. This is
    // intentionally a local approximation, not a world-wide shadow ray.
    private boolean roofBetween(int k,double y,double Y){
        int lo=bed(Math.min(y,Y)+.32)+1, hi=bed(Math.max(y,Y)-.32)-1;
        if(hi<lo)return false;
        int a=2*k+(lo>>6),b=2*k+(hi>>6);
        long l=-1L<<lo,r=-1L>>>(63-(hi&63));
        return a==b?(layers[a]&l&r)!=0:((layers[a]&l)|(layers[b]&r))!=0;
    }
    private static double gap(double q,double a,double b){return q< a?a-q:q>b?q-b:0;}
    private static int rgb(double r,double g,double b){
        return Math.clamp((int)(r+.5),0,255)<<16|Math.clamp((int)(g+.5),0,255)<<8|Math.clamp((int)(b+.5),0,255);
    }
    private static long cycle(int day,int night){return (long)day<<32|night;}
    private int mix(long value){
        int a=(int)(value>>>32),b=(int)value;
        int rb=((a&0xff00ff)*sun+(b&0xff00ff)*(256-sun))>>>8&0xff00ff;
        int g=((a&0xff00)*sun+(b&0xff00)*(256-sun))>>>8&0xff00;
        return 0xff000000|rb|g;
    }
    private static final double[] ASPECT={.88,.98,.69,1.04,.82,.99};
    private long bake(Box p,int dir,int tile,double x,double y,double z){
        int base=p.rgb(),r=base>>16&255,g=base>>8&255,b=base&255;
        if(p.part()==Part.LIGHT){
            return cycle(rgb(r*1.08+5,g*1.06+6,b*1.05+4),rgb(r*1.23+28,g*1.09+13,b*.98+4));
        }
        int a=(int)Math.floor(x)-x0,f=(int)Math.floor(z)-z0,k=a+f*width;
        double open=top[k]<=y+.47?.44:.04;
        if(top[k+2]<=y+.47)open+=.14;if(top[k-2]<=y+.47)open+=.14;
        if(top[k+2*width]<=y+.47)open+=.14;if(top[k-2*width]<=y+.47)open+=.14;
        double amber=0,jade=0;
        for(Light lamp=nearby[(a>>3)+(f>>3)*(width/8)];lamp!=null;lamp=lamp.next){
            var m=lamp.source;
            double dx=gap(x,m.x0(),m.x1()),dy=gap(y,m.y0(),m.y1()),dz=gap(z,m.z0(),m.z1());
            double d2=dx*dx+dy*dy+dz*dz;
            if(d2>R*R||roofBetween(k,y,(m.y0()+m.y1())*.5))continue;
            double t=1-d2/(R*R);
            double value=t*t*22/(22+d2);
            if((m.rgb()&255)>(m.rgb()>>16&255)+6)jade+=value;else amber+=value;
        }
        amber=1.25*amber/(amber+1.45);jade=1.18*jade/(jade+1.45);
        // Richer copper and cinnabar on sunlit surfaces; narrower cool
        // moonlight. Wayfinding bands remain legible even at midnight.
        boolean keep=p.part()==Part.SIGN||p.part()==Part.MARKING||p.part()==Part.SCREEN||p.part()==Part.CHECKPOINT;
        double strength=ASPECT[dir]*(tile==WHITE?1:1.075);
        double dr=strength*(.65+.38*open),db=strength*(.77+.22*open);
        double nr=strength*(.23+.035*open),nb=strength*(.33+.17*open);
        double warm=amber*(1-.55*open);
        int day=rgb(r*(dr+.31*warm+.05*jade)+14*warm,g*((dr+db)*.5+.146*warm+.18*jade)+6*warm,b*(db-.016*warm+.23*jade));
        int night=rgb(r*(nr+.91*amber+.09*jade)+24*amber+2,g*((nr+nb)*.48+.57*amber+.43*jade)+12*amber+4,b*(nb+.21*amber+.66*jade)+6);
        if(keep)night=rgb(Math.max(r*.74,night>>16&255),Math.max(g*.74,night>>8&255),Math.max(b*.79,night&255));
        return cycle(day,night);
    }

    // Coherent surfaces rather than a noisy procedural texture everywhere.
    private int material(Box p,int dir,double w,double h){
        boolean horizontal=dir==2||dir==3, broad=w>.8&&h>.64;
        int r=p.rgb()>>16&255,g=p.rgb()>>8&255,b=p.rgb()&255;
        boolean warm=r>g+22&&r>b+26;
        return switch(p.part()){
            case WALKABLE->dir==3&&broad?PAVING:dir==2&&broad?COFFER:h>.9&&w>1?BRICK:WHITE;
            case STAIR->dir==3?STEP:h>.2&&w>1?FRAME:WHITE;
            case WALL->!broad?WHITE:horizontal?PAVING:warm?(h>=2.7&&w>=2.4&&p.y1()>1?JALI:WOOD):
                r>170&&g>165?PLASTER:h>1.8&&p.y1()>1&&b>r+10?REED:BRICK;
            case EAVE->horizontal?dir==2&&broad?COFFER:WHITE:h>=.15&&w>.8?(layout.index()%3==0?KEY:CLOUD):WHITE;
            case COLUMN->!horizontal&&w>.36&&h>1.2?PIER:WHITE;
            case ROOF->dir==2&&broad?COFFER:dir==3&&w>.5&&h>.34?TILES:!horizontal&&h>.19&&w>1?FRAME:WHITE;
            case LANDSCAPE->dir==3&&b>r+25&&w>1&&h>1?POOL:WHITE;
            case FURNITURE->broad&&warm?WOOD:WHITE;
            case LIGHT->!horizontal&&h>.38&&w>.28?LANTERN:WHITE;
            default->WHITE;
        };
    }

    private static int lerp(int a,int b,double f){
        int n=Math.clamp((int)Math.round(f*256),0,256),m=256-n;
        return 0xff000000|(((a&0xff00ff)*m+(b&0xff00ff)*n)>>>8&0xff00ff)|(((a&0xff00)*m+(b&0xff00)*n)>>>8&0xff00);
    }
    private static final class Face{
        final int n,m,tile;
        final long[] colors;
        SurfaceUnion.Rect[][] cuts;
        Face(int n,int m,int tile){
            this.n=n;this.m=m;this.tile=tile;
            colors=new long[(n+1)*(m+1)];
        }
    }

    void draw(Ink out,int id,Box b,double eyeX,double eyeY,double eyeZ){
        double x=b.x0(),y=b.y0(),z=b.z0(),X=b.x1(),Y=b.y1(),Z=b.z1();
        if(eyeX<x)face(out,id,b,0,x,y,z,0,0,Z-z,0,Y-y,0);
        else if(eyeX>X)face(out,id,b,1,X,y,Z,0,0,z-Z,0,Y-y,0);
        if(eyeY<y)face(out,id,b,2,x,y,z,X-x,0,0,0,0,Z-z);
        else if(eyeY>Y)face(out,id,b,3,x,Y,Z,X-x,0,0,0,0,z-Z);
        if(eyeZ<z)face(out,id,b,4,X,y,z,x-X,0,0,0,Y-y,0);
        else if(eyeZ>Z)face(out,id,b,5,x,y,Z,X-x,0,0,0,Y-y,0);
    }

    private void face(Ink out,int id,Box p,int dir,double x,double y,double z,
                      double a,double b,double c,double d,double e,double f){
        int key=id*6+dir;
        var patch=faces[key];
        if(patch==null){
            double w=Math.abs(a+c),h=Math.abs(e+f);
            int tile=material(p,dir,w,h);
            double span=switch(tile){
                case CLOUD,KEY,FRAME,STEP->4.8;
                case PAVING,COFFER,WOOD,BRICK->4.5;
                case TILES,POOL,REED->5.9;
                case JALI->3.5;
                case PIER->100;
                case WHITE->10;
                default->6;
            };
            int u=Math.clamp((int)Math.round(w/span),1,56);
            int v=h>29&&p.y0()<-24?1:Math.clamp((int)Math.round(h/span),1,44);
            patch=faces[key]=new Face(u,v,tile);
            patch.cuts=skin.tiles(key,x,y,z,a+c,e+f,u,v);
            for(int j=0;j<=v;j++)for(int i=0;i<=u;i++){
                double s=i/(double)u,t=j/(double)v;
                patch.colors[i+j*(u+1)]=bake(p,dir,tile,x+a*s+d*t,y+b*s+e*t,z+c*s+f*t);
            }
        }
        int n=patch.n,m=patch.m;
        float u=((patch.tile&3)*256+1)/1024f,v=((patch.tile>>2)*256+1)/1024f,U=u+254/1024f,V=v+254/1024f;
        a/=n;b/=n;c/=n;d/=m;e/=m;f/=m;
        for(int j=0;j<m;j++)for(int i=0;i<n;i++){
            int start=j*(n+1)+i;
            double X=x+a*i+d*j,Y=y+b*i+e*j,Z=z+c*i+f*j;
            var pieces=patch.cuts==null?null:patch.cuts[i+j*n];
            if(pieces!=null){
                if(pieces.length==0)continue;
                int a0=mix(patch.colors[start]),a1=mix(patch.colors[start+1]);
                int b0=mix(patch.colors[start+n+1]),b1=mix(patch.colors[start+n+2]);
                for(var q:pieces)for(int k=0;k<4;k++){
                    double S=(k==1||k==2?q.r():q.l())-i,T=(k>=2?q.t():q.b())-j;
                    int color=lerp(lerp(a0,a1,S),lerp(b0,b1,S),T);
                    out.point(X+a*S+d*T,Y+b*S+e*T,Z+c*S+f*T,color,(float)(u+(U-u)*S),(float)(V+(v-V)*T));
                }
                continue;
            }
            out.point(X,Y,Z,mix(patch.colors[start]),u,V);
            out.point(X+a,Y+b,Z+c,mix(patch.colors[start+1]),U,V);
            out.point(X+a+d,Y+b+e,Z+c+f,mix(patch.colors[start+n+2]),U,v);
            out.point(X+d,Y+e,Z+f,mix(patch.colors[start+n+1]),u,v);
        }
    }
}
