package rail380.app;

import rail380.app.LocalStation.*;
import static rail380.app.LocalStation.Part.*;

/** Site-specific fittings. All relief work occupies actual cubes: a
 * passenger can walk around it and sees it under the changing station light. */
final class SouthRelief extends Craft {
    private static final double G=1.11;
    private static final int[] SIDES={-1,1};
    private SouthRelief(Builder b){super(b);}
    static void finish(Builder b){
        SouthRelief r=new SouthRelief(b);
        switch(b.index+1){
            case 13->r.junk();case 14->r.pool();case 15->r.scroll();
            case 17->r.summit();case 18->r.laneway();case 20->r.festival();
            case 21->r.board();case 22->r.theatre();default->throw new IllegalArgumentException();
        }
    }
    private void junk(){
        // A mast, battened pennant and the timber hull of a low moored
        // houseboat on the open water. Its prow and stern sweep upward.
        final double c=94.5,z=-.75;
        for(int i=0;i<23;i++){
            double t=(i-11)/11.,x=c+t*9.62,h=.43+Math.pow(Math.abs(t),5)*2.72;
            double r=2.08-1.26*t*t;
            wall(x-.44,z-r,x+.44,z+r,G-.36,G+h,0x6F3930);
            trim(x-.44,z-r-.08,x+.44,z+r+.08,G+h-.04,.16,GOLD);
            if(i>3&&i<19)for(int d:SIDES){
                double q=z+r*d;
                wall(x-.44,q-.11,x+.44,q+.11,G+h+.09,G+h+.39,WOOD);
            }
        }
        for(double x:new double[]{90.12,96.63})for(int d:SIDES)
            post(x,G+.48,z+d*1.64,.17,2.52,CINNABAR);
        hip(93.41,z,4.68,2.58,G+3.02,1.89,JADE,BRONZE);
        for(int d:SIDES){
            double q=z+d*1.64;
            for(int j=0;j<4;j++)lantern(91.23+1.47*j,G+2.03,q,.68,WARM);
        }
        post(99.84,G+.52,z,.13,8.16,WOOD);
        for(int i=0;i<13;i++){
            double w=i*.42+.37;
            trim(99.71-w,z-.07,99.79,z+.07,G+7.91-i*.44,.45,i%4==3?BRONZE:PEARL);
        }
        // Two dovetailed harbour cranes supporting the last transverse
        // beams. Their feet stay in the perimeter, away from circulation.
        for(double x:new double[]{63.2,115.81}){
            for(int k=0;k<11;k++){
                double y=G+1.18*k;
                double s=-19.82+.33*k;
                trim(x-.49,s-.55,x+.49,s+.55,y,1.24,WOOD);
                if(k%3==0)trim(x-.64,s-.72,x+.64,s+.72,y+.04,.22,GOLD);
            }
            trim(x-.31,-17.55,x+.31,-10.88,14.03,.62,WOOD);
            post(x,7.56,-11.18,.084,6.68,BRONZE);
            lantern(x,6.15,-11.18,1.25,0xFAC677);
        }
    }
    private void lotus(double x,double z,double y,double scale){
        double r=scale*.8;
        solid(x-r,y-.48,z-r,x+r,y-.04,z+r,0x3B756B,LANDSCAPE);
        for(int k=0;k<8;k++){
            double t=k*Math.PI/4,u=x+Math.cos(t)*.51*scale,v=z+Math.sin(t)*.51*scale;
            solid(u-.32*scale,y-.05,v-.32*scale,u+.32*scale,y+.22*scale,v+.32*scale,
                (k&1)==0?CORAL:0xF2BA9B,LANDSCAPE);
            u+=Math.cos(t)*.16*scale;v+=Math.sin(t)*.16*scale;
            solid(u-.16*scale,y+.22*scale,v-.16*scale,u+.16*scale,y+.46*scale,v+.16*scale,RICE,LANDSCAPE);
        }
        light(x-.33*scale,y,z-.33*scale,x+.33*scale,y+.55*scale,z+.33*scale,WARM);
    }
    private void pool(){
        for(double[] p:new double[][]{{72.3,7.4,1.67},{75.6,9.5,.84},{87.46,6.03,1.34},{89.3,-3.52,1.78},{77.51,-8.73,1.23},{83.95,-10.25,.77}})
            lotus(p[0],p[1],G-.13,p[2]);
        // Thin green-gold flutes alternate with the pale coved veil.
        for(int i=1;i<20;i++){
            double t=i*Math.PI/20;
            double x=80+24.46*Math.cos(t),z=24.46*Math.sin(t),h=6.67+15.1*Math.pow(Math.sin(t),2);
            if(i<2||i>18)continue;
            trim(x-.21,z-.21,x+.21,z+.21,G+.09,h-G-.31,JADE);
            light(x-.25,h-1.47,z-.25,x+.25,h-.71,z+.25,WARM);
            if(i%3==0){
                double u=80+23.28*Math.cos(t),v=23.28*Math.sin(t);
                wall(u-.59,v-.58,u+.59,v+.58,G-.38,G+1.11,SLATE);
                lantern(u,G+1.2,v,.73,WARM);
            }
        }
    }
    private void scroll(){
        // A double vertical leaf at the corner between forehall and study.
        // The red seal is an original, rectilinear reading of the character 书.
        double x=80.39;
        wall(x-.44,-4.67,x,3.21,G+.11,15.34,VELVET);
        trim(x,-4.33,x+.09,2.87,G+.43,12.81,0xD8BF92);
        for(double y:new double[]{G+.33,14.29}){
            trim(x-.11,-4.76,x+.39,3.31,y,.46,GOLD);
            trim(x-.05,-5.14,x+.32,3.67,y+.09,.25,WOOD);
        }
        for(double[] z:new double[][]{{-3.14,10.82,1.83,11.47},{-3.37,8.07,2.06,8.76},
                {-2.25,8.53,-1.55,10.85},{-3.38,5.42,-2.69,8.59},{-2.75,5.38,-1.41,5.98},
                {-.09,4.68,.69,12.63},{-1.92,12.08,-1.19,12.81}}){
            trim(x+.09,z[0],x+.195,z[2],z[1],z[3]-z[1],0x382F2C);
        }
        trim(x+.19,1.34,x+.24,2.27,3.09,.96,CINNABAR);
        // The white cabinet end is crossed by the woodgrain edge of the
        // book, facing the first turn. A lit shelf can be reached from either side.
        for(int i=0;i<4;i++){
            double cx=88+8.41*i;
            trim(cx,-5.82,cx+.19,-5.17,G+.23,7.11,WOOD);
            trim(cx-.45,-5.92,cx+.61,-4.92,7.76,.39,GOLD);
            lantern(cx+.09,6.25,-4.93,1.21,WARM);
        }
        for(double u:new double[]{67.73,75.57,83.1,90.75,98.44}){
            trim(u-.065,-16.14,u+.065,-15.71,G+.07,12.58,WOOD);
            light(u-.085,G+1.27,-15.69,u+.085,11.32,-15.61,0xFED1A2);
        }
    }
    private void summit(){
        // The sun is a relief of a landscape in a frame, with a second
        // layer of mountains in front of it. Viewed from the raised traverse.
        for(int i=-16;i<=16;i++){
            double x=85.2+i*.427,v=i/16.,e=7.13*Math.sqrt(1-v*v);
            if(i==-16||i==16)e=.46;
            double hi=10.24+e,lo=10.24-e;
            trim(x-.214,13.025,x+.214,13.37,hi-.15,.37,BRONZE);
            double base=Math.max(lo-.16,G-.11),peak=Math.min(hi-.11,9.11+2.65*Math.sin(v*5.6)+1.08*Math.cos(v*11.3));
            if(peak>base)trim(x-.214,12.89,x+.214,13.28,base,peak-base,0x537A70);
            double close=Math.min(hi-.18,7.17+1.12*Math.cos(v*7.41)+1.52*Math.sin(v*4.21));
            if(close>base)trim(x-.214,12.75,x+.214,12.93,base,close-base,JADE);
            if(Math.abs(i)<11){
                double y=13.57+.84*Math.sin(i*.23);
                trim(x-.214,12.97,x+.214,13.18,y,.23,WARM);
            }
        }
        // Seven ridges follow the promontory. Each has a hollow light line
        // visible at eye level, a high toe at the saddle and lower tips.
        for(int j=0;j<5;j++){
            double x=62.5+j*11.33,factor=1-Math.pow((x-85.4)/30,2),level=10.74+7.03*factor;
            double r=5.83,peak=3.13+factor*3.17,cz=3.32-1.41*Math.sin(j*1.57);
            hip(x,cz,r,12.15,level-.44,peak,j==2?0x255E5D:0x457667,0xBD9854);
            for(int d:SIDES){
                double u=x+4.09*d;
                beam(u-.38,cz-10.19,u+.38,cz+10.19,level-2.43,2.62,0x496E5A);
                light(u-.16,level-2.52,cz-10.31,u+.16,level-2.41,cz+10.32,WARM);
            }
            if(j%2==1)continue;
            double y=level+peak-.88;
            wall(x-2.91,cz-3.67,x+2.91,cz+3.67,y-1.31,y+3.38,WOOD);
            for(int d:SIDES)for(int k=-1;k<=1;k++){
                double q=cz+d*3.71,u=x+1.65*k;
                trim(u-.62,q-.071,u+.62,q+.071,y+.39,2.31,0xB1BA9A);
                light(u-.05,y+.45,q-.084,u+.05,y+2.71,q+.084,WARM);
            }
            hip(x,cz,4.49,5.52,y+3.37,3.23,JADE,BRONZE);
        }
    }
    private void laneway(){
        // Carved vault: staggered lantern niches alternate with timber fans.
        for(double x:new double[]{93.81,98.78,104.26}){
            for(int d:SIDES){
                double z=14.26+d*5.93;
                wall(x-1.3,z-.23,x+1.3,z+.23,5.46,9.48,0x913727);
                trim(x-1.44,z-.32,x+1.44,z+.32,5.38,.34,BRONZE);
                trim(x-1.44,z-.32,x+1.44,z+.32,9.13,.37,BRONZE);
                for(int k=-2;k<=2;k++){
                    double u=x+.45*k,a=6.14+.39*Math.abs(k),t=8.61-.24*Math.abs(k);
                    light(u-.138,a,z-.32,u+.138,t,z+.32,WARM);
                }
                for(int k=0;k<5;k++){
                    double u=z-.44*k*d;
                    trim(x-.21,u-.24,x+.21,u+.24,9.32+k*.45,1.49,0x956137);
                }
            }
        }
        // A quiet red-and-gold pavilion on a visible ledge.
        for(int i=0;i<3;i++){
            double x=129.45,z=17.29,y=20.76+i*4.11,r=5.61-i*.79;
            wall(x-r,z-r,x+r,z+r,y,y+4.35,VELVET);
            for(int d:SIDES){
                double a=x+d*r;
                for(int j=-2;j<=2;j++){
                    double v=z+j*1.46;
                    trim(a-.04,v-.46,a+.09,v+.46,y+.56,2.49,0xECA85D);
                    light(a-.13,y+.67,v-.07,a+.14,y+3.01,v+.07,WARM);
                }
            }
            hip(x,z,r+1.78,r+1.82,y+4.26,i==2?5.97:3.11,INK,GOLD);
        }
    }
    private void festival(){
        // Broken reflections and lilies beside, not in, the turns of the bridge.
        for(double[] p:new double[][]{{78.4,-15.73,1.11},{81.7,-11.37,.79},{93.22,-20.43,1.49},
                {104.85,-18.22,1.26},{92.63,-5.77,.73},{84.23,1.27,1.33}})lotus(p[0],p[1],G-.19,p[2]);
        for(double x:new double[]{69.34,72.81,84.92,87.53,96.38,99.69}){
            double z=x<74?-22:-12;
            if(x>74&&x<88)continue;
            lantern(x,5.02,z,.56,0xFC7F4E);
        }
        // The proscenium of the shore stage is a pierced, layered screen.
        for(int j=-2;j<=2;j++){
            double x=84.07+j*2.71;
            trim(x-1.19,-29.35,x+1.19,-28.89,1.14,3.72,0x955043);
            trim(x-1,-28.89,x+1,-28.77,1.39,3.16,0xF3CF93);
            for(int d:SIDES){
                double a=x+d*.72;
                trim(a-.082,-28.79,a+.082,-28.61,1.41,3.11,0x883527);
            }
            lantern(x,4.58,-28.61,.83,WARM);
        }
    }
    private void board(){
        // Playable lane and oversize board face into the open scholar's court.
        // Alternating stone patterns are modelled, not a screenshot.
        double x=111,z=-28.52,y=2.21;
        wall(x-5.48,z-.44,x+5.48,z+.06,G-.04,13.72,WOOD);
        trim(x-5.23,z+.04,x+5.23,z+.23,y-.49,10.57,BRONZE);
        trim(x-4.92,z+.22,x+4.92,z+.26,y-.21,10.03,0xEFC77E);
        for(int k=0;k<9;k++){
            double t=(k-4)*1.11;
            trim(x+t-.029,z+.25,x+t+.029,z+.32,y+.34,8.94,INK);
            trim(x-4.48,z+.25,x+4.48,z+.32,y+.38+k*1.11,.064,INK);
        }
        String[] stones={"...o.....","..ox.x...","..oxoo.x.","...xoxx..",".o.oxox..","..xoox...","...xoox..","..x.x.o..",".....x..."};
        for(int a=0;a<9;a++)for(int j=0;j<9;j++){
            char piece=stones[a].charAt(j);if(piece=='.')continue;
            double u=x+(j-4)*1.11,v=y+.4+(8-a)*1.11;
            for(int part=-2;part<=2;part++){
                double r=.456*Math.sqrt(1-Math.pow(part/2.51,2));
                trim(u-r,z+.32,u+r,z+.49,v+part*.18-.09,.18,piece=='o'?RICE:INK);
            }
        }
        beam(x-6.43,z-.83,x+6.43,z+.97,13.47,.64,INK);
        light(x-4.97,12.92,z+.45,x+4.97,13.13,z+.61,WARM);
        // Seats by a small analysis table face the great board.
        kettleLow(x-2.92,-21.14);
        kettleLow(x+2.92,-21.14);
        for(int d:SIDES){
            double k=x+d*5.51;
            wall(k-.38,z-.67,k+.38,z+.83,G,13.51,0x643732);
            for(int j=0;j<5;j++){
                double v=z+.67+j*.99;
                double h=12.41+j*.63;
                trim(k-.86,v-1.09,k+.86,v+.81,h,.94,j%2==0?WOOD:JADE);
            }
            lantern(k,12.61,z+4.26,1.98,0xFFAD4B);
            wall(k-.14,z-.51,k+.14,z+4.57,14.61,15.19,WOOD);
        }
        hip(x,z,7.51,2.68,14.06,3.53,0x233B48,BRONZE);
    }
    private void kettleLow(double x,double z){
        wall(x-.77,z-.7,x+.77,z+.7,G,G+.77,BRONZE);
        trim(x-.84,z-.78,x+.84,z+.78,G+.77,.11,SAND);
        for(int d:SIDES)rest(x+d*1.27,G,z,.76,WOOD);
    }
    private void theatre(){
        // A front-of-house lamp frieze draws an arc over the street.
        // Each cable is tied into the two staggered towers at its ends.
        for(int k=0;k<7;k++){
            double x=147.07+5.4*k;
            double h=10.1+2.14*Math.cos(k*.73);
            trim(x-.11,-11.42,x+.11,10.48,h,.17,WOOD);
            for(double z:new double[]{-11.39,10.41})post(x,Math.min(h,8.12),z,.085,Math.abs(h-8.12)+.12,WOOD);
            for(int f=-3;f<=3;f++){
                double z=f*2.45,y=h-1.07-1.27*Math.cos(f*.49);
                post(x,y,z,.052,h-y,WOOD);
                lantern(x,y-.83,z,.74,f%2==0?0xF87838:WARM);
            }
        }
        // A continuous lit lintel behind the accessible balconies.
        trim(145.26,10.28,183.78,10.68,7.94,.47,0xAD663B);
        trim(145.26,-11.68,183.7,-11.32,8.49,.31,WOOD);
    }
}
