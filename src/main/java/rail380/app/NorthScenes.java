package rail380.app;

import static rail380.app.LocalStation.*;

/** Night composition and human-scale rooms. Every furnishing is real
 * geometry. Light panes are non-solid and never substitute for the roof. */
final class NorthScenes {
    private static final double G=1.11, SKY=13.91;
    private static final int WALNUT=0x513634, RED=0x9E382F, LACQUER=0xBD5545,
        JADE=0x458D7F, CELADON=0x7EA790, BRASS=0xC6945E, GOLD=0xE9BA71,
        INDIGO=0x263F58, INK=0x302E3A, LINEN=0xDFC096, FLOWER=0xDEA089,
        HONEY=0xFFD595, AMBER=0xFFBF72, MOON=0xB6E5CF;
    private final Builder b;
    private NorthScenes(Builder b){this.b=b;}
    static void finish(Builder b){
        if(!b.spatial)return;
        var s=new NorthScenes(b);
        switch(b.index+1){
            case 2->s.stars();
            case 3->s.peaches();
            case 5->s.canal();
            case 7->s.dragon();
            case 8->s.glass();
            case 10->s.opera();
            case 11->s.harvest();
            default->{}
        }
    }
    private void box(double x,double y,double z,double X,double Y,double Z,int c,Part k){
        if(X>x+.0001&&Y>y+.0001&&Z>z+.0001)b.box(x,y,z,X,Y,Z,c,true,k);
    }
    private void light(double x,double y,double z,double X,double Y,double Z,int c){
        if(X>x+.0001&&Y>y+.0001&&Z>z+.0001)b.box(x,y,z,X,Y,Z,c,false,Part.LIGHT);
    }
    private void fixture(double x,double z,double y,double r,int c,int frame){
        box(x-r-.05,y-.06,z-r-.05,x+r+.05,y,z+r+.05,frame,Part.EAVE);
        light(x-r,y,z-r,x+r,y+.33,z+r,c);
        box(x-r-.05,y+.33,z-r-.05,x+r+.05,y+.44,z+r+.05,frame,Part.EAVE);
        box(x-.034,y+.43,z-.035,x+.034,y+.72,z+.035,frame,Part.EAVE);
    }
    private void knee(double x,double z,double y,double X,double Z,int c){
        box(x,y,z,X,y+.39,Z,c,Part.FURNITURE);
        box(x-.067,y+.39,z-.073,X+.069,y+.51,Z+.072,WALNUT,Part.FURNITURE);
    }
    private void facadeStone(int c,int thresholdX){
        for(int i=0;i<b.boxes.size();i++){
            var q=b.boxes.get(i);
            if(q.part()!=Part.WALL||q.x1()<thresholdX||q.y1()-q.y0()<1.6||
                Math.max(q.x1()-q.x0(),q.z1()-q.z0())<3.9)continue;
            int color=q.rgb(),r=(color>>16)&255,g=(color>>8)&255,bb=color&255;
            if(r<173||g<146||bb<122)continue;
            if(q.y0()>6.0)continue;
            b.boxes.set(i,new Box(q.x0(),q.y0(),q.z0(),q.x1(),q.y1(),q.z1(),
                ((r+2*((c>>16)&255))/3<<16)|((g+2*((c>>8)&255))/3<<8)|(bb+2*(c&255))/3,
                true,q.part()));
        }
    }
    private void stars(){
        facadeStone(0x6D7264,8);
        // Three distinct oblique great circles, tactile as well as lit.
        double x=65.37,z=26.15,y=9.44,r=2.11;
        box(64.09,7.11,24.98,66.71,7.45,27.32,INDIGO,Part.FURNITURE);
        box(64.55,7.45,25.38,66.20,7.83,26.96,BRASS,Part.FURNITURE);
        box(65.17,7.82,25.96,65.57,8.95,26.34,JADE,Part.FURNITURE);
        for(int g=0;g<3;g++){
            double tilt=new double[]{.31,1.17,1.48}[g],r0=r-.18*g;
            for(int i=0;i<48;i++){
                double p=i*Math.PI/24,q=(i+1)*Math.PI/24,C=(g-1)*.66;
                double a=x+r0*Math.cos(p)*Math.cos(C)-r0*Math.sin(p)*Math.cos(tilt)*Math.sin(C),
                       A=x+r0*Math.cos(q)*Math.cos(C)-r0*Math.sin(q)*Math.cos(tilt)*Math.sin(C);
                double u=y+r0*Math.sin(p)*Math.sin(tilt),U=y+r0*Math.sin(q)*Math.sin(tilt);
                double t=z+r0*Math.cos(p)*Math.sin(C)+r0*Math.sin(p)*Math.cos(tilt)*Math.cos(C),
                       T=z+r0*Math.cos(q)*Math.sin(C)+r0*Math.sin(q)*Math.cos(tilt)*Math.cos(C);
                box(Math.min(a,A)-.071,Math.min(u,U)-.073,Math.min(t,T)-.071,
                    Math.max(a,A)+.073,Math.max(u,U)+.075,Math.max(t,T)+.074,
                    g==0?BRASS:g==1?JADE:GOLD,Part.EAVE);
                if(i%6==g)light(a-.067,u+.074,t-.062,a+.067,u+.146,t+.062,g==1?MOON:AMBER);
            }
        }
        box(x-.32,y-.33,z-.32,x+.33,y+.32,z+.32,GOLD,Part.FURNITURE);
        light(x-.20,y+.33,z-.21,x+.20,y+.39,z+.21,HONEY);
        // Map on the north wall: sequenced stars with very fine hand-scored
        // connections, observed from the actual top of the public stair.
        box(56.04,7.81,31.08,62.1,11.08,31.43,INDIGO,Part.WALL);
        for(double s:new double[]{56.26,61.83})
            box(s-.19,7.11,31.08,s+.19,8.01,31.66,WALNUT,Part.FURNITURE);
        for(int i=0;i<31;i++){
            double a=56.29+(i*17%29)*.191,u=8.03+(i*7%23)*.117,s=i%7==0?.083:.036;
            light(a-s,u-s,31.05,a+s,u+s,31.079,i%4==0?HONEY:MOON);
        }
        for(int i=0;i<5;i++){
            double u=8.19+i*.52;
            box(56.19,u,31.069,61.89,u+.026,31.09,BRASS,Part.EAVE);
        }
        // Light the stair successive steps from below the rail, not the sky.
        for(int i=0;i<15;i++){
            double treadZ=7.04+i*.87,treadY=G+.4*(i+1);
            for(double a:new double[]{57.02,61.17})
                light(a-.071,treadY+.51,treadZ+.26,a+.071,treadY+.57,treadZ+.62,i%3==0?MOON:HONEY);
        }
        for(double x0:new double[]{15.1,22.53,29.94,37.4}){
            light(x0-2.17,8.94,23.05,x0+2.17,9.07,23.11,MOON);
            light(x0-.86,8.64,-14.68,x0+.86,8.83,-14.62,AMBER);
        }
        for(double a:new double[]{44.36,53.89,64.69,72.84}){
            light(a-1.7,2.22,-11.68,a+1.7,2.34,-11.62,AMBER);
            light(a-.58,7.48,31.85,a+.58,7.61,31.92,MOON);
        }
    }
    private void peaches(){
        // An alternating deep red/earth interior rather than neutral block
        // walls with a single string of identical lanterns.
        double x=55.3,z=0;
        for(int i=0;i<32;i++){
            double t=i*Math.PI/16,v=(i+1)*Math.PI/16,
                a=x+17.4*Math.cos(t),A=x+17.4*Math.cos(v),
                q=z+19.2*Math.sin(t),Q=z+19.2*Math.sin(v),px=(a+A)*.5,pz=(q+Q)*.5;
            boolean opening=(px>65&&Math.abs(pz)<9.5)||(px<43&&pz>-13.7&&pz<5.9)||(pz>15&&px>57.2&&px<65.2);
            double u=px+(x-px)*.057,w=pz+(z-pz)*.057;
            if(!opening){
                for(int j=0;j<5;j++){
                    double k=.18*j,y=4.14+j*.31;
                    box(u-.63+k,y,w-.97+k,u+.64-k*.5,y+.19,w+.96-k*.5,j%2==0?RED:BRASS,Part.EAVE);
                }
                box(u-.47,G,w-.49,u+.48,G+.66,w+.50,WALNUT,Part.FURNITURE);
            }
            if(i%2==0){
                fixture(u,w,5.22,.28,i%4==0?0xF9A996:HONEY,LACQUER);
                light(u-.46,6.87,w-.073,u+.46,6.94,w+.073,AMBER);
            }
        }
        // Only the existing blossom clusters receive quiet uplight.
        for(double[] t:new double[][]{{52.1,-2.89},{58.63,-2.22},{47.96,5.41},{61.21,4.06},{54.12,14.08}})
            light(t[0]-.33,G+.027,t[1]-.33,t[0]+.33,G+.07,t[1]+.33,0xFCAA9E);
    }
    private void canal(){
        facadeStone(0x727F74,38);
        // Paint the end grain and expose multiple trim rails on each water
        // house. Lanterns alternate high eave glints and low ripple accents.
        for(int i=0;i<4;i++){
            double x=41.59+i*5.77,h=6.62+i*.67;
            for(double z:new double[]{20.1,-19.9}){
                double a=x+5.30;
                box(a,3.77,z-2.47,a+.25,6.0,z+2.42,i%2==0?JADE:INDIGO,Part.WALL);
                for(int j=0;j<9;j++){
                    double q=z-2.15+j*.49;
                    box(a+.25,4.04,q-.042,a+.31,5.78,q+.042,WALNUT,Part.EAVE);
                    if(j%3==0)light(a+.315,4.32,q-.092,a+.343,4.57,q+.092,i%2==0?MOON:HONEY);
                }
                box(a+.022,5.87,z-2.51,a+.321,6.07,z+2.53,BRASS,Part.EAVE);
                // Punched upper shop windows and sill shadows across the
                // broad sides, instead of empty runs of cream masonry.
                if(h>6.94){
                    for(int j=0;j<4;j++){
                        double q=z-1.81+1.17*j;
                        box(a+.011,6.23,q-.43,a+.21,h-.21,q+.43,INDIGO,Part.WALL);
                        box(a+.22,6.30,q-.33,a+.27,h-.38,q+.34,JADE,Part.GLASS);
                        if(j%2==0)light(a+.274,6.47,q-.12,a+.31,h-.66,q+.12,AMBER);
                        box(a+.214,6.15,q-.50,a+.354,6.31,q+.50,BRASS,Part.EAVE);
                    }
                }
                fixture(a+.67,z+1.87,h-.79,.23,HONEY,WALNUT);
            }
            for(double q:new double[]{15.30,24.83,-25.77,-16.23}){
                light(x+.79,-3.561,q-.08,x+3.78,-3.531,q+.071,i%2==0?MOON:0xA6CDC4);
                light(x+1.45,-3.560,q-.25,x+4.03,-3.536,q-.201,0x89B8B0);
            }
        }
        for(int i=0;i<13;i++){
            double z=12.30+.795*i,y=G-(G+3.75)*(i+1)/13.;
            light(65.44,y+.53,z+.17,65.51,y+.60,z+.63,i%3==0?MOON:HONEY);
        }
    }
    private void dragon(){
        facadeStone(0x617C82,37);
        // The crossover is an inhabited sky garden; coloured ribs mark
        // places to stop along the corridor without narrowing its aisle.
        for(double x:new double[]{-20.76,-9.48,2.61,15.73,28.87,40.8,54.54,67.52,78.33}){
            double z=12.74;
            knee(x-.73,z-.43,SKY,x+.71,z+.39,JADE);
            for(int j=0;j<4;j++){
                double a=x-.53+.33*j;
                box(a-.09,SKY+.51,z-.08,a+.08,SKY+.94+(j%2)*.17,z+.12,CELADON,Part.LANDSCAPE);
            }
            light(x-.58,SKY+.91,z-.17,x+.59,SKY+.96,z+.17,MOON);
            light(x-2.39,SKY+.05,9.07,x+2.45,SKY+.16,9.13,HONEY);
            if(x<41)fixture(x,9.27,16.59,.23,x<0?MOON:HONEY,JADE);
            else fixture(x,9.24,16.09,.21,MOON,JADE);
        }
        for(int i=0;i<8;i++){
            double y=1.11+6.4*(i+1),z=8.74;
            for(double[] k:new double[][]{{73.81,87.2},{94.97,105.27},{112.50,124.65}}){
                double x=k[0]+i%3*.22,X=k[1];
                box(x,y+.26,z-.11,X,y+.79,z+.19,i%2==0?JADE:INDIGO,Part.EAVE);
                light(x+.18,y+.34,z-.124,X-.20,y+.42,z-.109,i%2==0?MOON:HONEY);
                for(int j=0;j<6;j++){
                    double q=x+j*(X-x)/6+.21;
                    light(q,y+.47,z-.124,q+.104,y+.72,z-.109,MOON);
                }
            }
            // Lantern-grid line reads the individual gallery floors at night.
            for(double x:new double[]{75.64,86.7,105.84,121.56})
                fixture(x,46.42,y+1.37,.29,i%2==0?MOON:HONEY,JADE);
        }
        for(double[] t:new double[][]{{-29.96,5.80,-44.0,-33.6},{-29.98,12.1,-30.6,-5.6},
                                       {-29.98,16.5,24.4,53.4},{-29.98,20.2,41.0,64.1}}){
            for(int i=0;i<7;i++){
                double z=t[2]+(t[3]-t[2])*(i+.5)/7.;
                light(t[0]-.006,t[1],z-.48,t[0],t[1]+1.69,z+.49,i%2==0?MOON:HONEY);
            }
        }
        for(double x=77.1;x<125.7;x+=4.35){
            light(x,59.04,15.63,x+2.54,59.18,16.24,HONEY);
            light(x,59.04,39.33,x+2.54,59.18,39.93,MOON);
        }
    }
    private void glass(){
        // Clear roof bamboo is lit in narrow strips; the growing benches
        // get broad, low, warm illumination instead of piles of lamps.
        for(double x:new double[]{47.23,52.73,58.36,64.58,70.71}){
            light(x-.119,12.50,-5.36,x+.119,12.57,6.82,MOON);
            light(x-.119,8.16,-19.83,x+.119,8.23,-8.83,HONEY);
            light(x-.119,8.09,10.04,x+.119,8.17,21.36,HONEY);
        }
        for(double[] k:new double[][]{{54.6,-2.52},{59.1,-2.42},{63.08,-2.31},{61.76,3.34}}){
            double x=k[0],z=k[1];
            light(x-1.21,1.43,z+.61,x+1.19,1.49,z+.625,AMBER);
            light(x-.36,2.08,z-.31,x+.36,2.11,z+.31,MOON);
        }
    }
    private void opera(){
        // Closed proscenium stage left/right curtains and an open centre
        // with a sculpted back scene: reds give way to a teal ink mountain.
        for(int s:new int[]{-1,1}){
            double x=s<0?54.55:67.28;
            for(int i=0;i<9;i++){
                double u=x+(i-4)*.29,y=3.36+Math.abs(i-4)*.123;
                box(u-.16,y,18.90,u+.16,9.27,19.19+i%2*.12,i%2==0?RED:LACQUER,Part.WALL);
                light(u-.045,y+.38,18.873,u+.045,y+3.35,18.898,HONEY);
            }
        }
        for(int i=0;i<18;i++){
            double x=53.37+i*.91,y=8.86+1.08*Math.sin(i*Math.PI/17);
            box(x-.48,y,18.81,x+.48,10.26,19.22,i%2==0?LACQUER:RED,Part.EAVE);
            light(x-.43,y-.062,18.786,x+.43,y+.032,18.808,HONEY);
        }
        // Layered stage scenery and side light do not occupy the stage
        // access steps in the apron.
        box(55.28,2.29,26.32,67.76,7.75,26.56,INDIGO,Part.WALL);
        for(int i=0;i<25;i++){
            double x=55.53+i*.48,h=3.49+2.45*Math.pow(Math.sin(i*.37)*.42+.58,1.4);
            box(x-.245,3.14,26.20,x+.26,h,26.38,i%3==0?CELADON:JADE,Part.EAVE);
            if(i%4==0)light(x-.06,h-.08,26.167,x+.06,h+.028,26.197,MOON);
        }
        for(double x:new double[]{53.86,56.59,59.31,62.07,64.79,67.49,70.22}){
            light(x-.44,2.46,17.21,x+.44,2.57,17.43,AMBER);
            light(x-.31,10.75,18.03,x+.31,10.94,18.11,HONEY);
        }
        for(double z:new double[]{6.71,8.87,11.03})for(double x:new double[]{54.24,60.15,66.32})
            light(x-.19,G+.43,z-.47,x+.19,G+.48,z-.42,HONEY);
    }
    private void harvest(){
        // Pigmented wood spines and a woven pattern mark the large vaulted
        // roof without turning it into a flat sheet of lights.
        for(double x:new double[]{40.12,47.26,54.50,61.67,68.62}){
            for(int k=0;k<24;k++){
                double z=-26.55+53.1*k/24,Z=z+53.1/24,
                    y=8.09+8.93*Math.sin(k*Math.PI/24),Y=8.09+8.93*Math.sin((k+1)*Math.PI/24);
                if(k%3!=0)light(x-.15,Math.min(y,Y)-.46,z+.27,x+.15,Math.min(y,Y)-.37,Z-.23,k%2==0?HONEY:AMBER);
            }
            for(double q:new double[]{-25.72,25.72}){
                double y=3.74;
                box(x-.73,y,q-.067,x+.74,y+1.59,q+.068,iColor(x),Part.WALL);
                for(int j=0;j<5;j++){
                    double v=x-.55+j*.26;
                    double z=q<0?q+.069:q-.079;
                    light(v-.06,y+.31,z,v+.06,y+1.21,z+.014,HONEY);
                }
            }
        }
        for(double x:new double[]{43.39,50.72,57.45,64.01}){
            light(x-1.83,1.65,22.65,x+1.89,1.75,22.72,HONEY);
            light(x-1.83,1.65,-19.82,x+1.89,1.75,-19.75,HONEY);
        }
    }
    private static int iColor(double x){return ((int)x)%2==0?RED:WALNUT;}
}
