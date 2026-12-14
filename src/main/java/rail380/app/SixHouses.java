package rail380.app;

import java.util.ArrayList;
import java.util.List;
import static rail380.app.LocalStation.*;

/**
 * Six independent space types. The active rail hall below still uses its
 * validated ticket, entry and platform thresholds. Public approach routes
 * wind through inhabited exterior rooms to the same station.
 */
final class SixHouses {
    private static final double G=1.11;
    private static final int SHALE=0x3D4E55, LAPIS=0x294551, TEAL=0x557C75, COPPER=0xA27550,
        VERMILION=0xA7523F, WALNUT=0x604239, SILK=0xE0CAB2, TAN=0xA18770,
        BLOOM=0xDB9A84, DARK=0x394047, MOSS=0x5D7F58, GOLD=0xD6AC65,
        BLUEGLASS=0x719992, LANTERN=0xFFCF8B;
    private final Builder b;
    private SixHouses(Builder b){this.b=b;}
    static boolean has(int st){return st==1||st==2||st==4||st==7||st==9||st==10;}
    static void hall(Builder b){new SixHouses(b).railHall();}
    static void forecourt(Builder b){
        var q=new SixHouses(b);
        switch(b.index+1){
            case 2->q.observatory();
            case 3->q.peach();
            case 5->q.canal();
            case 8->q.glasshouse();
            case 10->q.theatre();
            case 11->q.harvest();
            default->throw new AssertionError();
        }
    }
    private void p(double x,double y,double z,double X,double Y,double Z,int c,Part k){
        if(X>x+.001&&Y>y+.001&&Z>z+.001)b.box(x,y,z,X,Y,Z,c,true,k);
    }
    private void glow(double x,double y,double z,double X,double Y,double Z){
        b.box(x,y,z,X,Y,Z,LANTERN,false,Part.LIGHT);
    }
    private void floor(double x,double z,double X,double Z,double y,int c){
        p(x,y-.41,z,X,y,Z,c,Part.WALKABLE);
        b.clear(x,z,X,Z,y-.44,y+2.24);
    }
    private void signFrame(double face,double y,double x,double z,int head,int leg){
        for(double q:new double[]{-z,z})
            pier(x,q-.41,face-.12,q+.41,G,y+.92,leg);
        beam(x,-z-.29,face-.045,z+.29,y-.58,y+.72,head);
        beam(x-.07,-z-.42,face-.016,z+.42,y+.67,y+.92,COPPER);
        for(double q:new double[]{-z+.48,z-.48})lantern(face-.42,q,y-.91,VERMILION);
    }
    static void canalWalk(Builder b,List<Point> route){
        var r=new SixHouses(b);
        final double x=64.40,start=12.30,delta=.795,grade=(1.11+3.75)/13.;
        r.floor(58.08,10.85,65.81,start+.01,G,COPPER);
        var p=new ArrayList<Point>();
        p.add(new Point(x,G,11.98));
        for(int i=0;i<13;i++){
            double z=start+i*delta,y=G-grade*(i+1);
            r.p(x-1.03,y-.448,z,x+1.04,y,z+delta+.001,i%3==0?TEAL:TAN,Part.STAIR);
            b.clear(x-1.07,z-.015,x+1.08,z+delta+.025,y-.46,y+2.26);
            for(double q:new double[]{x-1.09,x+1.11})
                r.p(q-.053,y-.37,z,q+.053,y+.86,z+delta+.006,WALNUT,Part.RAILING);
            p.add(new Point(x,y,z+delta*.51));
        }
        r.floor(63.51,22.60,65.84,26.21,-3.75,LAPIS);
        r.p(65.79,-3.75,22.66,65.94,-2.74,26.23,TEAL,Part.RAILING);
        r.p(63.53,-3.75,26.18,65.94,-2.75,26.32,TEAL,Part.RAILING);
        p.add(new Point(x,-3.75,24.08));
        // Reverse travel is exercised by the route checker. The authored
        // walk continues along the towpath rather than ending at its start.
        route.addAll(p);
    }
    private void pier(double x,double z,double X,double Z,double y,double Y,int c){
        p(x,y,z,X,Y,Z,c,Part.WALL);
    }
    private void beam(double x,double z,double X,double Z,double y,double Y,int c){
        p(x,y,z,X,Y,Z,c,Part.EAVE);
    }
    private void lantern(double x,double z,double y,int shade){
        beam(x-.26,z-.28,x+.26,z+.28,y-.11,y,shade);
        beam(x-.26,z-.28,x+.26,z+.28,y+.42,y+.53,shade);
        glow(x-.17,y,z-.19,x+.17,y+.42,z+.19);
        beam(x-.046,z-.047,x+.046,z+.047,y+.53,y+.96,WALNUT);
        for(double a:new double[]{-.186,.186})for(double c:new double[]{-.202,.202})
            beam(x+a-.025,z+c-.025,x+a+.025,z+c+.025,y,y+.43,shade);
    }
    private void bench(double x,double z,double y,double w,int shade){
        p(x-w*.43,y,z-.38,x+w*.43,y+.43,z+.37,TAN,Part.FURNITURE);
        p(x-w*.50,y+.38,z-.46,x+w*.50,y+.52,z+.47,shade,Part.FURNITURE);
    }
    private void jamb(double x,double z,double X,double Z,double y,double Y,int m){
        p(x,y,z,X,Y,Z,m,Part.COLUMN);
        beam(x-.10,z-.10,X+.10,Z+.10,Y-.19,Y+.10,WALNUT);
    }
    // Axis-aligned strips meet at touching seams; the lower lip and spine
    // physically join a bearing beam. Height profile differs by each design.
    private void vault(double x,double z,double X,double Z,boolean across,double base,double r,int col,int under){
        int n=22;
        for(int j=0;j<n;j++){
            double s=j/(double)n,t=(j+1)/(double)n;
            double lo=base+r*Math.sin(Math.PI*s),hi=base+r*Math.sin(Math.PI*t);
            if(across)p(x+(X-x)*s,Math.min(lo,hi)-.27,z,x+(X-x)*t+.02,Math.max(lo,hi)+.09,Z,j%8==0?under:col,Part.ROOF);
            else p(x,Math.min(lo,hi)-.27,z+(Z-z)*s,X,Math.max(lo,hi)+.09,z+(Z-z)*t+.02,j%8==0?under:col,Part.ROOF);
        }
        b.clear(x-.08,z-.08,X+.08,Z+.08,base-.33,base+r+.20);
    }
    private void railHall(){
        double f=b.front,w=b.half,y=b.roofY-.29;
        // These glazing/wall headers replace the former collection of roofs
        // with full structural framing while retaining the signed entrances.
        for(double z:new double[]{-w+.10,w-.10}){
            pier(9.04,z-.22,f+.21,z+.22,y-.32,y+1.12,b.index==4?SILK:WALNUT);
            beam(8.87,z-.45,f+.49,z+.45,y+.66,y+1.05,COPPER);
        }
        switch(b.index+1){
            case 2->{
                for(int k=0;k<4;k++){
                    double a=8.75+k*.42,c=f+.7-k*.52,q=-w+7.56*k,h=y+k*1.45;
                    floor(a,q,c,Math.min(w,q+9.45),h+1.46,k%2==0?SHALE:LAPIS);
                    if(k>0)for(double x:new double[]{a+.71,c-.91})pier(x-.29,q,x+.29,q+.38,h-1.40,h+1.24,TEAL);
                }
                vault(8.79,7.59,f+.52,w+.61,false,y+4.99,3.9,LAPIS,TEAL);
                for(double x:new double[]{10.05,18.62,28.11,37.14})lantern(x,w-2.05,y+3.45,COPPER);
            }
            case 3->{
                vault(8.57,-w-.55,f+.65,-2.7,true,y+.85,5.03,DARK,VERMILION);
                vault(8.61,2.7,f+.69,w+.50,true,y+.85,5.03,DARK,VERMILION);
                for(double x:new double[]{9.45,f-.51})pier(x-.34,-2.73,x+.34,2.73,y-.21,y+2.69,COPPER);
                beam(9.1,-2.64,f+.28,2.65,y+2.56,y+2.85,TEAL);
                p(9.1,y+2.83,-2.65,f+.28,y+2.96,2.65,BLUEGLASS,Part.GLASS);
            }
            case 5->{
                for(int k=0;k<8;k++){
                    double q=-w+k*w*.251,h=y+1.24+(k%3)*.81;
                    boolean side=(k&1)==0;
                    double x=side?8.53:9.67,X=side?f+.68:f-.69;
                    beam(x,q,X,q+.20,Math.max(10.58,y-.24),h+.19,COPPER);
                    vault(x,q,X,q+w*.255,false,h,2.67+(k%2)*.55,k%2==0?SHALE:DARK,SILK);
                }
            }
            case 8->{
                for(int k=0;k<5;k++){
                    double q=-w+k*(w*2/5),Q=q+w*2/5+.015,h=y+1.43+(k==2?3.8:k%2*1.7);
                    for(double x:new double[]{9.0,f-.24})pier(x-.19,q,x+.19,Q,Math.max(10.57,y-.24),h,TEAL);
                    vault(8.77,q,f+.22,Q,false,h,3.4,k==2?TEAL:SHALE,COPPER);
                    p(f-.147,h-.64,q+.38,f-.061,h+.41,Q-.36,BLUEGLASS,Part.GLASS);
                }
            }
            case 10->{
                vault(8.54,-w-.57,f+.51,w+.50,true,y+.75,6.89,WALNUT,COPPER);
                beam(8.88,-w-.6,f+.67,w+.57,y+.33,y+.72,VERMILION);
                for(double x:new double[]{9.19,17.69,26.19,34.69,f-.2}){
                    beam(x-.17,-w-.21,x+.17,w+.21,y+.07,y+.39,TEAL);
                    for(double z:new double[]{-w*.78,w*.78})lantern(x,z,y-.71,VERMILION);
                }
            }
            case 11->{
                vault(8.46,-w-.62,f+.72,w+.63,false,y+.48,6.84,TEAL,COPPER);
                beam(8.59,-w-.43,f+.71,-w+.27,y+.13,y+.69,COPPER);
                beam(8.59,w-.28,f+.71,w+.44,y+.13,y+.69,COPPER);
            }
        }
    }
    private void observatory(){
        // Layered dark rock forms two different public levels, linked by
        // SynthesisStation's real stair. The raised library wraps a round
        // observatory dome instead of using a row of generic square bays.
        floor(45.7,-12.32,78.79,-3.11,G,TAN);
        floor(49.81,3.14,68.40,15.40,G,SILK);
        floor(56.40,20.21,72.78,35.71,7.11,TAN);
        for(int i=0;i<7;i++){
            double u=48.36+i*.72,y=-5.28+i*1.78,z=30.19+i*.49;
            pier(u,z,70.3-i*.85,35.92,y,y+2.07,i%2==0?SHALE:LAPIS);
        }
        for(double x:new double[]{50.31,70.92})pier(x-.58,31.16,x+.58,35.28,1.11,12.67,TEAL);
        dome(61.69,30.95,13.0,10.01,4.73,LAPIS,GOLD);
        for(double x:new double[]{54.94,60.16,65.25,70.24}){
            jamb(x-.35,28.73,x+.36,29.36,7.11,13.22,TEAL);
            lantern(x,28.36,10.55,COPPER);
            bench(x,31.35,7.11,2.53,SILK);
        }
        // Terrace telescope and relief map lie to the side of the public end.
        pier(47.01,-16.22,75.26,-11.62,-5.43,G,TAN);
        floor(67.16,-17.91,72.58,-11.92,G,SHALE);
        for(double x:new double[]{47.78,55.5,63.94,73.01}){
            pier(x-.89,-15.96,x+.89,-13.44,G,4.8,TAN);
            lantern(x,-13.09,3.8,COPPER);
            bench(x,-12.4,G,2.1,LAPIS);
        }
        bridgeGate(73.4,80.91,-9.8,9.88,7.85,LAPIS,TEAL);
        signFrame(81.56,6.02,80.62,9.76,TEAL,SHALE);
        for(int i=0;i<6;i++){
            double y=5.32+i*.71,u=70.87-i*.86;
            pier(u,-28.9+i*.67,76.82,-16.51-i*.22,-6,y,i%2==0?SHALE:TAN);
        }
    }
    private void dome(double x,double z,double y,double radius,double rise,int shade,int top){
        // Bearing ring and stepped joined masonry strips.
        for(int j=0;j<21;j++){
            double a=-radius+2*radius*j/21,c=-radius+2*radius*(j+1)/21,mid=(a+c)*.5;
            double w=Math.sqrt(radius*radius-mid*mid);
            for(int i=0;i<7;i++){
                double s=-w+2*w*i/7,t=-w+2*w*(i+1)/7;
                double k=Math.hypot(mid,(s+t)*.5)/radius;
                double h=y+rise*Math.sqrt(Math.max(.03,1-k*k));
                p(x+a,y-.18,z+s,x+c+.015,h,z+t+.018,i%3==0?TEAL:shade,Part.ROOF);
            }
        }
        beam(x-.27,z-.27,x+.27,z+.27,y+rise-.1,y+rise+.94,top);
        b.clear(x-radius,z-radius,x+radius,z+radius,y-.24,y+rise+1.05);
    }
    private void bridgeGate(double x,double X,double z,double Z,double h,int tile,int crown){
        for(double a:new double[]{z,Z})pier(x,a-.62,X,a+.61,G,h+.01,WALNUT);
        vault(x-.31,z-.93,X+.42,Z+.95,false,h,3.14,tile,crown);
        beam(x-.34,z-.69,X+.42,Z+.67,h-.41,h+.04,crown);
        for(double a:new double[]{z+2.39,Z-2.39})lantern(X-.64,a,h-1.02,VERMILION);
    }
    private void peach(){
        // Two physical crescents shape a blossom yard. Floor inside the
        // wall is shaded by a red ring; entries on east and north stay open.
        double x=55.3,z=.0;
        floor(44.2,-12.42,71.42,12.72,G,0xB88274);
        floor(57.91,11.4,65.3,23.7,G,SILK);
        for(int i=0;i<32;i++){
            double t=i*Math.PI/16,v=(i+1)*Math.PI/16;
            double sx=x+17.4*Math.cos(t),sX=x+17.4*Math.cos(v);
            double sz=z+19.2*Math.sin(t),sZ=z+19.2*Math.sin(v);
            double px=(sx+sX)*.5,pz=(sz+sZ)*.5;
            boolean open=(px>65&&Math.abs(pz)<9.5)||(px<43&&pz>-13.7&&pz<5.9)||(pz>15&&px>57.2&&px<65.2);
            if(!open)pier(Math.min(sx,sX)-.45,Math.min(sz,sZ)-.45,Math.max(sx,sX)+.45,Math.max(sz,sZ)+.45,G,7.25,i%3==0?VERMILION:TAN);
            floor(Math.min(sx,sX)-1.13,Math.min(sz,sZ)-1.03,Math.max(sx,sX)+1.17,Math.max(sz,sZ)+1.05,G,COPPER);
            for(int k=0;k<5;k++){
                double a=k*.21,h=7.19+k*.31;
                beam(Math.min(sx,sX)-1.36+a,Math.min(sz,sZ)-1.33+a,Math.max(sx,sX)+1.36-a,Math.max(sz,sZ)+1.33-a,h,h+.35,k==0?VERMILION:DARK);
            }
            if(i%3==0)lantern(px,pz*.91,5.55,VERMILION);
        }
        for(double[] a:new double[][]{{52.1,-2.89},{58.63,-2.22},{47.96,5.41},{61.21,4.06},{58.92,13.32}}){
            if(a[1]>12){
                blossom(54.12,14.08,1.0);
            }else blossom(a[0],a[1],a[1]<0?1.34:1.18);
        }
        signFrame(76.43,5.62,71.18,9.19,VERMILION,WALNUT);
        floor(50.5,-7.11,60.07,-5.71,G,SILK);
        for(double x0:new double[]{51.77,55.32,58.64})bench(x0,-6.4,G,2.19,VERMILION);
    }
    private void blossom(double x,double z,double s){
        pier(x-.13,z-.14,x+.15,z+.15,G,G+2.9*s,WALNUT);
        for(int k=0;k<5;k++){
            double t=k*Math.PI*.4,r=.46+k*.069;
            for(int j=0;j<5;j++){
                double A=x+Math.cos(t)*j*.31*s,B=z+Math.sin(t)*j*.31*s,y=G+(1.84+j*.26)*s;
                pier(A-.12,B-.12,A+.13,B+.13,y-.26,y+.40,WALNUT);
                if(j>=2){
                    double w=(r-(4-j)*.048)*s;
                    p(A-w,y+.10,B-w,A+w,y+.37,B+w,k%2==0?BLOOM:0xC86562,Part.LANDSCAPE);
                    p(A-w*.62,y+.28,B-w*.62,A+w*.62,y+.55,B+w*.62,SILK,Part.LANDSCAPE);
                }
            }
        }
    }
    private void platformRafters(){
        for(double z:new double[]{-66.4,66.4})jamb(8.69,z-.21,9.03,z+.20,G,6.20,WALNUT);
    }
    private void canal(){
        platformRafters();
        // Two lower canal cuts lie under crossing boardwalks. Taller houses
        // straddle the channel and visitors still follow the street's bends.
        for(double s:new double[]{-1,1}){
            double q=s>0?12.9:-28.0,Q=s>0?26.9:-14.19;
            floor(39.58,q,64.5,Q,-3.75,SHALE);
            p(40.53,-3.74,q+.66,63.85,-3.58,Q-.68,0x487781,Part.LANDSCAPE);
            for(double z:new double[]{q+.25,Q-.29})pier(39.75,z-.28,q>0&&z<15?63.59:65.7,z+.28,-3.74,1.95,TAN);
            for(int i=0;i<4;i++){
                double x=41.59+i*5.77,h=6.62+i*.67;
                for(double z:new double[]{q+1.33,Q-1.34}){
                    pier(x-.31,z-.44,x+.52,z+.44,-3.74,h,TEAL);
                    beam(x-.62,z-.44,x+.67,z+.44,h-.48,h+.21,COPPER);
                }
                double z=s>0?q+2.19:Q-7.03,Z=s>0?q+8.75:Q-1.92;
                floor(x-.37,z,x+5.29,Z,3.75,TEAL);
                double bearing=s>0?q+1.38:Q-1.34,from=Math.min(bearing,s>0?z+.43:Z-.43),to=Math.max(bearing,s>0?z+.43:Z-.43);
                beam(x-.19,from,x+.26,to,3.35,3.77,WALNUT);
                pier(x-.37,z,x+.12,Z,3.34,h,SILK);
                pier(x+4.92,z,x+5.31,Z,3.34,h,SILK);
                p(x+.13,4.53,Z-.15,x+4.91,h-.19,Z+.17,BLUEGLASS,Part.GLASS);
                vault(x-.88,z-.79,x+5.72,Z+.79,true,h,3.35,SHALE,SILK);
                lantern(x+2.37,Z+.51,4.26,VERMILION);
            }
        }
        floor(42.51,-12.91,66.7,4.76,G,SILK);
        floor(57.61,3.76,61.51,12.74,G,COPPER);
        floor(60.7,-9.62,69.58,7.59,G,TEAL);
        bridgeGate(62.75,69.24,-9.78,8.75,6.48,SHALE,COPPER);
        signFrame(69.46,4.72,68.94,8.64,TEAL,WALNUT);
        for(double x:new double[]{46.95,52.06,57.16})bench(x,-9.88,G,2.47,WALNUT);
    }
    private void glasshouse(){
        platformRafters();
        // A raised planted nave separates low glass wings; visitors pass
        // under the rain-shedding greenhouse rather than an empty flat roof.
        for(int i=0;i<3;i++){
            double z=-20.63+i*14.87,Z=z+12.9,h=6.66+(i==1?6.28:1.88);
            floor(46.8,z,71.78,Z,G,0x987D64);
            for(double x:new double[]{47.23,52.73,58.36,64.58,70.71}){
                for(double q:new double[]{z+.31,Z-.30})
                    jamb(x-.18,q-.18,x+.18,q+.18,G,h,TEAL);
                beam(x-.20,z-.05,x+.20,Z+.05,h-.44,h+.05,WALNUT);
            }
            for(double q:new double[]{z+.25,Z-.25}){
                pier(46.8,q-.14,59.63,q+.14,G,G+.81,TAN);
                pier(63.79,q-.14,71.78,q+.14,G,G+.81,TAN);
                beam(47.1,q-.23,71.09,q+.23,h-.31,h+.12,TEAL);
            }
            for(int j=0;j<14;j++){
                double a=j/14.,c=(j+1)/14.,low=h+3.6*Math.sin(a*Math.PI),hi=h+3.6*Math.sin(c*Math.PI);
                p(46.65,Math.min(low,hi)-.25,z+12.9*a,71.96,Math.max(low,hi)+.03,z+12.9*c+.014,
                    i==1?0x75A48E:BLUEGLASS,Part.GLASS);
                if(j%3==0)beam(46.65,z+12.9*a,71.96,z+12.9*a+.12,low,low+.21,TEAL);
            }
            for(double x:new double[]{50.2,56.2,67.5})for(double q:new double[]{z+1.74,Z-1.67})
                if(i!=1||q<0)planter(x,q,2.76,(i%2)==0?MOSS:TEAL);
            b.clear(46.5,z-.06,72.16,Z+.07,G+.13,h+3.80);
        }
        signFrame(74.33,5.37,70.72,5.45,TEAL,WALNUT);
        floor(43.0,-2.6,74.5,2.91,G,0x8F654F);
        floor(59.82,2.65,63.70,21.6,G,TAN);
        // The centre nave is a cultivated room, not an empty column grid.
        // Its benches, planters and potting tables keep the existing turns
        // at x56.31 and x66.29 clear on either side.
        for(double[] row:new double[][]{{54.6,-2.52},{59.1,-2.42},{63.08,-2.31},{61.76,3.34}}){
            double x=row[0],z=row[1];
            planter(x,z,2.75,MOSS);
            bench(x,z-1.11,G,2.4,WALNUT);
            for(int i=0;i<5;i++){
                double a=x+(i-2)*.33,y=G+.64+(i%3)*.29;
                pier(a-.05,z-.05,a+.05,z+.05,G+.42,y+.49,WALNUT);
                p(a-.24,y+.21,z-.18,a+.25,y+.46,z+.19,i%2==0?BLUEGLASS:BLOOM,Part.LANDSCAPE);
            }
        }
        for(double x:new double[]{49.43,55.75,62.44,69.16})lantern(x,0,6.13,COPPER);
    }
    private void planter(double x,double z,double w,int green){
        pier(x-w*.5,z-.61,x+w*.5,z+.61,G,G+.49,TAN);
        for(int j=0;j<6;j++){
            double u=x+w*(j/6.-.41), y=G+.48+(j%3)*.33;
            pier(u-.064,z-.054,u+.071,z+.064,G+.46,y+.28,WALNUT);
            p(u-.29,y,z-.37,u+.31,y+.33,z+.38,j%2==0?green:MOSS,Part.LANDSCAPE);
        }
    }
    private void theatre(){
        // Four staggered low auditorium terraces face the stage. The
        // stepped apron and broad red roof are one station precinct.
        floor(47.7,-15.86,71.28,15.71,G,TAN);
        floor(64.81,-19.33,71.42,-13.69,G,COPPER);
        floor(72.1,-11.28,82.18,11.35,G,COPPER);
        final double z=18.52;
        floor(51.48,z-1.55,71.14,z+10.66,2.34,VERMILION);
        for(int i=0;i<3;i++)p(55.2,1.11+i*.41,z-4.25+i*.86,68.36,1.52+i*.41,z-3.35+i*.86,COPPER,Part.STAIR);
        for(double x:new double[]{52.38,70.18}){
            pier(x-.63,z+.05,x+.64,z+9.81,1.11,10.81,WALNUT);
            for(double q:new double[]{z+1.26,z+7.51})lantern(x,q,8.82,VERMILION);
        }
        pier(52.32,z+8.98,70.31,z+9.66,2.31,10.84,VERMILION);
        for(int i=0;i<9;i++){
            double x=53.22+i*1.92;
            p(x-.70,4.52,z+8.81,x+.72,8.6,z+9.00,i%2==0?TEAL:GOLD,Part.GLASS);
        }
        vault(50.85,z-1.87,71.92,z+10.68,true,10.76,6.13,DARK,VERMILION);
        for(double x:new double[]{53.57,58.46,63.24,68.57}){
            for(int i=0;i<3;i++){
                double a=10.99-i*2.16;
                floor(x-1.86,a-.41,x+1.86,a+.41,G+i*.38,TAN);
                bench(x,a,G+i*.38,3.16,i%2==0?VERMILION:TEAL);
            }
        }
        bridgeGate(77.12,82.35,-9.24,9.11,7.48,WALNUT,VERMILION);
        signFrame(83.5,5.62,82.07,9.17,VERMILION,WALNUT);
        for(double x:new double[]{47.81,54.78,61.76,70.3})planter(x,-15.09,2.67,MOSS);
    }
    private void harvest(){
        // Exposed laminated ribs weave from tall aisle sides to a single
        // clear span. A market/meeting aisle and real bench islands share
        // the roof, which has high lanterns and a translucent ridge strip.
        floor(40.15,-25.94,68.92,27.88,G,TAN);
        for(double side:new double[]{-1,1}){
            double q=side*26.37;
            pier(39.61,q-.64,69.62,q+.64,1.11,8.23,TEAL);
            for(int i=0;i<10;i++){
                double x=40.41+2.92*i;
                p(x-.79,3.05,q-.72,x+.79,7.46,q+.72,i%2==0?BLUEGLASS:COPPER,Part.GLASS);
            }
        }
        vault(38.66,-27.15,70.52,27.15,false,8.14,9.05,TEAL,COPPER);
        signFrame(70.77,5.49,69.51,7.35,COPPER,WALNUT);
        for(int i=0;i<5;i++){
            double z=-13.2+i*6.6;
            beam(69.71,z-.074,70.56,z+.075,6.62,8.13,WALNUT);
            p(70.48,6.75,z-1.23,70.61,7.72,z+1.23,i%2==0?VERMILION:GOLD,Part.WALL);
        }
        for(double x:new double[]{40.12,47.26,54.50,61.67,68.62}){
            for(int k=0;k<24;k++){
                double q=-26.65+53.3*k/24,Q=-26.65+53.3*(k+1)/24;
                double y=8.07+8.88*Math.sin(k*Math.PI/24),Y=8.07+8.88*Math.sin((k+1)*Math.PI/24);
                beam(x-.19,q,x+.19,Q+.016,Math.min(y,Y)-.46,Math.max(y,Y)+.11,k%3==0?COPPER:WALNUT);
            }
            for(double z:new double[]{-15.12,15.12})lantern(x,z,12.75,VERMILION);
        }
        for(double x:new double[]{43.38,50.71,57.44,64.01})for(double z:new double[]{-19.33,23.11}){
            bench(x,z,G,4.55,WALNUT);
            planter(x,z+(z<0?-2.26:2.38),3.75,MOSS);
        }
        for(int i=0;i<5;i++){
            double x=40.89+i*5.72,z=-10.71-(i%2)*2.8;
            bench(x,z,G,3.95,VERMILION);
            floor(x-2.3,z-1.39,x+2.37,z+1.49,G,GOLD);
        }
    }
}
