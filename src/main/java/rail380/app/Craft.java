package rail380.app;

import rail380.app.LocalStation.*;
import static rail380.app.LocalStation.Part.*;

/**
 * Construction vocabulary for individual local works. X points toward town,
 * Z runs alongside the tracks. Coordinates are physical metres, not block
 * positions. Leave the sky, rock below foundations and ground outside the
 * occupied outline alone. Caller explicitly reserves passenger headroom.
 */
class Craft {
    static final int INK=0x213741, JADE=0x285655, TERN=0x448380, MOSS=0x638064, BRONZE=0xB68852,
        SLATE=0x607678, WARM=0xFFD88A, PEARL=0xEEDFC4, GOLD=0xD79A4B, WOOD=0x754437, ROCK=0x817666,
        CINNABAR=0xAD402E, FIRE=0xCE5137, VELVET=0x743134, LAKE=0x36808B, CORAL=0xD6856E,
        CLOUD=0xB9C8BA, SAND=0xC9B28A, SHADE=0x203E3A, RICE=0xF8EACA, NIGHT=0x21304A;
    final LocalStation.Builder b;
    Craft(LocalStation.Builder b){this.b=b;}

    void solid(double x,double y,double z,double X,double Y,double Z,int ink,Part p){
        if(!(x<X&&y<Y&&z<Z))throw new IllegalArgumentException("empty component "+p+" at "+x+" "+y+" "+z);
        b.box(x,y,z,X,Y,Z,ink,true,p);
        if(!b.spatial||x<=17.2||y<.68)b.clear(x,z,X,Z,y-.015,Y+.04);
    }
    void wall(double x,double z,double X,double Z,double y,double Y,int ink){
        solid(x,y,z,X,Y,Z,ink,WALL);
    }
    void trim(double x,double z,double X,double Z,double y,double h,int ink){
        solid(x,y,z,X,y+h,Z,ink,EAVE);
    }
    void deck(double x,double z,double X,double Z,double y,int ink){
        solid(x,y-.37,z,X,y,Z,ink,WALKABLE);
        b.clear(x,z,X,Z,y-.39,y+2.35);
    }
    void beam(double x,double z,double X,double Z,double y,double h,int ink){
        solid(x,y,z,X,y+h,Z,ink,ROOF);
    }
    void post(double x,double y,double z,double r,double h,int ink){
        solid(x-r,y,z-r,x+r,y+h,z+r,ink,COLUMN);
    }
    void pane(double x,double z,double X,double Z,double y,double Y,int ink){
        solid(x,y,z,X,Y,Z,ink,GLASS);
    }
    void shade(double x,double z,double X,double Z,double y,double Y,int ink){
        solid(x,y,z,X,Y,Z,ink,RAILING);
    }
    void light(double x,double y,double z,double X,double Y,double Z,int c){
        solid(x,y,z,X,Y,Z,c,LIGHT);
    }
    void lantern(double x,double y,double z,double k,int ink){
        double d=.37*k,m=.52*k,h=k*1.1;
        trim(x-m,z-m,x+m,z+m,y-.14*k,.14*k,INK);
        light(x-d,y,z-d,x+d,y+h,z+d,ink);
        trim(x-m,z-m,x+m,z+m,y+h,.13*k,BRONZE);
        post(x,y-.4*k,z,.069*k,.26*k,FIRE);
    }
    void balcony(double x,double z,double X,double Z,double y,int ink){
        shade(x,z,X,Z,y,y+.94,ink);
        trim(x-.042,z-.042,X+.042,Z+.042,y+.92,.13,BRONZE);
    }
    void rest(double x,double y,double z,double w,int ink){
        for(int sign:new int[]{-1,1})wall(x+sign*w*.35-.13,z-.43,x+sign*w*.35+.13,z+.43,y,y+.4,SLATE);
        solid(x-w*.5,y+.4,z-.47,x+w*.5,y+.53,z+.47,ink,FURNITURE);
    }
    // A still glazed reservoir, with a walkable stone liner no deeper than a
    // vanilla step. This is not a source of world water or a boat simulation.
    void mirror(double x,double z,double X,double Z,double y){
        solid(x,y-.65,z,X,y-.25,Z,LAKE,LANDSCAPE);
        b.clear(x,z,X,Z,y-.7,y+2.2);
        for(int i=0;i<4;i++){
            double u=x+(X-x)*(.16+.18*i),v=z+(Z-z)*(.43+.24*Math.sin(4*i));
            for(int k=0;k<3;k++){
                double a=u+.42*Math.cos(2*k),s=v+.44*Math.sin(2*k);
                solid(a-.39,y-.264,s-.31,a+.39,y-.186,s+.31,k==0?JADE:MOSS,LANDSCAPE);
            }
            solid(u-.18,y-.21,v-.14,u+.20,y+.02,v+.19,i%2==0?RICE:CORAL,LANDSCAPE);
        }
    }
    void pine(double x,double y,double z,double h,int first,int last){
        double r=.18*h;
        post(x,y,z,h*.029,h*.78,0x5F4540);
        for(int i=0;i<5;i++){
            double a=x+h*.048*Math.cos(3*i+1),u=z+h*.052*Math.sin(2*i),w=r*(1.12-.16*i),v=y+h*(.34+.116*i);
            solid(a-w,v,u-.72*w,a+w,v+h*.162,u+.72*w,i<2?first:last,LANDSCAPE);
            if(i%2==1)solid(a-w*.52,v+.10,u-w,a+w*.52,v+h*.16,u+w,first,LANDSCAPE);
        }
    }
    void garden(double x,double z,double y,double h,int leaf){
        solid(x-1.62,y,z-1.62,x+1.62,y+.44,z+1.62,ROCK,LANDSCAPE);
        trim(x-1.72,z-1.72,x+1.72,z+1.72,y+.43,.085,SAND);
        solid(x-1.52,y+.51,z-1.52,x+1.52,y+.58,z+1.52,MOSS,LANDSCAPE);
        pine(x,y+.54,z,h,SHADE,leaf);
    }

