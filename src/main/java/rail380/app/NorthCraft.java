package rail380.app;

import rail380.app.LocalStation.*;

/** Region-specific inhabited details. This pass runs after setting out the
 * original routes and does not alter thresholds, roof spans or terrain datum. */
final class NorthCraft {
    private static final int INK=0x343840, WALNUT=0x5D3732, CINNABAR=0x963D30,
        CELADON=0x42756D, MOSS=0x5B765A, JADE=0x7B9776, BRASS=0xC29D65,
        LINEN=0xE2C49D, FIRE=0xFFD28B, STONE=0x8F8173;
    private static final double G=1.11;
    private final Builder b;
    private NorthCraft(Builder b){this.b=b;}
    static void finish(Builder b){
        if(!b.spatial||SixHouses.has(b.index))return;
        var n=new NorthCraft(b);
        switch(b.index+1){
            case 2 -> n.academy();
            case 3 -> n.orchard();
            case 4 -> n.citadel();
            case 5 -> n.alley();
            case 8 -> n.grove();
            case 9 -> n.octagon();
            case 10 -> n.merchants();
            case 11 -> n.granary();
            case 16 -> n.lotus();
            case 19 -> n.market();
            default -> {}
        }
    }
    private void a(double x,double y,double z,double X,double Y,double Z,int color,Part part){
        b.box(x,y,z,X,Y,Z,color,true,part);
    }
    private void light(double x,double y,double z,double X,double Y,double Z){
        b.box(x,y,z,X,Y,Z,FIRE,false,Part.LIGHT);
    }
    /** Inlaid bay on a surface facing the station street (+x). */
    private void panel(double x,double z,double y,double wide,double high,int field,int frame,boolean lattice){
        a(x,y,z-wide*.5,x+.16,y+high,z+wide*.5,frame,Part.WALL);
        a(x+.16,y+.17,z-wide*.5+.17,x+.192,y+high-.17,z+wide*.5-.17,field,Part.WALL);
        for(double h:new double[]{y+.22,y+high-.25})
            a(x+.187,h,z-wide*.5+.14,x+.229,h+.055,z+wide*.5-.14,BRASS,Part.EAVE);
        if(!lattice)return;
        int divisions=Math.max(2,(int)(wide/.36));
        for(int i=1;i<divisions;i++){
            double q=z+wide*(i/(double)divisions-.50);
            double h=y+high*(i%2==0?.27:.43);
            a(x+.192,y+.23,q-.027,x+.237,y+high-.25,q+.027,frame,Part.EAVE);
            a(x+.192,h,q-.185,x+.238,h+.059,q+.185,BRASS,Part.EAVE);
        }
    }
    private void lamp(double x,double z,double y,boolean red){
        a(x-.022,y+.41,z-.027,x+.022,y+.73,z+.027,WALNUT,Part.EAVE);
        a(x-.225,y+.34,z-.225,x+.225,y+.42,z+.225,red?CINNABAR:INK,Part.EAVE);
        a(x-.225,y-.09,z-.225,x+.225,y,z+.225,red?CINNABAR:INK,Part.EAVE);
        light(x-.165,y,z-.165,x+.165,y+.34,z+.165);
        for(double q:new double[]{-.18,.18})for(double r:new double[]{-.18,.18})
            a(x+q-.023,y,z+r-.023,x+q+.023,y+.34,z+r+.023,WALNUT,Part.EAVE);
    }
    private void planter(double x,double z,double y,double wide,boolean peach){
        a(x-.64,y,z-wide*.50,x+.64,y+.33,z+wide*.50,STONE,Part.FURNITURE);
        a(x-.70,y+.29,z-wide*.50-.07,x+.70,y+.41,z+wide*.50+.07,CELADON,Part.EAVE);
        for(int i=0;i<5;i++){
            double q=z+wide*(i-2)*.172,h=.36+.15*((2*i+1)%3);
            a(x-.22,y+.42,q-.21,x+.21,y+.49+h,q+.22,i%2==0?JADE:MOSS,Part.LANDSCAPE);
            if(peach)a(x-.16,y+.47+h,q-.17,x+.16,y+.56+h,q+.19,i%2==0?0xB96867:0xD89C87,Part.LANDSCAPE);
        }
    }
    private void stool(double x,double z,double y){
        for(double q:new double[]{-.25,.25})a(x-.28,y,z+q-.065,x+.28,y+.35,z+q+.065,WALNUT,Part.FURNITURE);
        a(x-.34,y+.35,z-.34,x+.34,y+.49,z+.34,LINEN,Part.FURNITURE);
    }
    private void academy(){
        for(double z:new double[]{-23.25,-18.68,-14.16})
            panel(74.01,z,2.11,2.73,3.74,0x537065,WALNUT,true);
        lamp(74.70,-21.22,5.72,false);
        lamp(74.70,-16.28,5.72,false);
        // Scholar's reading bench on the broad forecourt shoulder.
        a(52.4,G,12.35,54.77,G+.44,13.22,STONE,Part.FURNITURE);
        planter(53.79,16.28,G,2.42,false);
    }
    private void orchard(){
        for(double x:new double[]{51.4,58.5,63.3})planter(x,6.21,G,1.87,true);
        for(double z:new double[]{-21.17,-16.35})panel(58.35,z,1.94,3.1,3.14,0xA87674,WALNUT,true);
        lamp(68.15,-5.1,4.38,true);
        lamp(68.15,4.9,4.38,true);
    }
    private void citadel(){
        // The massive gate owns its relief and fixtures. Red inset frame,
        // bracketed lantern and sculpted seal sit on either side of the arch.
        for(double z:new double[]{-9.3,9.3}){
            panel(83.06,z,2.07,1.55,4.17,CINNABAR,WALNUT,true);
            a(83.11,5.80,z-.07,83.79,5.88,z+.07,WALNUT,Part.EAVE);
            lamp(83.73,z,5.14,true);
        }
        panel(83.06,0,7.72,6.41,.71,WALNUT,BRASS,false);
        for(double z:new double[]{-25.13,23.90}){
            a(88.01,G,z-2.02,90.75,G+.37,z+2.03,STONE,Part.WALKABLE);
            a(88.34,G+.37,z-1.74,90.48,G+.56,z+1.75,BRASS,Part.EAVE);
            a(88.64,G+.56,z-1.24,90.14,G+1.59,z+1.24,CINNABAR,Part.FURNITURE);
            panel(90.15,z,G+1.01,1.71,.42,LINEN,WALNUT,false);
            a(89.13,G+1.56,z-.092,89.29,G+2.14,z+.092,WALNUT,Part.EAVE);
            lamp(89.21,z,G+2.13,true);
            b.clear(87.94,z-2.08,90.81,z+2.08,G-.08,G+2.87);
        }
        for(double z:new double[]{-30.76,-26.57,-21.4,21.27,25.81,30.41})
            panel(z<0?83.15:85.40,z,3.22,2.42,3.66,CELADON,WALNUT,true);
    }
    private void alley(){
        for(double z:new double[]{11.79,16.41,19.43})panel(65.81,z,1.96,1.78,3.20,0x788984,INK,true);
        lamp(66.12,10.17,4.62,false);
        planter(58.64,-8.64,G,1.78,false);
        a(53.12,G,-17.13,55.35,G+.44,-16.53,STONE,Part.FURNITURE);
    }
    private void grove(){
        for(double x:new double[]{54.1,59.4,64.5}){
            planter(x,10.61,G,1.83,false);
            lamp(x,11.23,4.76,false);
        }
        for(double z:new double[]{19.37,24.16})panel(72.78,z,2.08,3.37,3.16,0x6C8675,WALNUT,true);
    }
    private void octagon(){
        // The courtyard's punched screen and faceted standing lanterns
        // repeat the eight-sided roof only where visitors can see them.
        for(double z:new double[]{-18.73,-15.61})panel(76.60,z,2.09,2.22,3.81,0x595A79,WALNUT,true);
        for(double z:new double[]{19.84,24.62})panel(77.50,z,2.11,3.07,3.61,0x786784,WALNUT,true);
        for(double[] p:new double[][]{{80.44,-12.1},{80.44,12.32},{58.19,-22.51},{60.34,25.52}}){
            double x=p[0],q=p[1];
            a(x-.99,G,q-.95,x+.99,G+.24,q+.96,STONE,Part.WALKABLE);
            a(x-.19,G+.24,q-.19,x+.19,G+2.81,q+.19,CELADON,Part.FURNITURE);
            lamp(x,q,G+2.41,true);
            for(int i=0;i<4;i++){
                double r=.67-.111*i,h=G+3.24+i*.14;
                a(x-r,h,q-r,x+r,h+.15,q+r,i==0?BRASS:INK,Part.EAVE);
            }
        }
        for(double x=56.4;x<=71.9;x+=5.0)lamp(x,6.11,5.81,true);
    }
    private void merchants(){
        for(double x:new double[]{49.1,57.28,65.4,73.54}){
            a(x-1.32,G,-13.15,x+1.32,G+.79,-12.60,iColor(x),Part.FURNITURE);
            stool(x+.45,-11.58,G);
            a(x-1.36,4.15,-13.06,x+1.35,4.48,-12.91,WALNUT,Part.WALL);
            light(x-.89,4.26,-12.903,x+.88,4.36,-12.887);
        }
    }
    private static int iColor(double x){return ((int)x)%2==0?CELADON:CINNABAR;}
    private void granary(){
        // Long shelter reads as a rural transfer hall with real benches
        // and lanterns hovering over the quiet end, not a forest of posts.
        for(double x:new double[]{42.6,50.8,59.0}){
            a(x-.88,G,-23.23,x+.88,G+.42,-22.16,STONE,Part.FURNITURE);
            a(x-.94,G+.42,-23.25,x+.94,G+.54,-22.13,WALNUT,Part.FURNITURE);
            lamp(x,-22.57,4.29,false);
        }
        for(double z:new double[]{11.24,16.35,21.17})planter(67.14,z,G,2.01,false);
    }
    private void lotus(){
        // Inner retaining elevation at the stair foot. Mixed stone fillets
        // cast shallow shadows; carved ceramic panels do not block the stairs.
        var motif=new int[]{0x4D6F66,CELADON,JADE,0x71968A};
        for(double x:new double[]{115.42,121.82,128.22,146.72,153.17,159.62}){
            a(x-2.91,-3.65,24.40,x+2.91,-2.85,24.58,STONE,Part.WALL);
            a(x-2.87,-2.86,24.40,x+2.87,-2.68,24.68,BRASS,Part.EAVE);
            a(x-2.42,-2.55,24.41,x+2.42,.12,24.53,WALNUT,Part.WALL);
            a(x-2.29,-2.43,24.53,x+2.28,-.04,24.58,LINEN,Part.WALL);
            for(int j=0;j<13;j++){
                double q=x+(j-6)*.34,H=-1.88+.058*(j-6)*(j-6);
                a(q-.19,H-.21,24.58,q+.20,H+.08,24.639,motif[j%4],Part.EAVE);
                a(q-.17,H-.45,24.58,q+.18,H-.27,24.623,motif[(j+2)%4],Part.EAVE);
            }
            a(x-.049,.20,24.43,x+.049,.28,24.88,WALNUT,Part.EAVE);
            lamp(x,24.83,-.42,false);
        }
        // Wall along the long outside rim of the two lotus pools; illuminated
        // lower limework faces the walk, rather than the outside of the site.
        for(double q:new double[]{28.16,33.35,38.55,43.75,48.95,54.15}){
            panel(112.44,q,-2.84,3.18,2.79,0x5C7B76,WALNUT,true);
            a(112.59,-1.30,q-.054,112.97,-1.22,q+.054,WALNUT,Part.EAVE);
            lamp(112.91,q,-1.92,false);
        }
        for(double x:new double[]{130.11,137.37,145.58,152.04})
            lamp(x,58.81,3.81,false);
    }
    private void market(){
        // Reface the white blades in situ as coloured shop end walls while
        // keeping their existing collision boxes and exact clearance.
        for(int i=0;i<b.boxes.size();i++){
            var p=b.boxes.get(i);
            if(p.part()==Part.WALL&&Math.abs(p.y0()-G)<.001&&p.x0()>56&&p.x1()<187
                &&p.x1()-p.x0()>1.60&&p.x1()-p.x0()<1.63
                &&Math.abs((p.z1()+p.z0())*.5)>6.61&&Math.abs((p.z1()+p.z0())*.5)<6.65){
                b.boxes.set(i,new Box(p.x0(),p.y0(),p.z0(),p.x1(),p.y1(),p.z1(),
                    ((int)p.x0())%3==0?0x725747:0x6F463D,p.solid(),p.part()));
                double k=(p.z0()+p.z1())*.5;
                if(k>0){
                    a(p.x0()-.07,G+1.48,k-.55,p.x1()+.07,G+1.66,k+.53,BRASS,Part.EAVE);
                    a(p.x0()-.07,p.y1()-.76,k-.55,p.x1()+.07,p.y1()-.54,k+.53,CELADON,Part.EAVE);
                    lamp((p.x0()+p.x1())*.5,k-.79,p.y1()-1.54,true);
                }
            }
        }
        // Low tea seats and shops alternate at wide shoulders. The centre
        // lane, both cross streets and each stair remain fully unobstructed.
        for(double x:new double[]{81.0,102.9,114.98,136.8,144.76,166.1,173.55}){
            double s=(int)x%2==0?1:-1,z=4.47*s;
            a(x-1.66,G,z-.46,x+1.66,G+.78,z+.46,iColor(x),Part.FURNITURE);
            a(x-1.78,G+.76,z-.56,x+1.78,G+.90,z+.56,WALNUT,Part.FURNITURE);
            stool(x-.86,z-1.07*s,G);stool(x+.76,z-1.07*s,G);
            planter(x+2.27,z,G,1.13,true);
            for(int i=0;i<3;i++){
                double h=G+2.78+i*.147,k=z-.50+i*.14;
                a(x-1.81+i*.08,h,k-.57,x+1.84-i*.08,h+.18,k+.54,
                    i==0?CINNABAR:i==1?BRASS:CELADON,Part.EAVE);
            }
            lamp(x,z,G+2.24,true);
            // Shelves finish on the shoulder side, away from the path.
            double back=z+.49*s,inside=z+.31*s;
            double u=Math.min(back,inside),v=Math.max(back,inside);
            // Tie each booth canopy to its own low tea counter. This is
            // furniture-scale joinery, clear of the market's main lane.
            for(double end:new double[]{x-1.43,x+1.43})
                a(end-.075,G+.89,u,end+.075,G+2.81,v,WALNUT,Part.EAVE);
            a(x-1.58,G+2.73,u-.03,x+1.58,G+2.85,v+.03,CELADON,Part.EAVE);
            a(x-1.51,G+1.11,Math.min(back+.058,inside),x+1.51,G+1.29,Math.max(back+.058,inside)+.01,CELADON,Part.EAVE);
            for(int j=0;j<5;j++){
                double vat=x-1.18+.54*j;
                a(vat-.17,G+1.29,z-.25,vat+.16,G+1.47+(j%2)*.12,z+.17,j%2==0?LINEN:CINNABAR,Part.FURNITURE);
            }
        }
        for(double x:new double[]{96.62,109.29,114.98,162.79,169.1}){
            for(double z:new double[]{-.21,.23})
                a(x-.69,G+.003,z-.031,x+.69,G+.013,z+.031,0xA98968,Part.MARKING);
        }
        // The solid shopheads in the lower brick lane flank, but do not
        // interrupt, the x91.6 route from the exposed stair.
        for(double z:new double[]{32.40,35.48,39.12,43.50}){
            panel(82.03,z,-4.87,2.72,3.64,CELADON,WALNUT,true);
            lamp(82.51,z,-2.29,true);
            panel(97.05,z,-4.87,2.26,3.18,0x956952,WALNUT,true);
        }
    }
}
