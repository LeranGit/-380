package rail380.app;

import java.util.ArrayList;
import java.util.List;
import rail380.app.LocalStation.*;

/** White Horse's gatehouse and Wenhua's light court replace the first roofs,
 * not the passenger geometry underneath. Roofs have thickness and genuine
 * skylight apertures; the arch and the lantern hall share no roof grammar. */
final class NorthMonuments {
    private static final int BLACK=0x313343, DARK=0x454650, RED=0x9C4537,
        VERMILION=0xB3563B, BROWN=0x67403B, JADE=0x38685E, GREEN=0x629488,
        CLAY=0xA48471, LIMESTONE=0xC3A796, CREAM=0xE6CE9F, GOLD=0xC6A364, LIGHT=0xFFD283;
    private final Builder b;
    private NorthMonuments(Builder b){this.b=b;}
    static void gate(Builder b){new NorthMonuments(b).gatehouse();}
    static void hall(Builder b){new NorthMonuments(b).mingTang();}
    static void gateWalk(Builder b,List<Point> route){new NorthMonuments(b).gateTerrace(route);}
    private void gateTerrace(List<Point> route){
        final double x=93.30,start=8.86,step=.875,grade=(9.20-1.11)/21.0;
        Point front=route.getFirst();
        var p=new ArrayList<Point>(List.of(front,new Point(front.x(),1.11,2.21),new Point(x,1.11,2.21),new Point(x,1.11,start-.34)));
        a(88.51,.67,1.57,94.96,1.11,start+.012,LIMESTONE,Part.WALKABLE);
        b.clear(88.46,1.51,95.02,start+.02,.62,3.39);
        for(int j=0;j<21;j++){
            double z=start+step*j,y=1.11+grade*(j+1);
            a(x-1.50,y-.445,z,x+1.52,y,z+step+.001,j%4==0?CREAM:LIMESTONE,Part.STAIR);
            b.clear(x-1.55,z-.01,x+1.57,z+step+.022,y-.46,y+2.26);
            for(double q:new double[]{x-1.57,x+1.58})a(q-.06,y-.40,z,q+.06,y+.92,z+step+.002,JADE,Part.RAILING);
            p.add(new Point(x,y,z+step*.53));
        }
        double tip=start+21*step;
        // Continue forward above the stair before turning back along the
        // adjacent landing, so the upper promenade never caps the steps.
        a(86.2,8.79,tip-.009,94.96,9.20,tip+2.94,CLAY,Part.WALKABLE);
        a(86.19,8.79,15.18,90.75,9.20,tip+.10,LIMESTONE,Part.WALKABLE);
        b.clear(86.12,15.12,90.81,tip+.17,8.75,11.48);
        b.clear(86.12,tip-.015,95.02,tip+3.0,8.75,11.48);
        for(double z:new double[]{tip+2.86,15.21})
            a(88.69,9.21,z-.065,(z>25?94.96:90.74),10.26,z+.065,JADE,Part.RAILING);
        a(86.22,9.20,18.49,86.35,10.27,tip+2.90,JADE,Part.RAILING);
        p.add(new Point(x,9.20,tip+1.15));p.add(new Point(89.31,9.20,tip+1.15));
        p.add(new Point(89.31,9.20,16.61));p.add(new Point(88.57,9.20,16.61));
        p.addAll(List.copyOf(p.reversed()).subList(1,p.size()));
        route.addAll(1,p.subList(1,p.size()-1));
    }
    private void a(double x,double y,double z,double X,double Y,double Z,int mat,Part p){
        if(X-x>.001&&Y-y>.001&&Z-z>.001)b.box(x,y,z,X,Y,Z,mat,true,p);
    }
    private void light(double x,double y,double z,double X,double Y,double Z){
        b.box(x,y,z,X,Y,Z,LIGHT,false,Part.LIGHT);
    }
    private void lamps(double x,double z,double y,boolean tall){
        double r=tall?.36:.24,h=tall?.69:.40;
        a(x-r-.09,y-.085,z-r-.09,x+r+.09,y,z+r+.09,BROWN,Part.EAVE);
        light(x-r,y,z-r,x+r,y+h,z+r);
        a(x-r-.09,y+h,z-r-.09,x+r+.09,y+h+.091,z+r+.09,RED,Part.EAVE);
        a(x-.048,y+h+.09,z-.042,x+.048,y+h+.52,z+.042,BROWN,Part.EAVE);
        for(double m:new double[]{-r,r})for(double n:new double[]{-r,r})
            a(x+m-.028,y,z+n-.028,x+m+.028,y+h,z+n+.028,RED,Part.EAVE);
    }
    private void hip(double x,double X,double z,double Z,double y,double rise,double hip,int shingle,int lengthSteps){
        double hz=(Z-z)*.5, hx=(X-x)*.5;
        for(int i=0;i<lengthSteps;i++){
            double t=i/(double)lengthSteps,u=(i+1)/(double)lengthSteps;
            double p=y+rise*(.12*t+.88*t*t),q=y+rise*(.12*u+.88*u*u)+.14;
            double l=x+hx*t,L=x+hx*u,r=X-hx*t,R=X-hx*u;
            double f=z+hip*t,F=z+hip*u,g=Z-hip*t,G=Z-hip*u;
            a(l,p,f,L+.035,q,g,shingle,Part.ROOF);
            a(R-.035,p,f,r,q,g,shingle,Part.ROOF);
            a(L-.03,p,f,R+.03,q,F+.025,shingle,Part.ROOF);
            a(L-.03,p,G-.025,R+.03,q,g,shingle,Part.ROOF);
        }
        double m=(x+X)*.5;
        a(m-.31,y+rise-.02,z+hip-.67,m+.31,y+rise+.63,Z-hip+.67,JADE,Part.EAVE);
        for(double k:new double[]{z+hip-.68,Z-hip+.68})
            for(int i=0;i<6;i++){
                double s=i*.14, h=y+rise+.32+i*i*.025;
                a(m-.20,h,k+s*(k<0?-1:1)-.25,m+.20,h+.39,k+s*(k<0?-1:1)+.25,i<3?JADE:GOLD,Part.EAVE);
            }
        for(double side:new double[]{x,X})for(double tip:new double[]{z,Z}){
            double sx=side==x?-1:1,sz=tip==z?-1:1;
            for(int i=0;i<6;i++){
                double r=i*.31,px=side+sx*(r*.69),pz=tip+sz*r, h=y+.12+i*i*.034;
                a(px-.38,h,pz-.26,px+.38,h+.27,pz+.26,i<5?JADE:GOLD,Part.EAVE);
            }
        }
        b.clear(x-.19,z-.19,X+.19,Z+.19,y-.33,y+rise+.86);
    }
    private void corbel(double x,double z,double y,boolean reverse){
        for(int i=0;i<5;i++){
            double q=i*.22,r=.16+i*.086,h=y+.27*i;
            a(x-(reverse?q+.22:.22),h,z-r,x+(reverse?.22:q+.22),h+.29,z+r,
                i%2==0?JADE:RED,Part.EAVE);
            a(x-(reverse?q+.28:.27),h+.236,z-r-.03,x+(reverse?.27:q+.28),h+.287,z+r+.03,GOLD,Part.EAVE);
        }
    }
    private void gatehouse(){
        // Three stone frames make a genuine deep arrival, with a dark
        // soffit between arches rather than a freestanding signature sign.
        for(double beam:new double[]{75.8,79.1,85.4}){
            for(int j=0;j<11;j++){
                double t=j/11.,u=(j+1)/11.,y=1.11+6.54*t,h=1.11+6.54*u;
                double cut=8.72*Math.sqrt(1-.69*u*u);
                for(double sign:new double[]{-1,1}){
                    double p=Math.min(sign*cut,sign*10.33),q=Math.max(sign*cut,sign*10.33);
                    a(beam-.51,y,p,beam+.51,h+.012,q,j%3==1?CLAY:LIMESTONE,Part.WALL);
                }
            }
            a(beam-.57,7.66,-10.37,beam+.57,8.32,10.37,CLAY,Part.EAVE);
        }
        for(double z:new double[]{-14.8,14.8}){
            a(74.88,1.11,z-3.25,86.78,8.40,z+3.25,LIMESTONE,Part.WALL);
            for(int k=0;k<6;k++){
                double p=z-3.21+k*1.18;
                a(86.78,1.30,p,87.01,7.81,p+.19,k%2==0?CLAY:BROWN,Part.WALL);
            }
        }
        a(74.38,8.25,-18.71,88.23,9.04,18.71,CLAY,Part.WALKABLE);
        a(74.16,8.91,-19.03,88.48,9.20,19.03,CREAM,Part.EAVE);
        for(double s:new double[]{-1,1}){
            double z=s*18.31;
            a(74.20,9.16,z-.29,z>0?85.89:88.43,9.76,z+.29,LIMESTONE,Part.RAILING);
            for(int i=0;i<9;i++){
                double x=74.64+i*1.58;
                if(z<0||x<85.7)a(x-.19,9.71,z-.33,x+.22,10.13,z+.33,CLAY,Part.RAILING);
            }
        }
        // Weight resolves into two wall returns and a central transverse
        // beam; three carved openings face the public approach.
        for(double x:new double[]{76.24,86.21}){
            for(double z:new double[]{-14.27,-8.41,-2.90,2.89,8.42,14.27}){
                a(x-.26,9.19,z-.27,x+.26,16.77,z+.27,z<0?RED:VERMILION,Part.COLUMN);
                a(x-.39,9.18,z-.41,x+.39,9.57,z+.40,JADE,Part.WALL);
                corbel(x,z,15.48,x<80);
                lamps(x+(x<80?-.59:.72),z+.72,14.48,true);
            }
            for(double y:new double[]{11.06,14.46,16.49})
                a(x-.28,y,-14.45,x+.29,y+.21,14.45,y>15?GOLD:RED,Part.EAVE);
            for(int i=0;i<5;i++){
                double z=-11.34+i*5.68,cap=14.13+(i==2?.55:0);
                a(x-.073,11.28,z-1.19,x+.113,cap,z+1.19,JADE,Part.GLASS);
                for(int j=0;j<7;j++){
                    double q=z-1.02+j*.34;
                    a(x+.127,11.45,q-.033,x+.166,cap-.17,q+.034,BROWN,Part.EAVE);
                }
                for(double y:new double[]{12.25,13.05})
                    a(x+.14,y,z-1.11,x+.19,y+.058,z+1.12,GOLD,Part.EAVE);
            }
        }
        a(76.0,9.19,-14.52,86.48,15.02,-14.15,RED,Part.WALL);
        a(76.0,9.19,14.15,86.48,15.02,14.52,RED,Part.WALL);
        hip(72.9,90.31,-17.18,17.19,16.77,4.12,6.40,BLACK,12);
        // The upper story stands above the lower skirt; its lanterns
        // and layered painted corbels can be seen in silhouette.
        a(77.67,19.46,-10.9,85.66,20.18,10.9,JADE,Part.WALKABLE);
        for(double x:new double[]{78.08,85.33}){
            a(x-.26,20.14,-10.53,x+.25,24.94,10.47,RED,Part.WALL);
            for(int j=0;j<7;j++){
                double z=-8.88+j*2.96;
                a(x+(x<80?-.31:.25),20.82,z-.93,x+(x<80?-.24:.31),24.01,z+.93,JADE,Part.GLASS);
                corbel(x,z,23.77,x<80);
            }
        }
        hip(75.36,87.86,-12.37,12.43,24.88,4.39,5.80,DARK,11);
        for(double z:new double[]{-8.7,-4.3,0,4.3,8.7}){
            lamps(88.68,z,16.05,true);
            a(87.97,16.83,z-.063,88.76,16.92,z+.064,RED,Part.EAVE);
        }
        b.clear(74.10,-19.3,89.0,19.3,7.62,25.12);
    }
    /**
     * Emit an eight-sided stationary ring of thin slabs. Unlike a square
     * filled lid, every level is cut out around the matching octagonal void.
     */
    private void ring(double x,double z,double r,double hole,double y,double Y,int col,Part part,int n){
        double dz=2*r/n;
        for(int i=0;i<n;i++){
            double z0=-r+i*dz,z1=z0+dz,w=r-Math.max(0,Math.abs((z0+z1)*.5)-r*.48);
            if(z0>=hole||z1<=-hole){
                a(x-w,y,z+z0,x+w,Y,z+z1+.012,col,part);
            }else{
                double I=Math.max(.0,Math.min(Math.abs(z0),Math.abs(z1)));
                double h=hole-Math.max(0,I-hole*.49);
                a(x-w,y,z+z0,x-h,Y,z+z1+.012,col,part);
                a(x+h,y,z+z0,x+w,Y,z+z1+.012,col,part);
            }
        }
    }
    private void ringRoof(double x,double z,double r,double hole,double y,double rise,int material){
        // Common z rows across all nine roof bands. Each band's inner edge
        // is the next band's outer edge, so the four hips don't leak sky.
        int rows=(int)Math.ceil(2*r/.79);
        for(int i=0;i<rows;i++){
            double lo=-r+2*r*i/rows, hi=-r+2*r*(i+1)/rows;
            double t=Math.abs((lo+hi)*.5);
            for(int j=0;j<9;j++){
                double m=j/9.,n=(j+1)/9.;
                double R=r-(r-hole)*m, H=r-(r-hole)*n;
                if(t>R)continue;
                double outer=Math.min(R,1.48*R-t),inner=t>H?0:Math.min(H,1.48*H-t);
                double low=y-.41+rise*(m*.22+.78*m*m),high=y+rise*(n*.22+.78*n*n)+.126;
                int c=j==0?JADE:material;
                if(inner<=.001)a(x-outer,low,z+lo,x+outer,high,z+hi+.015,c,Part.ROOF);
                else {
                    a(x-outer,low,z+lo,x-inner+.018,high,z+hi+.015,c,Part.ROOF);
                    a(x+inner-.018,low,z+lo,x+outer,high,z+hi+.015,c,Part.ROOF);
                }
            }
        }
        ring(x,z,r+.17,r-.60,y-.21,y+.03,GOLD,Part.EAVE,28);
        b.clear(x-r-.24,z-r-.24,x+r+.24,z+r+.24,y-.31,y+rise+.31);
    }
    private void mingTang(){
        double x=66.05,z=-5.85;
        // Major load lines on eight corners, perimeter masonry at base.
        // The useful room and boarding path stay open between them.
        for(double[] pair:new double[][]{{-10.43,-12.2},{10.19,-12.1},{13.08,-7.9},
                 {13.03,7.11},{6.58,11.01},{-10.13,10.4},{-13.98,6.6},{-13.82,-6.7}}){
            double u=x+pair[0],v=z+pair[1];
            double bottom=pair[0]>0&&v>-1?3.62:1.11;
            if(bottom>3)a(u-.67,1.11,v-.66,u+.67,bottom,v-.42,LIMESTONE,Part.WALL);
            a(u-.41,bottom,v-.42,u+.41,11.92,v+.42,pair[1]>0?RED:JADE,Part.COLUMN);
            a(u-.65,11.77,v-.66,u+.65,12.49,v+.66,BROWN,Part.WALL);
            for(int j=0;j<4;j++){
                double r=.49+j*.20,h=11.06+j*.25;
                a(u-r,h,v-r,u+r,h+.28,v+r,j%2==0?JADE:RED,Part.EAVE);
            }
            lamps(u+(pair[0]<0?.93:-.94),v,8.90,true);
        }
        ringRoof(x,z,18.92,12.02,12.4,4.32,DARK);
        ring(x,z,12.21,10.5,16.65,17.33,BROWN,Part.WALKABLE,22);
        ring(x,z,12.16,11.65,17.35,19.94,JADE,Part.GLASS,22);
        ringRoof(x,z,14.37,8.40,20.26,3.75,BLACK);
        ring(x,z,8.60,7.43,23.96,24.46,BROWN,Part.WALKABLE,20);
        ring(x,z,8.58,8.21,24.47,27.05,VERMILION,Part.GLASS,20);
        ringRoof(x,z,10.12,5.40,27.19,3.35,DARK);
        // Four concentric deeps of the indoor caisson lift toward open sky:
        // warm timber outside, turquoise in the well, no opaque glass lid.
        for(int i=0;i<4;i++){
            double r=9.48-i*1.13,y=16.32+i*2.77;
            ring(x,z,r,r-.37,y,y+.28,i%2==0?RED:JADE,Part.EAVE,22);
            ring(x,z,r+.43,r+.26,y-.15,y-.052,GOLD,Part.EAVE,22);
            double tie=i==0?12.44:i==1?12.13:i==2?10.51:8.57;
            for(double sign:new double[]{-1,1}){
                double a=Math.min(sign*r,sign*tie),b=Math.max(sign*r,sign*tie);
                a(x+a,y,z-.21,x+b,y+.26,z+.21,BROWN,Part.EAVE);
                a(x-.21,y,z+a,x+.21,y+.26,z+b,BROWN,Part.EAVE);
                a(x+a,y+.22,z-.28,x+b,y+.32,z+.28,GOLD,Part.EAVE);
                a(x-.28,y+.22,z+a,x+.28,y+.32,z+b,GOLD,Part.EAVE);
            }
            for(double v:new double[]{z-r*.59,z+r*.59}){
                light(x-r+.21,y-.18,v-.82,x-r+.24,y-.09,v+.82);
                light(x+r-.24,y-.18,v-.82,x+r-.21,y-.09,v+.82);
            }
        }
        // A low freestanding ceramic model anchors an exhibit on the
        // shoulder. Upper edge halts below the uninterrupted roof view.
        a(78.9,1.11,-8.68,81.7,1.69,-5.74,LIMESTONE,Part.FURNITURE);
        for(int i=0;i<6;i++){
            double r=1.18-i*.143,y=1.69+i*.23;
            ring(80.3,-7.22,r,r*.42,y,y+.20,i%2==0?JADE:GOLD,Part.EAVE,12);
        }
        lamps(80.3,-7.22,3.80,true);
        a(80.22,4.37,-7.28,80.4,5.19,-7.15,RED,Part.EAVE);
    }
}
