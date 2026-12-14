package rail380.app;

import java.util.ArrayList;
import java.util.List;
import rail380.app.LocalStation.*;
import static rail380.app.LocalStation.Part.*;

/**
 * A lake gate seen twice: the cut moon at street level and its smaller
 * bronze echo in the underground hall. The gate-top walk is part of the
 * district's real public route; the tracks themselves stay on alignment.
 */
final class WaterGate extends Craft {
    static final double G=-7, BALCONY=G+38*.4, LAST=169-38*.68;
    static final int TILE=0x235451, BRASS=0xDBAC54, GREEN=0x418078, LACQUER=0x9B3528;
    private WaterGate(LocalStation.Builder b){super(b);}
    static void build(LocalStation.Builder b){new WaterGate(b).site();}
    private Point pt(double x,double y,double z){return new Point(x,y,z);}
    private void site(){
        // Entrance terrace joins the existing descent; it does not cover its
        // stairhead, the light well or the small local planting bed.
        deck(109.96,-6,170,6,G,PEARL);
        deck(110,-28,116.15,-6,G,CLOUD);
        deck(110,6,116.15,28,G,CLOUD);
        deck(163.8,6,170,27.9,G,SAND);
        deck(163.8,-27.9,170,-6,G,SAND);
        deck(170,-27.9,188,27.9,G,SAND);
        // The lower roofs are not flush with their surrounds: the outer
        // borders come up above the glare of the glazed court.
        for(int side:new int[]{-1,1}){
            double q=side*16.20;
            mirror(116.15,q-10.18,163.8,q+10.18,G);
            deck(116.15,side*26.97-.65,163.8,side*26.97+.65,G,SLATE);
            for(double x:new double[]{113.7,121.4,129.1,146.9,154.6,162.3}){
                post(x,G,5.65*side,.35,.89,SLATE);
                light(x-.23,G+.89,5.65*side-.23,x+.23,G+1.32,5.65*side+.23,WARM);
                trim(x-.39,5.65*side-.39,x+.39,5.65*side+.39,G+1.32,.1,INK);
            }
            for(double x:new double[]{113.7,121.4,146.9,154.6}){
                double v=side*5.65;
                balcony(x+.33,v-.08,x+7.38,v+.08,G,CLOUD);
            }
            for(double x:new double[]{116.2,128.1,150.3,160.8}){
                double t=side*26.96;
                post(x,G,t,.18,.71,INK);
                lantern(x,G+.72,t,.64,WARM);
            }
            for(int i=0;i<3;i++){
                double z=side*(9.6+i*5.3);
                garden(180.8+(i==1?1.55:0),z,G,4.8+i*1.05,i==1?CORAL:JADE);
            }
            // Side lookouts each have a back, open water edge and usable seat.
            deck(127.8,side*21.4-4.9,143.15,side*21.4+4.9,G,PEARL);
            deck(128.2,side*11.2-5.2,132.04,side*11.2+5.2,G,PEARL);
            rest(130.2,G,side*23.3,3.4,WOOD);
            sideHouse(side);
        }
        // Paving strips provide a continuous lead through the moon, not a
        // row of vertical pylons interrupting the view down the axis.
        for(int sign:new int[]{-1,1}){
            double q=sign*3.36;
            solid(110,G+.003,q-.09,187,G+.019,q+.09,GOLD,MARKING);
            solid(110,G+.002,q-.28,187,G+.014,q-.12,JADE,MARKING);
        }
        cutMoon();
        bridges();
        gallery();
    }

