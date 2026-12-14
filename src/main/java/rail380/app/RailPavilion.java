package rail380.app;

import java.util.List;
import static rail380.app.LocalStation.*;

/**
 * The moving trains occupy the open lower storey of this occupied rail pavilion.
 * The upper promenade connects the tower to the western hanging garden; it
 * never joins the paid platforms. No column lies on the track or either platform.
 */
final class RailPavilion {
    private static final double DECK=13.91;
    private static final int JADE=0x386455, VERDIGRIS=0x5B9280, DARK=0x242C35,
        LIMESTONE=0xBCA982, RED=0x934737, COPPER=0xC19460, LIGHT=0xFFCC87;

    static void extend(Builder b,List<Point> tour){
        var r=new RailPavilion(b);
        r.openPassage();
        r.crossing();
        r.balcony();
        r.west();
        for(int i=0;i<tour.size();i++){
            Point p=tour.get(i);
            if(Math.abs(p.x()-(b.front-5.2))<.02 && Math.abs(p.y()-DECK)<.02){
                tour.addAll(i+1,List.of(at(20,11.05),at(-10.62,11.05),at(-10.62,16.42),at(-10.62,11.05),at(-13,11.05),at(-25.4,11.05),
                    at(-25.4,6.0),at(-25.4,11.05),at(-13,11.05),at(20,11.05),p));
                return;
            }
        }
        throw new IllegalStateException("tower promenade landing missing");
    }
    private final Builder b;
    private RailPavilion(Builder b){this.b=b;}
    private static Point at(double x,double z){return new Point(x,DECK,z);}
    private void solid(double x,double y,double z,double X,double Y,double Z,int c,Part p){
        b.box(x,y,z,X,Y,Z,c,true,p);
    }
    private void glow(double x,double y,double z,double X,double Y,double Z){
        b.box(x,y,z,X,Y,Z,LIGHT,false,Part.LIGHT);
    }
    private void deck(double x,double z,double X,double Z,double y,int color){
        solid(x,y-.51,z,X,y,Z,color,Part.WALKABLE);
        b.clear(x,z,X,Z,y-.53,y+3.1);
    }
    private void endScreen(double x,double z,double X,double Z){
        solid(x,DECK,z,X,DECK+.99,Z,JADE,Part.GLASS);
        solid(x-.015,DECK+.99,z-.015,X+.015,DECK+1.07,Z+.015,COPPER,Part.RAILING);
    }
    private void openPassage(){
        // Cut only the gallery-level shoulder of the old clerestory.
        // The floor, lower station walls and original platform bridge remain.
        final double loX=-28.99, hiX=42.50, loY=DECK, hiY=16.14, loZ=9.51, hiZ=12.68;
        for(var v:List.copyOf(b.boxes)){
            if(!v.intersects(loX,loY,loZ,hiX,hiY,hiZ))continue;
            double a=Math.max(v.x0(),loX),c=Math.min(v.x1(),hiX);
            double f=Math.max(v.y0(),loY),g=Math.min(v.y1(),hiY);
            b.boxes.remove(v);
            slice(v,v.x0(),v.y0(),v.z0(),a,v.y1(),v.z1());
            slice(v,c,v.y0(),v.z0(),v.x1(),v.y1(),v.z1());
            slice(v,a,v.y0(),v.z0(),c,f,v.z1());
            slice(v,a,g,v.z0(),c,v.y1(),v.z1());
            slice(v,a,f,v.z0(),c,g,loZ);
            slice(v,a,f,hiZ,c,g,v.z1());
        }
    }
    private void slice(Box v,double x,double y,double z,double X,double Y,double Z){
        X=Math.min(X,v.x1()); Y=Math.min(Y,v.y1()); Z=Math.min(Z,v.z1());
        x=Math.max(x,v.x0()); y=Math.max(y,v.y0()); z=Math.max(z,v.z0());
        if(X>x+1e-7&&Y>y+1e-7&&Z>z+1e-7)b.box(x,y,z,X,Y,Z,v.rgb(),v.solid(),v.part());
    }
    private void crossing(){
        // Roof and beams have independent footprints and leave uninterrupted
        // train/platform tunnels. Paired shadows reveal the lower storey.
        deck(-27.9,8.94,42.31,13.44,DECK,LIMESTONE);
        endScreen(-23.2,8.90,42.34,9.0);
        endScreen(-23.2,13.44,-13.15,13.54);
        endScreen(-6.20,13.44,42.34,13.54);
        for(double x:new double[]{-23.5,-9.5,4.6,19.1,33.5}){
            for(double t:new double[]{8.68,13.7})
                solid(x-.20,DECK+1.07,t,x+.20,18.05,t+.27,RED,Part.COLUMN);
        }
        // An asymmetrical crown opens a clerestory rather than putting a
        // flat dark ceiling onto either tracks or pedestrian bay.
        for(int i=0;i<9;i++){
            double f=i/9.,g=(i+1)/9.,z=3.95+9.04*f,Z=3.95+9.04*g;
            double y=16.97+3.75*(.36*f+.64*f*f);
            solid(-29.35+2.0*f,y,z,26.20-3.7*f,y+.35,Z+.025,i%3==1?JADE:DARK,Part.ROOF);
            solid(-29.51+2.0*f,y-.125,z,-29.15+2.0*f,y+.02,Z+.02,COPPER,Part.EAVE);
            solid(25.95-3.7*f,y-.125,z,26.36-3.7*f,y+.02,Z+.02,COPPER,Part.EAVE);
        }
        for(int i=0;i<5;i++){
            double z=15.72+i*1.28,y=17.7-i*.21+i*i*.034;
            solid(-29.73+i*.28,y,z,-2.2+i*.2,y+.3,z+1.30,i%2==0?DARK:JADE,Part.ROOF);
        }
        for(double z:new double[]{3.90,20.8}){
            for(int i=0;i<12;i++){
                double f=i/12.,g=(i+1)/12.,x=-27.6+50.4*f,X=-27.6+50.4*g;
                double y=13.25+2.5*Math.sin(Math.PI*(i+.5)/12.);
                // The long scalloped crossbeam is wholly above overhead line.
                solid(x,y,z,X+.025,y+.53,z+.49,RED,Part.EAVE);
                glow(x+.08,y-.045,z+.10,X-.08,y-.009,z+.36);
            }
        }
        // A lower shadow volume explicitly defines the track floor.
        for(double q:new double[]{5.0,20.0}){
            solid(-25.9,-.72,q-.92,-24.21,q<10?13.33:16.7,q+.91,DARK,Part.WALL);
            solid(-25.94,12.49,q-1.07,-23.31,13.04,q+1.09,COPPER,Part.EAVE);
        }
        b.clear(-25.95,3.84,26.3,22.31,8.06,20.99);
    }
    private void balcony(){
        // An occupied outlook broadens the narrow longitudinal promenade.
        // The cantilever stays attached to its original deck and all work
        // lies above the catenary and both train sweep envelopes.
        deck(-13.18,13.40,-6.17,19.31,DECK,LIMESTONE);
        deck(-12.87,19.26,-6.46,20.17,DECK,JADE);
        endScreen(-13.22,13.55,-13.08,19.36);
        endScreen(-6.28,13.55,-6.12,19.36);
        endScreen(-12.99,20.11,-6.35,20.29);
        endScreen(-13.22,19.32,-12.83,20.19);
        endScreen(-6.49,19.32,-6.12,20.19);
        for(double x:new double[]{-12.55,-6.78}){
            solid(x-.29,12.80,11.49,x+.29,13.43,18.91,RED,Part.EAVE);
            solid(x-.38,DECK,18.26,x+.39,DECK+.54,19.29,JADE,Part.FURNITURE);
            glow(x-.17,DECK+.51,18.39,x+.18,DECK+.59,19.12);
        }
        solid(-11.79,DECK,18.87,-7.52,DECK+.40,19.56,JADE,Part.FURNITURE);
        solid(-11.82,DECK+.38,18.83,-7.46,DECK+.53,19.63,COPPER,Part.FURNITURE);
        glow(-11.60,DECK+.18,18.84,-7.68,DECK+.25,18.866);
    }
    private void west(){
        // View deck and four progressively staggered volumes, rather than a
        // single tall wing. Side gardens stay behind a low wind baffle.
        deck(-28.9,3.92,-23.08,19.6,DECK,LIMESTONE);
        endScreen(-29.06,3.86,-28.91,19.65);
        endScreen(-28.96,3.79,-23.04,3.93);
        endScreen(-28.96,19.56,-23.04,19.74);
        endScreen(-23.23,3.92,-23.08,8.91);
        endScreen(-23.23,13.57,-23.08,19.58);
        for(double z:new double[]{4.66,18.80}){
            solid(-28.49,DECK,z-.43,-27.12,DECK+.5,z+.44,JADE,Part.FURNITURE);
            glow(-27.1,DECK+.18,z-.27,-27.06,DECK+.38,z+.27);
        }
        shore(-29.9,-34.0,-24.60,2.9,21.8,0);
        shore(-29.9,21.8,-24.61,58.6,34.6,1);
        shore(-29.92,38.4,-25.15,67.5,25.5,2);
        shore(-29.90,-58,-25.03,-26.30,14.2,3);
    }
    private void shore(double x,double z,double X,double Z,double h,int row){
        // Every shoreline mass sits behind the platform's outermost fence;
        // deep stone piers alternate with sheltered wall recesses.
        solid(x,-1.8,z,X,h*.37,Z,row==1?0x4D5954:0x505957,Part.WALL);
        for(int j=0;j<3;j++){
            double y=-.71+j*(h*.107);
            solid(x-.02,y,z-.53,X+.13,y+.17,Z+.51,j==1?COPPER:JADE,Part.EAVE);
        }
        // West/street side gets punched-looking window panels that align
        // vertically with the deep stone breaks, not a solid painted rear.
        for(double t=z+2.0;t<Z-1.6;t+=4.03){
            double y=h*.16;
            solid(x-.041,y,t-.91,x-.001,y+1.37,t+.90,DARK,Part.WALL);
            solid(x-.053,y+1.32,t-.95,x-.002,y+1.49,t+.95,COPPER,Part.EAVE);
            if((int)(t+60)%3==0)glow(x-.062,y+.37,t-.62,x-.058,y+.53,t+.63);
        }
        for(int i=0;i<3;i++){
            double a=h*(.32+i*.21),c=h*(.55+i*.21);
            double f=z+i*(row%2==0?1.90:2.45),g=Z-i*(row%2==0?2.25:3.10);
            double inset=i*.51;
            solid(x+.2,a,f,X-inset,c,g,i==1?JADE:LIMESTONE,Part.WALL);
            for(double t=f+1.41;t<g-1.22;t+=2.57){
                solid(X-inset,a+.68,t-.48,X+.035-inset,c-.87,t+.47,JADE,Part.GLASS);
                solid(x+.179,a+.68,t-.46,x+.201,c-.87,t+.46,JADE,Part.GLASS);
                solid(x+.169,c-.89,t-.53,x+.209,c-.74,t+.53,COPPER,Part.EAVE);
                if((int)(t+60)%2==0)glow(X+.039-inset,a+.71,t-.23,X+.065-inset,a+.95,t+.23);
            }
            for(int j=0;j<5;j++){
                double zz=f-.66+j*.31,ZZ=g+.69-j*.33,y=c+j*.24+j*j*.019;
                solid(x+.07+j*.10,y,zz,X+.61-inset-j*.31,y+.26,ZZ,j==0?COPPER:DARK,Part.ROOF);
            }
        }
        b.clear(x,z,X+.64,Z,-1.86,h+2.85);
    }
}
