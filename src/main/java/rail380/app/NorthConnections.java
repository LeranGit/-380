package rail380.app;

import static rail380.app.LocalStation.*;

/** Bearing connections identified by the solid-box contact audit. Braces
 * stay above circulation, inside established wall lines or on roof corners. */
final class NorthConnections {
    private static final int BEAM=0x62443A, TILE=0x343B47, JADE=0x537671, STONE=0x8A7767;
    private final Builder b;
    private NorthConnections(Builder b){this.b=b;}
    static void finish(Builder b){
        if(!b.spatial||SixHouses.has(b.index))return;
        var n=new NorthConnections(b);
        switch(b.index+1){
            case 2 -> n.house(31.21,40.39,6.82,10.7,17.05);
            case 3 -> {
                n.house(33.18,36.89,-15.61,10.71,16.29);
                n.house(33.18,36.89,15.27,10.71,16.42);
                n.house(33.18,36.89,-5.62,10.71,14.0);
                n.beam(33.09,13.18,-5.73,33.35,13.46,-4.42,BEAM);
                n.beam(52.02,6.73,-19.35,58.23,7.42,-19.02,BEAM);
                n.beam(52.02,7.31,-19.35,52.33,10.11,-19.02,BEAM);
            }
            case 4 -> n.gate();
            case 7 -> n.dragon();
            case 8 -> {
                n.house(33.22,37.28,14.18,10.69,15.0);
                n.house(33.22,37.28,-5.63,10.69,13.13);
                n.beam(31.3,12.85,-5.65,33.41,13.17,.08,BEAM);
                n.beam(32.93,13.08,-.80,33.33,15.95,-.43,JADE);
                n.beam(65.66,6.69,-4.01,66.02,8.32,-2.76,BEAM);
                n.beam(65.66,6.41,-8.15,66.03,6.78,-3.62,BEAM);
                n.beam(64.55,6.42,-8.15,66.03,6.78,-7.77,BEAM);
                for(double z:new double[]{-66.4,66.4})
                    n.beam(8.71,1.11,z-.24,9.03,6.16,z+.24,JADE);
            }
            case 9 -> n.octagon();
            case 10 -> {
                n.beam(77.96,6.81,-1.13,78.32,10.17,.22,BEAM);
                n.beam(77.92,6.69,-8.14,78.42,7.10,1.35,BEAM);
                n.beam(77.99,6.62,-8.21,82.34,6.99,-7.84,BEAM);
            }
            case 16 -> n.lotus();
            case 19 -> n.shops();
            default -> {}
        }
    }
    private void beam(double x,double y,double z,double X,double Y,double Z,int c){
        b.box(x,y,z,X,Y,Z,c,true,Part.EAVE);
    }
    private void house(double x,double X,double z,double bot,double top){
        beam(x,bot,z-.24,X,bot+.37,z+.24,BEAM);
        beam(x,bot+.26,z-.18,x+.31,top,z+.18,JADE);
        beam(x+.12,top-.26,z-.31,x+1.19,top+.014,z+.31,BEAM);
        if(b.index==1){
            beam(35.37,10.70,-15.41,40.53,11.12,-14.98,BEAM);
            beam(35.40,10.89,-15.39,35.83,13.86,-15.02,JADE);
        }
    }
    private void gate(){
        for(double z:new double[]{-25.13,23.90}){
            b.box(86.53,-4.70,z-2.02,90.74,1.12,z+2.03,STONE,true,Part.WALL);
            b.clear(86.5,z-2.06,90.81,z+2.07,-4.75,1.48);
        }
        for(double z:new double[]{-8.42,8.42}){
            beam(76.11,16.44,z-.21,78.39,16.86,z+.23,BEAM);
            beam(78.01,16.69,z-.22,78.35,19.54,z+.21,JADE);
        }
    }
    private void octagon(){
        beam(55.44,11.89,-18.31,66.28,12.20,-17.93,BEAM);
        beam(65.84,12.13,-18.31,66.27,16.12,-17.95,JADE);
        beam(65.83,16.62,2.58,76.96,16.92,2.97,BEAM);
        beam(65.86,16.78,2.59,66.25,23.28,2.97,JADE);
    }
    private void dragon(){
        // West wings have their own foundations. Their canopy steps share
        // a rear spine; the old tower crown has actual ties in both ends.
        for(double[] v:new double[][]{{-20.6,21.54,22.79},{42.55,34.34,35.23},{-38.2,14.03,15.48}}){
            beam(-29.60,v[1],v[0]-.33,-25.11,v[2],v[0]+.34,TILE);
        }
        for(double z:new double[]{15.52,39.83}){
            beam(80.20,58.11,z-.29,80.61,59.86,z+.29,JADE);
            beam(80.21,59.28,Math.min(z-2.20,z+.02),80.58,59.72,z+2.12,BEAM);
        }
        beam(97.61,64.76,25.22,102.43,66.1,25.61,TILE);
        beam(91.16,58.89,25.22,91.53,65.34,25.61,JADE);
        beam(91.23,64.92,25.23,98.31,65.37,25.60,TILE);
        beam(108.77,54.61,9.08,109.37,56.50,11.04,JADE);
        beam(-25.87,13.29,4.4,-24.44,13.55,9.02,BEAM);
    }
    private void lotus(){
        beam(124.18,-3.66,48.02,125.67,3.00,48.74,STONE);
        for(double z:new double[]{48.07,59.45}){
            beam(120.42,8.03,z-.46,120.89,9.42,z+.48,JADE);
            beam(154.20,8.04,z-.45,154.65,9.39,z+.43,JADE);
        }
    }
    private void shops(){
        for(double x:new double[]{78.4,106.5,134.0,159.1,175.2}){
            beam(x-.23,4.23,-11.96,x+.22,4.64,-9.67,BEAM);
            beam(x-.21,4.51,-10.36,x+.21,6.00,-9.98,JADE);
        }
        beam(102.1,3.89,28.81,102.55,4.36,29.1,BEAM);
    }
}