    private void cutMoon(){
        double center=G+6.05,r=7.21,step=.34;
        // Vertical jamb sections carry the circular aperture through the
        // building, including the lower crescents. Keep a wide, flat crossing.
        for(int i=-31;i<31;i++){
            double a=step*i,z=(i+.5)*step;
            double rise=Math.sqrt(Math.max(0,r*r-z*z)),hi=center+rise,lo=center-rise;
            if(Math.abs(z)>=r){
                wall(133.32,a,142.04,a+step,G-.34,BALCONY-.27,0xD9CEAA);
            }else{
                wall(133.32,a,142.04,a+step,hi,BALCONY-.27,0xE5D4AF);
                if(lo>G+.02)wall(133.32,a,142.04,a+step,G-.34,lo,0xD9CEAA);
                for(double edge:new double[]{133.14,142.13}){
                    trim(edge-.23,a,edge+.23,a+step,hi-.11,.63,TILE);
                    trim(edge-.25,a,edge+.25,a+step,hi+.18,.13,BRASS);
                    if(lo>G+.12){
                        trim(edge-.23,a,edge+.23,a+step,lo-.48,.57,TILE);
                        trim(edge-.25,a,edge+.25,a+step,lo-.35,.13,BRASS);
                    }
                }
                if(i%4==0)light(133.24,hi-.14,a,142.1,hi+.02,a+.19,WARM);
            }
        }
        for(int side:new int[]{-1,1}){
            double z=side*9.46;
            wall(132.7,z-.86,142.75,z+.86,G-.29,BALCONY-.44,LACQUER);
            for(double y:new double[]{G+.15,G+1.34,BALCONY-2.68,BALCONY-1.14})
                trim(132.48,z-1,142.93,z+1,y,.35,BRASS);
            for(double x:new double[]{132.42,143.01})for(int k=0;k<5;k++){
                double h=G+2.03+k*1.86;
                double span=k==2?.65:.45;
                trim(x-.13,z-span,x+.13,z+span,h,1.11,k==2?BRASS:INK);
                light(x-.14,h+.12,z-.14,x+.14,h+.96,z+.14,k==2?RICE:WARM);
            }
        }
    }
    private void sideHouse(int sign){
        double z=sign*17.53;
        wall(132.81,z-6.85,143.05,z-4.33,G-.33,BALCONY,VELVET);
        wall(132.81,z+4.33,143.05,z+6.85,G-.33,BALCONY,LACQUER);
        arch(true,137.95,z,G,8.68,7.45,BALCONY,10.1,0xD1B890,BRASS);
        for(double x:new double[]{132.34,143.31}){
            for(int j=-1;j<=1;j+=2){
                double a=z+5.55*j;
                for(double y:new double[]{G+.05,G+2.05,G+8.32,G+13.24})
                    trim(x-.53,a-1.33,x+.53,a+1.33,y,.38,BRONZE);
            }
            // A dark fretwork face over each side opening.
            if(sign<0||x<140){
                wall(x-.31,z-4.22,x+.29,z+4.22,G+8.94,G+13.06,WOOD);
                for(int j=-4;j<=4;j++)post(x+(x>140?.38:-.38),G+8.61,z+j*.92,.085,4.67,BRASS);
                trim(x-.78,z-5.19,x+.78,z+5.19,G+8.16,.41,INK);
                for(double a:new double[]{z-3.63,z,z+3.63})lantern(x,G+6.79,a,.94,WARM);
            }
        }
        if(sign<0){
            deck(143.1,z-2.85,164.12,z+2.85,G,SLATE);
            for(double x:new double[]{146.5,152.3,158.1})for(int q:new int[]{-1,1}){
                double side=z+q*2.52;
                post(x,G,side,.21,1.25,SLATE);
                lantern(x,G+1.25,side,.69,WARM);
            }
        }
        hip(137.9,z,9.1,8.34,BALCONY+5.20,4.12,TILE,BRONZE);
        // Asymmetric upper belvedere above the western landing.
        if(sign<0){
            wall(134.7,z-3.84,141.4,z+3.84,BALCONY+8.82,BALCONY+12.07,LACQUER);
            for(double x:new double[]{134.59,141.49}){
                for(int i=-2;i<=2;i++)light(x-.13,BALCONY+9.44,z+i*1.34-.38,x+.10,BALCONY+11.42,z+i*1.34+.38,WARM);
            }
            hip(138.0,z,6.14,6.03,BALCONY+12.07,3.37,INK,BRASS);
            post(138.0,BALCONY+15.2,z,.225,2.63,BRASS);
        }
    }
    private void bridges(){
        deck(132.21,-24.58,143.16,24.58,BALCONY,0xAD8062);
        for(int sign:new int[]{-1,1}){
            double z=17.55*sign;
            for(double a:new double[]{z-5.38,z+5.38}){
                for(double x:new double[]{133.73,141.53}){
                    post(x,BALCONY,a,.49,5.25,LACQUER);
                    trim(x-.68,a-.68,x+.68,a+.68,BALCONY+3.95,.34,BRONZE);
                    trim(x-1.2,a-1.2,x+1.2,a+1.2,BALCONY+4.29,.57,JADE);
                }
            }
            wall(133.09,z+sign*5.67-.24,142.75,z+sign*5.67+.24,BALCONY,BALCONY+4.93,LACQUER);
            for(double x:new double[]{133.29,142.71}){
                for(int k:new int[]{-1,1}){
                    double a=z+k*3.43;
                    wall(x-.28,a-1.49,x+.28,a+1.49,BALCONY,BALCONY+4.76,WOOD);
                }
                if(x<140||sign<0){
                    balcony(x-.14,z-2.01,x+.14,z+2.01,BALCONY,TILE);
                    pane(x-.046,z-2.03,x+.046,z+2.03,BALCONY+1.04,BALCONY+4.25,0x77ACA4);
                }
            }
            rest(137.69,BALCONY,z+sign*3.76,5.16,WOOD);
            for(double x:new double[]{135.3,140.5})lantern(x,BALCONY+3.74,z,.93,WARM);
            b.clear(132.6,z-5.81,142.83,z+5.81,G-.34,BALCONY+5.48);
        }
        for(double x:new double[]{132.52,142.89}){
            balcony(x-.18,-12.20,x+.18,12.20,BALCONY,JADE);
            for(int z=-9;z<=9;z+=3){
                post(x,BALCONY,z,.27,1.31,LACQUER);
                light(x-.25,BALCONY+1.32,z-.25,x+.25,BALCONY+1.49,z+.25,WARM);
            }
        }
        // The central crown folds upward toward both stone shoulder houses.
        hip(137.68,0,8.72,13.82,BALCONY+5.52,4.67,0x315C59,0xCE964F);
        for(double x:new double[]{133.27,142.14})for(double q:new double[]{-10.5,10.5}){
            wall(x-.61,q-1.05,x+.61,q+1.05,BALCONY,BALCONY+5.6,LACQUER);
            trim(x-.94,q-1.26,x+.94,q+1.26,BALCONY+4.33,.44,BRASS);
            trim(x-1.4,q-1.63,x+1.4,q+1.63,BALCONY+4.76,.67,JADE);
        }
        for(double x:new double[]{132.7,142.7}){
            trim(x-.45,-11.2,x+.46,11.2,BALCONY+4.58,.84,INK);
            trim(x-.54,-11.22,x+.54,11.22,BALCONY+4.48,.11,BRASS);
            for(int q:new int[]{-8,-6,6,8})lantern(x,BALCONY+3.04,q,1.24,0xffaa51);
        }
        b.sign(Spot.NAME_SIGN,143.40,BALCONY+3.78,0,1,0,9.52,1.27,"");
        b.clear(132.24,-12.0,143.14,12.0,G-.36,BALCONY+5.32);
    }
    private void gallery(){
        Point plaza=pt(173.1,G,0);
        b.anchors.put(Spot.FORECOURT,plaza);
        var access=new ArrayList<Point>();access.add(plaza);access.add(pt(118.0,G,0));
        access.addAll(b.walks.get(Walk.ACCESS));b.walks.put(Walk.ACCESS,List.copyOf(access));
        var back=new ArrayList<>(b.walks.get(Walk.WEST_TO_EXIT));back.add(pt(118.0,G,0));back.add(plaza);
        b.walks.put(Walk.WEST_TO_EXIT,List.copyOf(back));
        var street=new ArrayList<Point>();street.add(plaza);street.addAll(b.walks.get(Walk.STREET_TERRACE));
        b.walks.put(Walk.STREET_TERRACE,List.copyOf(street));
        // A single, supported flight over the water, continuous both ways.
        var walk=new ArrayList<Point>();walk.add(plaza);walk.add(pt(172.3,G,17.53));walk.add(pt(169.39,G,17.53));
        double z=17.53;
        for(int i=0;i<38;i++){
            double y=G+.4*(i+1),x=169-i*.68;
            solid(x-.68,y-.69,z-2.05,x,y,z+2.05,i%2==0?SAND:PEARL,STAIR);
            b.clear(x-.7,z-2.3,x+.01,z+2.3,y-.7,y+2.35);
            for(int q:new int[]{-1,1}){
                double a=z+q*2.12;
                wall(x-.69,a-.13,x+.014,a+.13,y-.77,y+.78,TILE);
                trim(x-.7,a-.17,x+.02,a+.17,y+.78,.14,BRASS);
            }
            if(i%10==6){
                // A stone-backed stair running over the pond. A pierced
                // apron separates the slope from the open water mirror.
                wall(x-.91,z-1.75,x+.17,z+1.75,G-.47,y-.49,SLATE);
                trim(x-1.21,z-1.92,x+.49,z+1.92,G-.41,.88,JADE);
                for(int k:new int[]{-1,1}){
                    double v=z+k*2.12;
                    post(x-.33,y+.79,v,.18,.54,LACQUER);
                    lantern(x-.33,y+1.33,v,.68,WARM);
                }
            }
            if(i>0)for(int k:new int[]{-1,1}){
                double v=z+k*1.89;
                trim(x-.69,v-.19,x+.03,v+.19,y-1.19,.51,LACQUER);
                trim(x-.71,v-.22,x+.062,v+.22,y-1.28,.14,BRASS);
            }
            walk.add(pt(x-.34,y,z));
        }
        // Low lakeside studios on the far waterfront anchor the stair
        // in a larger garden. The central moon stays open to the view.
        for(int side:new int[]{-1,1}){
            double w=side*22.61;
            deck(110.32,w-4.03,124.7,w+4.03,G,PEARL);
            wall(110.5,w-3.94,111.34,w+3.94,G,G+5.7,LACQUER);
            for(int k:new int[]{-1,1}){
                double v=w+k*3.79;
                if(k==side)wall(111.19,v-.23,119.6,v+.23,G,G+5.69,VELVET);
                else {
                    wall(111.19,v-.23,111.85,v+.23,G,G+5.69,VELVET);
                    wall(115.27,v-.23,119.6,v+.23,G,G+5.69,VELVET);
                    wall(111.85,v-.23,115.27,v+.23,G+3.22,G+5.69,VELVET);
                    beam(111.68,v-.41,115.47,v+.41,G+3.15,.21,BRASS);
                }
                post(123.7,G,v,.32,5.77,WOOD);
                beam(110.67,v-.37,124.09,v+.37,G+5.29,.46,BRASS);
            }
            hip(117.2,w,8.54,5.65,G+5.69,4.11,JADE,BRASS);
            rest(115.3,G,w,3.71,WOOD);
            for(int k:new int[]{-1,1}){
                double v=w+k*2.27;
                lantern(121.11,G+4.06,v,1.04,WARM);
            }
            b.clear(110.5,w-4.02,124.71,w+4.02,G-.39,G+5.71);
        }
        walk.add(pt(137.63,BALCONY,z));walk.add(pt(137.63,BALCONY,0));
        walk.add(pt(137.63,BALCONY,-17.53));
        b.anchors.put(Spot.GALLERY,walk.getLast());
        b.walks.put(Walk.PUBLIC_GALLERY,List.copyOf(walk));
    }
}
