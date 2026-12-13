package rail380.client;

import java.util.ArrayList;
import java.util.List;
import rail380.app.Service;
import rail380.geometry.Route;

/** Seatback table. Local metres, hinged at the rear of the seat in front.
 * This service permits one passenger per train. A table follows the passenger's
 * particular train, vehicle and mount, and folds up as they enter the aisle. */
final class Tray {
    static final int STROKE=12;
    static final double HEIGHT=1.821, DEPTH=.247, REAR=.108;
    static final Motion LOCAL=new Motion();
    static final class Motion {
        private Route line;
        private int mount, lane, coach, step;
        private boolean open;
        void clear(){line=null;mount=lane=coach=step=0;open=false;}
        private boolean matches(Route track, Service.Sample s){
            return line==track&&mount==s.mount()&&lane==s.lane()&&coach==s.coach();
        }
        boolean toggle(Route track,Service.Sample s){
            if(track==null||s==null||!s.onboard()||s.coach()<1||s.coach()>8||s.walk()>=0)return false;
            if(!matches(track,s)){
                clear();line=track;mount=s.mount();lane=s.lane();coach=s.coach();
            }
            open=!open;
            return true;
        }
        void tick(Route track,Service.Sample s){
            if(line==null)return;
            if(s==null||!matches(track,s)){clear();return;}
            if(s.walk()>=0)open=false;
            step=Math.clamp(step+(open?1:-1),0,STROKE);
            if(step==0)clear();
        }
        int position(Route track,int index,int car){
            return track==line&&index==lane&&car==coach?step:0;
        }
    }

    interface Sink {void put(double x,double y,double z,int argb);}
    private record P(double x,double y,double z){}
    private record Face(P a,P b,P c,P d,double nx,double ny,double nz,int color) {
        boolean visible(double x,double y,double z){
            return (x-a.x)*nx+(y-a.y)*ny+(z-a.z)*nz>0;
        }
    }
    private final List<Face> faces=new ArrayList<>();
    private final double sin,cos;
    private static double ease(double x){x=Math.clamp(x,0,1);return x*x*(3-2*x);}
    private Tray(int tick,boolean detail) {
        // The rotary latch turns clear first. The reverse motion reaches the
        // upholstery before it relocks. A second tap retraces this same path.
        double angle=Math.toRadians(6+84*ease((tick-3)/9.));
        sin=Math.sin(angle);cos=Math.cos(angle);
        if(!detail){
            addBox(-.171,0,-.011,.171,DEPTH,.010,0xc8c6bd,true);
            addBox(-.012,.230,-.053,.012,.272,-.040,0x7d7c73,false);
            return;
        }
        plate(tick>3);
        for(int sign:new int[]{-1,1}){
            double x=sign*.176;
            // Short steel cheeks, pinned to the seat side frame.
            P[] side={new P(x-.008,-.223,.052),new P(x+.008,-.223,.052),
                      new P(x+.008,-.223,.096),new P(x-.008,-.223,.096)};
            P[] pin={new P(x-.008,.011,-.014),new P(x+.008,.011,-.014),
                     new P(x+.008,.011,.020),new P(x-.008,.011,.020)};
            body(pin,side,0xa5a59e);
            addBox(x-.013,-.011,-.011,x+.013,.011,.011,0x676860,false);
        }
        barrel(.000,.274,.023,-.033,.012,0x86837b);
        barrel(.000,.274,.020,-.038,-.032,0xbab8ac);
        double r=ease(tick/3.)*Math.PI/2;
        P[] a=new P[4],b=new P[4];
        for(int j=0;j<4;j++){
            double u=j==0||j==3?-.010:.010,v=j<2?-.048:.009;
            double x=u*Math.cos(r)-v*Math.sin(r),y=.274+v*Math.cos(r)+u*Math.sin(r);
            a[j]=new P(x,y,-.051);b[j]=new P(x,y,-.038);
        }
        body(a,b,0xdbd8cc);
    }
    private static final Face[][] STEPS=new Face[STROKE+1][];
    private static final Face[] FAR=new Tray(0,false).faces.toArray(Face[]::new);
    static {for(int i=0;i<=STROKE;i++)STEPS[i]=new Tray(i,true).faces.toArray(Face[]::new);}