    // Hip strips with a concave slope. Upturned corners are cantilevered
    // extensions of each end, not columns added down the concourse.
    void hip(double x,double z,double halfX,double halfZ,double y,double rise,int roof,int edge){
        boolean end=halfZ>=halfX;
        double w=end?halfX:halfZ,l=end?halfZ:halfX;
        int n=Math.clamp((int)Math.round(rise/.44),5,17);
        double t=rise/n;
        for(int k=0;k<n;k++){
            double u=k/(double)n,h=y+t*k,a=w*(1-Math.pow(u,.69))+.035,s=l-w*.82*Math.pow(u,.88);
            beam(x-(end?a:s),z-(end?s:a),x+(end?a:s),z+(end?s:a),h,t+.016,k==0?edge:roof);
        }
        double ridge=l-w*.78;
        trim(x-(end?.23:ridge),z-(end?ridge:.23),x+(end?.23:ridge),z+(end?ridge:.23),y+rise,.31,edge);
        for(int side:new int[]{-1,1})for(int sign:new int[]{-1,1}){
            for(int step=0;step<4;step++){
                double v=step*.27,r=(w*.28)*(1-v*.62);
                double a=x+side*(halfX-r+.41*step),s=z+sign*(halfZ-r+.41*step);
                trim(a-r,s-r,a+r,s+r,y+.12+step*.19,.31+step*.057,step==3?BRONZE:roof);
            }
        }
    }

    // Two arch faces: along X (true) or along Z (false). A player can walk
    // through the opening, with solid stone shoulders above the lintel.
    void arch(boolean across,double x,double z,double y,double width,double height,double cap,double depth,int material,int rim){
        int n=20;
        for(int i=0;i<n;i++){
            double a=-1.+2.*i/n,q=a+2./n;
            double h=y+height*(.50+.50*Math.sqrt(Math.max(0,1-Math.pow((a+q)*.5,2))));
            double u=a*width*.5,U=q*width*.5;
            wall(x+(across?-depth/2:u),z+(across?u:-depth/2),x+(across?depth/2:U),z+(across?U:depth/2),
                h,cap,material);
            trim(x+(across?-depth/2-.12:u),z+(across?u:-depth/2-.12),x+(across?depth/2+.12:U),z+(across?U:depth/2+.12),
                h-.08,.29,rim);
        }
    }
}