    /** Shared reference to the centre of each cushion, from art/build.py. */
    static boolean own(boolean head,double x,double z){
        return Math.abs(x-(head?-.7125:-.802))<.025 && Math.abs(z-(head?.712:1.44525))<.025;
    }
    static void draw(Sink sink,Upholstery.Seat[] seats,boolean head,int step,double x,double y,double z){
        for(var seat:seats){
            double X=seat.x(),Z=seat.z()-.424+REAR;
            double dx=x-X,dy=y-HEIGHT,dz=z-Z;
            if(dz>.58||dz< -12||Math.abs(dx)>3.5)continue;
            int t=step!=0&&own(head,X,seat.z())?step:0;
            boolean near=dx*dx+dz*dz<4.84 || t>0;
            if(!near&&dz>0)continue;
            for(Face f:near?STEPS[t]:FAR){
                if(!f.visible(dx,dy,dz))continue;
                sink.put(f.a.x+X,f.a.y+HEIGHT,f.a.z+Z,f.color);
                sink.put(f.b.x+X,f.b.y+HEIGHT,f.b.z+Z,f.color);
                sink.put(f.c.x+X,f.c.y+HEIGHT,f.c.z+Z,f.color);
                sink.put(f.d.x+X,f.d.y+HEIGHT,f.d.z+Z,f.color);
            }
        }
    }
    private P board(double x,double y,double z){return new P(x,y*cos+z*sin,z*cos-y*sin);}
    private void add(P a,P b,P c,P d,int color){
        double u=b.x-a.x,v=b.y-a.y,w=b.z-a.z,r=d.x-a.x,s=d.y-a.y,t=d.z-a.z;
        double nx=v*t-w*s,ny=w*r-u*t,nz=u*s-v*r;
        double l=Math.sqrt(nx*nx+ny*ny+nz*nz);
        double gain=.835+(.145*ny-.047*nx)/l;
        int rgb=((int)((color>>16&255)*gain)<<16)|((int)((color>>8&255)*gain)<<8)|(int)((color&255)*gain);
        faces.add(new Face(a,b,c,d,nx,ny,nz,0xff000000|rgb));
    }
    private void body(P[] lower,P[] upper,int rgb){
        add(lower[3],lower[2],lower[1],lower[0],rgb);
        add(upper[0],upper[1],upper[2],upper[3],rgb);
        for(int i=0;i<4;i++){
            int j=(i+1)%4;add(lower[i],lower[j],upper[j],upper[i],rgb);
        }
    }
    private void barrel(double x,double y,double r,double z,double Z,int rgb){
        P[] end=new P[12],base=new P[12];
        for(int i=0;i<12;i++){
            double t=Math.PI*i/6,u=x+r*Math.cos(t),v=y+r*Math.sin(t);
            end[i]=new P(u,v,z);base[i]=new P(u,v,Z);
        }
        for(int i=0;i<12;i++){
            int j=(i+1)%12;
            add(end[i],end[j],base[j],base[i],rgb);
        }
        disk(end,new P(x,y,z),rgb,false);
    }
    private void addBox(double x,double y,double z,double X,double Y,double Z,int rgb,boolean fold){
        P[] a=new P[4],b=new P[4];
        for(int i=0;i<4;i++){
            double u=i==0||i==3?x:X,v=i<2?y:Y;
            a[i]=fold?board(u,v,z):new P(u,v,z);
            b[i]=fold?board(u,v,Z):new P(u,v,Z);
        }
        body(a,b,rgb);
    }
    private void disk(P[] pts,P centre,int color,boolean top){
        for(int i=0;i<pts.length;i+=2){
            P a=pts[i],b=pts[i+1],c=pts[(i+2)%pts.length];
            if(top)add(a,b,c,centre,color);
            else add(c,b,a,centre,color);
        }
    }
    /** Rounded rim, underside, work surface and a physically inset cup well.
     * Additional rays subdivide the straight sections when the well is visible. */
    private void plate(boolean deployed){
        List<P> contour=new ArrayList<>();
        double radius=.014,width=.171;
        for(int i=0;i<4;i++){
            double cx=(i==0||i==3?1:-1)*(width-radius);
            double cy=i<2?DEPTH-radius:radius;
            for(int j=0;j<4;j++){
                double angle=(i+j/3.)*Math.PI*.5;
                contour.add(new P(cx+radius*Math.cos(angle),cy+radius*Math.sin(angle),0));
            }
            if(deployed){
                P end=contour.get(contour.size()-1);
                for(int j=1;j<10;j++){
                    double u=1-j*.2;
                    contour.add(new P(i%2==0?end.x*u:end.x,i%2==0?end.y:DEPTH/2+(end.y-DEPTH/2)*u,0));
                }
            }
        }
        int count=contour.size();
        P[] upper=new P[count],lower=new P[count],lip=new P[count],floor=new P[count],bevel=new P[count];
        for(int i=0;i<count;i++){
            P p=contour.get(i);
            bevel[i]=board(p.x,p.y,-.007);
            lower[i]=board(p.x*.982,DEPTH/2+(p.y-DEPTH/2)*.974,-.011);
            upper[i]=board(p.x,p.y,.010);
            if(deployed){
                double x=p.x-.103,y=p.y-.066,r=Math.hypot(x,y);
                lip[i]=board(.103+.041*x/r,.066+.041*y/r,.010);
                floor[i]=board(.103+.036*x/r,.066+.036*y/r,.003);
            }
        }
        for(int i=0;i<count;i++){
            int j=(i+1)%count;
            add(lower[i],lower[j],bevel[j],bevel[i],0xdedbd0);
            add(bevel[i],bevel[j],upper[j],upper[i],0xaba99f);
            if(deployed){
                add(upper[i],upper[j],lip[j],lip[i],0xd5d3c8);
                add(lip[i],lip[j],floor[j],floor[i],0xb6b4a9);
            }
        }
        disk(lower,board(0,DEPTH/2,-.011),0xcccac0,false);
        if(deployed)disk(floor,board(.103,.066,.003),0xc7c6bc,true);
        else disk(upper,board(0,DEPTH/2,.010),0xd5d3c8,true);
    }
}
