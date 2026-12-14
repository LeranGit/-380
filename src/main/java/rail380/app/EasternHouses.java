package rail380.app;

import java.util.ArrayList;
import java.util.List;
import rail380.app.LocalStation.*;
import static rail380.app.LocalStation.Part.*;

/** Places around the six concourses. Built at the measured door and stair
 * locations. No off-site display model, facade texture, or teleporter. */
final class EasternHouses extends Craft {
    static final double G=1.11;
    static final int PLUM=0x88371E, ROSE=0xEB968F, PETAL=0xFFCCB4, GREEN=0x375D4C, COBALT=0x185265, SUN=0xFFD987;
    EasternHouses(Builder b){super(b);}
    static void finish(Builder b){
        if(!b.spatial)return;
        var h=new EasternHouses(b);
        switch(b.index+1){
            case 2->h.astronomer();
            case 3->h.redEarth();
            case 5->h.waterTown();
            case 8->h.orchid();
            case 10->h.operaHouse();
            case 11->h.granary();
        }
    }
    private Point p(double x,double y,double z){return new Point(x,y,z);}
    private ArrayList<Point> gallery(){return new ArrayList<>(b.walks.get(Walk.PUBLIC_GALLERY));}
    private void finish(List<Point> r){b.walks.put(Walk.PUBLIC_GALLERY,List.copyOf(r));}

    private void astronomer(){
        // Not a sphere sitting over a hall: one pitched band follows the
        // roof, the other two bear on the real rock shelves beside it.
        double x=61.69,z=30.95,y=15.43;
        for(int j=0;j<3;j++){
            double angle=j*Math.PI/3+.31,slope=j==2?.11:1.19-.08*j;
            double r=13.42-j*.61;
            for(int i=0;i<96;i++){
                double t=i*Math.PI/48;
                double a=x+r*(Math.cos(t)*Math.cos(angle)-Math.sin(t)*Math.sin(angle)*Math.cos(slope));
                double q=z+r*(Math.cos(t)*Math.sin(angle)+Math.sin(t)*Math.cos(angle)*Math.cos(slope));
                double v=y+r*Math.sin(t)*Math.sin(slope);
                if(v<12.77)continue;
                double d=i%12==0?.82:.48;
                trim(a-d,q-d,a+d,q+d,v-d,d*2,j==0?GOLD:j==1?COBALT:BRONZE);
                if(i%12==0)light(a-.57,v+d-.1,q-.57,a+.57,v+d+1.02,q+.57,SUN);
            }
        }
        // Stepped semicircular plinth and fluted compass rim.
        for(int i=0;i<28;i++){
            double u=i*Math.PI/27,dx=Math.cos(u),dz=Math.sin(u);
            double a=x+10.14*dx,q=z+9.43*dz;
            wall(a-1.07,q-1,a+1.07,q+1,-6.87,7.06,0x2D4652);
            trim(a-1.36,q-1.29,a+1.36,q+1.29,6.73,.71,JADE);
            wall(a-.83,q-.87,a+.83,q+.87,7.05,13.34,i%2==0?0x437170:0x294C57);
            light(a-.21,8.13,q-1.08,a+.21,12.37,q+1.08,0x85C39F);
            trim(a-1.47,q-1.3,a+1.47,q+1.3,12.66,.48,BRONZE);
            if(i%3==0)trim(a-.38,q-.38,a+.38,q+.38,13.1,1.87,BRONZE);
        }
        // Clipped edge of the old dome joins the external polished band.
        for(int i=0;i<48;i++){
            double t=i*Math.PI/24,a=x+10.1*Math.cos(t),q=z+10.1*Math.sin(t);
            trim(a-1.03,q-1.03,a+1.03,q+1.03,12.91,.74,INK);
            if(i%4==0){
                trim(a-.89,q-.89,a+.89,q+.89,13.64,1.51,0xBD8D48);
                trim(a-1.96,q-1.96,a+1.96,q+1.96,14.86,.51,0xB59458);
            }
        }
        // A blue-and-gold ceiling at the stairhead, carrying star paths.
        for(int i=0;i<7;i++){
            double v=25.61+i*1.42;
            trim(52.73,v-.61,70.85,v+.61,12.87,.19,NIGHT);
            for(int k=0;k<7;k++){
                double u=53.56+2.55*k+.28*Math.sin(i+.37*k),q=v+.47*Math.cos(11*k+4*i),r=(i+k)%4==1?.23:.11;
                light(u-r,12.68,q-r,u+r,12.88,q+r,SUN);
            }
        }
        // Paired low rock towers beside the main entry become graduated
        // bronze sundials. One has the longer pointer.
        for(int i=0;i<2;i++){
            double a=53.6+15.63*i,q=-20.66;
            wall(a-5.04,q-4.75,a+5.04,q+5.41,-5.64,6.22,0x596C63);
            for(int j=0;j<11;j++){
                double r=6.48-j*.295,h=6.07+j*.49;
                trim(a-r,q-r*.8,a+r,q+r*.8,h,.53,j%4==0?GOLD:JADE);
                trim(a-r*.75,q-r,a+r*.75,q+r,h,.53,j%4==0?GOLD:JADE);
            }
            for(int k=0;k<10+i*4;k++){
                double s=a-k*.24;
                trim(s-.49,q-.33,s+.49,q+.33,11.34+k*.57,.61,k==9?BRONZE:0xC89F54);
            }
            for(int k=0;k<12;k++){
                double u=a+2.98*Math.cos(k*Math.PI/6),v=q+2.98*Math.sin(k*Math.PI/6);
                light(u-.24,11.39,v-.24,u+.24,12.03,v+.24,WARM);
            }
        }
        for(int i=0;i<8;i++){
            double v=54.7+i*2.22;
            trim(v-1.12,-12.69,v+1.12,-12.47,G+.27,3.82,WOOD);
            for(int k=0;k<6;k++){
                double u=v-.95+k*.32,h=1.65+.43*Math.sin(k*7+i*2.21);
                trim(u-.135,-12.51,u+.135,-12.21,G+.58,h,k%3==0?SAND:k%3==1?MOSS:PLUM);
                trim(u-.14,-12.21,u+.14,-12.17,G+.78,.21,BRONZE);
            }
        }
    }

    private void redEarth(){
        double x=55.3,y=9.11;
        // A lifted, sheltered crescent. The cut at the back of the circle
        // lets visitors see into the peach canopy from the upper story.
        for(int i=-7;i<=24;i++){
            double t=i*Math.PI/24,u=(i+1.)*Math.PI/24;
            double sx=x+14.86*Math.cos(t),sX=x+14.86*Math.cos(u);
            double sz=16.02*Math.sin(t),sZ=16.02*Math.sin(u);
            double a=Math.min(sx,sX),A=Math.max(sx,sX),q=Math.min(sz,sZ),Q=Math.max(sz,sZ);
            deck(a-2.55,q-2.77,A+2.55,Q+2.77,y,0xBD7151);
            for(int j=0;j<5;j++){
                double d=.32*j;
                trim(a-3.31+d,q-3.39+d,A+3.31-d,Q+3.39-d,y+5.43+j*.34,.37,
                    j==0?0x973B26:j==4?BRONZE:0x352F37);
            }
            double mid=(t+u)/2,d=Math.cos(mid),e=Math.sin(mid);
            double outerX=x+17.47*d,outerZ=18.83*e;
            if(Math.abs(i-11)>1){
                double hx=Math.abs(1.16*e)+.35,hz=Math.abs(1.31*d)+.35;
                wall(outerX-hx,outerZ-hz,outerX+hx,outerZ+hz,y-.51,y+5.61,0x8B3829);
                double v=outerX-.21*d,w=outerZ-.21*e;
                trim(v-hx,w-hz,v+hx,w+hz,y+1.11,3.16,0xDA9066);
                light(v-hx+Math.abs(.32*e)-.16*d,y+1.53,w-hz+Math.abs(.32*d)-.14*e,
                      v+hx-Math.abs(.32*e)-.16*d,y+3.76,w+hz-Math.abs(.32*d)-.14*e,0xFFB877);
                trim(v-.13,w-.13,v+.13,w+.13,y+.83,3.41,PLUM);
            }
            double hx=x+12.14*d,hz=13.7*e;
            double halfX=.19+.99*Math.abs(e),halfZ=.19+1.14*Math.abs(d);
            balcony(hx-halfX,hz-halfZ,hx+halfX,hz+halfZ,y,PLUM);
            if(i%2==0){
                post(hx,y+.02,hz,.225,5.57,PLUM);
                trim(hx-.42,hz-.42,hx+.42,hz+.42,y+4.94,.56,GOLD);
                lantern(hx-.51*d,y+3.7,hz-.55*e,1.36,0xFF8549);
            }
            // Strong inner ties to the original perimeter ring.
            double a0=x+16.4*d,z0=18.56*e;
            trim(a0-1.1,z0-1.1,a0+1.1,z0+1.1,8.38,.63,PLUM);
        }
        var r=gallery();
        r.add(p(60.87,G,22.027));
        double z=22.41;
        for(int i=0;i<20;i++){
            double q=z+.68*i,h=G+.4*(i+1);
            deck(59.26,q,62.64,q+.6818,h,0xB87650);
            trim(59.26,q,62.64,q+.683,h-.51,.16,PLUM);
            for(double a:new double[]{59.18,62.72})
                trim(a-.11,q,a+.11,q+.68,h-.39,1.32,WOOD);
            r.add(p(60.87,h,q+.34));
        }
        deck(53.43,35.99,62.69,40.27,y,WOOD);
        deck(53.43,18.22,57.21,36.06,y,WOOD);
        for(double a:new double[]{53.45,57.19})balcony(a-.11,22.22,a+.11,35.96,y,PLUM);
        balcony(53.45,40.09,62.68,40.29,y,PLUM);
        wall(53.35,39.38,54.41,40.24,-6.92,y,0x93523E);
        wall(61.49,39.38,62.59,40.24,-6.92,y,0x93523E);
        for(int j=0;j<4;j++){
            double q=23.54+4.53*j;
            wall(53.85,q-.94,56.72,q+.92,-6.91,9.02,0xBC7658);
            for(double a:new double[]{53.39,57.22}){
                post(a,y,q,.22,4.07,WOOD);
                lantern(a+(a<55?1:-1)*.35,y+2.22,q,1.29,0xFF945B);
            }
        }
        hip(55.24,29.38,3.47,9.26,13.08,3.66,0x422F33,GOLD);
        r.add(p(60.87,y,37.65));r.add(p(55.3,y,37.65));r.add(p(55.3,y,16.01));
        for(int i=11;i>=1;i--){
            double u=i*Math.PI/24;
            r.add(p(x+14.86*Math.cos(u),y,16.02*Math.sin(u)));
        }
        finish(r);
        // Orchard visible both from the two doorways and from above.
        for(int i=0;i<3;i++){
            double a=new double[]{52.0,61.7,55.9}[i],z0=new double[]{-2.35,-3.43,4.42}[i];
            double h=5.1+1.15*i;
            wall(a-.31,z0-.34,a+.31,z0+.34,G,G+h,0x593029);
            for(int j=0;j<8;j++){
                double t=j*Math.PI/4+i*.53;
                for(int k=0;k<7;k++){
                    double v=a+Math.cos(t)*k*.57,w=z0+Math.sin(t)*k*.57;
                    double u=G+h-1.67+.48*k+.72*Math.sin(t*1.73),radius=.32+.47*(k>3?1:0);
                    if(k==0)u-=.18;
                    trim(v-radius,w-radius,v+radius,w+radius,u,.69,k>3?((k+j)%2==0?PETAL:ROSE):0x603626);
                    if(k==5){
                        trim(v-1.22,w-1.29,v+1.22,w+1.29,u+.19,.86,j%3==0?0xF17684:PETAL);
                        trim(v-.59,w-.63,v+.59,w+.63,u+1.02,.63,0xFBC9B6);
                    }
                }
            }
        }
    }

    private void waterTown(){
        // Clouds in the plaster gables align with the high-water mark,
        // not with a second copy of the same street.
        for(int side:new int[]{-1,1}){
            double q=side>0?15.09:-21.22,Q=side>0?21.65:-16.11;
            for(int i=0;i<4;i++){
                double x=41.59+5.77*i,h=6.62+i*.67;
                double a=x+2.54,w=(q+Q)*.5;
                for(int k=0;k<5;k++){
                    double z=w+(k-2)*1.17,u=h+3.19-Math.abs(k-2)*.81;
                    wall(x-.69,z-.68,x+.17,z+.68,h-.83,u+.76,0xF2E7CB);
                    trim(x-.93,z-.77,x+.38,z+.77,u+.64,.41,0x212D32);
                }
                double z=side<0?q:Q;
                for(int j=-2;j<=2;j++){
                    double p=a+j*1.02,v=z+side*.27;
                    trim(p-.5,v-.23,p+.5,v+.23,3.71,h-3.84,0x654235);
                    pane(p-.38,v-.29,p+.38,v+.29,4.12,h-.67,0x518286);
                    light(p-.29,4.32,v-.32,p+.29,h-.92,v+.32,0xFFA74C);
                    for(int k=0;k<=2;k++)
                        trim(p-.45,v-.36,p+.45,v+.36,4.11+(h-4.9)*k/2,.092,PLUM);
                }
                trim(x-.52,z-.79,x+5.78,z+.79,3.56,.35,0x754636);
                for(double p:new double[]{x+.27,x+4.89}){
                    post(p,2.39,z+side*.64,.065,1.31,WOOD);
                    lantern(p,1.04,z+side*.64,1.14,0xFF8854);
                }
            }
        }
        // A clustered vertical water clock and bell marks a navigation
        // light above the dark gables; no unsupported finials.
        double x=44.35,z=-22.28;
        wall(x-3.18,z-2.82,x+3.18,z+2.82,-3.71,10.29,0xE4D4B2);
        for(int i=0;i<3;i++){
            double r=4.46-i*.86,y=9.31+5.26*i;
            trim(x-r,z-r,x+r,z+r,y,.57,0x674237);
            double w=r*.6;
            wall(x-w,z-w,x+w,z+w,y+.47,y+5.42,0x6E4733);
            for(int k=-2;k<=2;k++){
                double a=x+.38*w*k,q=z+.38*w*k;
                for(int t:new int[]{-1,1}){
                    light(a-w*.147,y+.94,z+t*w-.08,a+w*.147,y+3.31,z+t*w+.08,WARM);
                    light(x+t*w-.08,y+.94,q-w*.147,x+t*w+.08,y+3.31,q+w*.147,WARM);
                }
            }
            hip(x,z,r+1.2,r+1.07,y+3.51,2.08,INK,BRONZE);
        }
        post(x,25.24,z,.19,2.46,BRONZE);
        trim(x-.42,z-.42,x+.42,z+.42,27.53,.87,GOLD);
        // A covered walk branches on the far towpath; its 6.4 m opening
        // looks up the genuine lower cut instead of ending inside a wall.
        deck(39.31,22.74,63.92,25.17,-3.52,0x9A7052);
        for(double p:new double[]{40.52,48.29}){
            wall(p-.45,21.21,p+.48,22.36,-3.75,3.58,0x755349);
            wall(p-.45,25.63,p+.48,26.91,-3.75,3.58,0x755349);
            arch(true,p,24.03,-3.75,4.25,4.53,3.71,.68,0xE8D2AD,0x885340);
            trim(p-.57,20.75,p+.57,27.08,2.41,.36,WOOD);
        }
        hip(44.42,24.12,5.76,4.03,3.53,3.44,0x284049,0xD5A364);
        for(double p:new double[]{40.47,43.58,46.74}){
            post(p,1.78,24,.051,1.93,WOOD);lantern(p,.33,24,1.32,0xFF9858);
        }
        // Low shopfronts, under the houses, at the actual player's eye
        // level. Lamps are recessed on the water side of the raised walk.
        for(int i=0;i<4;i++){
            double a=41.59+5.77*i;
            trim(a-.26,25.14,a+5.33,25.92,-.8,.33,WOOD);
            trim(a+.34,25.63,a+5.28,25.92,-3.61,.87,0x654236);
            for(int k=0;k<6;k++){
                double u=a+.77+k*.82;
                trim(u-.43,25.36,u+.43,25.68,-2.75,1.99,0x5B3330);
                pane(u-.35,25.23,u+.35,25.39,-2.65,-.96,0xD48649);
                light(u-.32,-2.56,25.17,u+.32,-1.16,25.28,k%2==1?0xFFC491:0xFFA84F);
                for(int j=0;j<3;j++)
                    trim(u-.38,25.14,u+.38,25.23,-2.64+j*.56,.06,WOOD);
            }
            trim(a+.37,22.73,a+4.71,22.96,-3.52,.47,0x724F42);
            light(a+.56,-3.21,22.96,a+4.51,-3.13,23.01,SUN);
            if(i>0){
                post(a+.88,-.79,22.54,.043,1.11,WOOD);
                trim(a+.77,21.19,a+1.01,22.78,.14,.21,WOOD);
                wall(a+.79,21.23,a+.98,21.51,.23,3.64,0x694732);
                lantern(a+.88,-1.72,22.54,.83,0xFF9858);
            }
        }
        var r=gallery();
        r.add(p(43.48,-3.52,24.08));finish(r);
    }

    // Su Lin: a bent, living timber roof-tree. Branch collars carry broad
    // orchid sprays above the island benches. Only the new riverbank path
    // reaches the picker’s loft, leaving the full ground circulation free.
    private void orchid(){
        final int bark=0x543D2B, moss=0x346E53, fleck=0x94B56B;
        for(int j=0;j<2;j++){
            double u=j==0?59.19:61.63,v=j==0?-2.52:3.32,dir=j==0?-1:1;
            for(int k=0;k<11;k++){
                double x=u+dir*(.48*Math.sin(k*.55)-k*.11),z=v+dir*.42*Math.sin(k*.34);
                double w=.59-.019*k;
                wall(x-w,z-w,x+w,z+w,G+.21+k*.69,G+1.02+k*.69,bark);
                if(k%3==1)trim(x-w-.07,z-w-.07,x+w+.07,z+w+.07,G+.73+k*.69,.112,BRONZE);
            }
            for(int i=0;i<5;i++){
                double t=Math.PI*.36*i+j*.87;
                double X=u-dir*1.36,Z=v-dir*.11,H=7.37+.34*i;
                for(int k=0;k<9;k++){
                    double a=X+.944*Math.cos(t+.18*Math.sin(k*.71)),
                           q=Z+.58*Math.sin(t),y=H+.39+.26*Math.sin(.78*k);
                    double r=k<4?.34:.22;
                    trim(Math.min(a,X)-r,Math.min(q,Z)-r,Math.max(a,X)+r,Math.max(q,Z)+r,H-.32,y-H+.53,bark);
                    X=a;Z=q;H=y;
                    if(k>3){
                        double w=1.17+.44*Math.sin(k*1.5+i);
                        trim(a-w,q-1.01,a+w,q+1.01,H-.10,.62,k%2==0?moss:0x366054);
                        trim(a-.77,q-.57,a+.94,q+.61,H+.43,.39,k%2==0?fleck:MOSS);
                    }
                    if(k==6||k==8)raceme(a,q,H-.21,1.6+.65*(1+Math.sin(t*8+k)),i+j);
                }
            }
        }
        // Aperture between the two gardens: white and pale lilac sections
        // continue the silhouette of the climbing orchids over the eaves.
        for(int j=0;j<3;j++){
            double z=-14.18+j*14.87,h=j==1?12.94:8.54;
            for(int k=0;k<23;k++){
                double t=Math.PI*k/23,u=Math.PI*(k+1)/23;
                double q=z-6.42*Math.cos(t),Q=z-6.42*Math.cos(u),
                    Y=h+4.35*Math.sin(t),y=h+4.35*Math.sin(u);
                trim(70.52,q-.17,72.21,Q+.19,Math.min(y,Y)-.31,.66+Math.abs(Y-y),k%6==0?BRONZE:GREEN);
                trim(72.19,q-.11,72.51,Q+.17,Math.min(y,Y)-.23,.51+Math.abs(Y-y),k%3==0?RICE:0x92B085);
                if(k%3==1){
                    double mid=(q+Q)*.5;
                    raceme(72.08,mid,Math.min(y,Y)-.19,2.15+1.1*Math.sin(t*3.0),k+j);
                }
            }
            for(double q:new double[]{z-6.25,z+6.25}){
                wall(70.41,q-.54,72.1,q+.54,G,h+.21,0x2A5A48);
                for(int k=0;k<9;k++){
                    double y=1.25+(h-1.46)*k/9;
                    trim(70.26,q-.69,72.28,q+.69,y,.11,k%3==0?0xD7AC69:MOSS);
                }
            }
        }
        // A long sheltered loft follows the side of the growing house.
        // Ten treads, a turn through the light trough and the seat niche.
        var r=gallery();
        double y=5.11;
        for(int i=0;i<10;i++){
            double a=62.32+i*.67,h=G+(i+1)*.4;
            deck(a,17.57,a+.672,20.63,h,0xA8734E);
            wall(a,17.44,a+.67,17.7,G-.12,h+.84,0x46583D);
            trim(a,17.41,a+.68,17.73,h+.83,.14,GOLD);
            shade(a,20.53,a+.67,20.72,h-.36,h+.96,GREEN);
            r.add(p(a+.335,h,19.26));
        }
        deck(69.01,11.13,71.71,20.71,y,0xA8734E);
        deck(48.91,10.33,69.1,14.1,y,0x986445);
        for(double x:new double[]{49.15,54.21,65.29,70.71}){
            wall(x-.42,10.83,x+.42,12.81,G,y-.24,GREEN);
            light(x-.59,y-.64,12.74,x+.59,y-.54,12.96,SUN);
        }
        balcony(48.91,10.37,69.13,10.49,y,GREEN);
        balcony(48.91,13.85,68.88,14.02,y,GREEN);
        balcony(48.91,10.26,49.08,13.98,y,GREEN);
        balcony(71.49,11.28,71.64,20.68,y,GREEN);
        balcony(69.09,20.57,71.68,20.72,y,GREEN);
        balcony(68.98,13.87,69.19,17.6,y,GREEN);
        balcony(69.12,11.09,71.67,11.24,y,GREEN);
        r.add(p(70.16,y,19.26));r.add(p(70.16,y,12.46));r.add(p(50.41,y,12.46));
        finish(r);
        // A cooler frame, at eye level, below each side truss.
        trim(48.86,13.81,71.09,14.11,7.93,.34,GREEN);
        for(int i=0;i<11;i++){
            double x=49.36+1.89*i;
            raceme(x,13.94,8.09,1.22+.49*Math.abs(Math.sin(i*1.14)),i);
            trim(x-.66,10.37,x+.66,10.69,y+1.02,.19,i%3==0?MOSS:GREEN);
        }
        // A cooler, recessed path on the far side, reserved for plants.
        for(double a:new double[]{49.91,56.19,65.7}){
            garden(a,-17.08,G,5.4,fleck);
            garden(a+1.28,-12.15,G,4.52,moss);
            rest(a+.4,G,-14.39,2.77,WOOD);
        }
    }
    private void raceme(double a,double q,double h,double length,int j){
        post(a,h-length,q,.062,length+.32,0x465D40);
        for(int k=0;k<6;k++){
            double y=h-length*(k+1)/6,t=j+k*2.39;
            double x=a+.18*Math.cos(t),z=q+.18*Math.sin(t),w=.32-.024*k;
            trim(x-w,z-w,x+w,z+w,y,.255,k<2?0x80558A:k<4?0xBA7CA0:0xDDADBB);
            if(k==1||k==4)light(x-w-.026,y+.079,z-w-.024,x+w+.034,y+.16,z+w+.037,0xFFDBB7);
        }
    }

    // The public mezzanine runs behind the audience; the two return
    // wings are boxes, not columns in the sight line. A pleated canopy
    // spreads from the back of the balcony.
    private void operaHouse(){
        double y=7.51;
        deck(47.07,-2.14,75.66,2.08,y,0x954735);
        for(double x:new double[]{47.12,71.22}){
            deck(x,1.92,x+4.42,16.57,y,0x95523C);
            for(double q:new double[]{3.17,14.89}){
                wall(x+.21,q-.84,x+4.18,q+.86,G,y-.22,VELVET);
                trim(x+.04,q-1.06,x+4.29,q+1.07,y-1.12,.58,GOLD);
                for(int k=0;k<4;k++){
                    double u=x+.57+k*.99;
                    trim(u-.22,q-.98,u+.22,q-.79,2.21,3.41,0x5B2C35);
                    light(u-.093,2.75,q-.99,u+.093,4.75,q-.965,SUN);
                }
            }
            boolean west=x<55;
            double inner=west?x+4.33:x+.11,outer=west?x+.13:x+4.29;
            balcony(inner-.12,2.01,inner+.12,16.36,y,PLUM);
            balcony(outer-.12,1.95,outer+.12,16.52,y,PLUM);
            balcony(x,16.32,x+4.42,16.52,y,CINNABAR);
            for(double q:new double[]{3.25,7.11,10.89,14.9}){
                double a=west?x+.31:x+4.12;
                wall(a-.23,q-.67,a+.23,q+.68,y,12.39,VELVET);
                trim(a-.43,q-.81,a+.43,q+.81,11.68,.51,BRONZE);
                lantern(inner,10.06,q,1.21,0xFF965E);
                post(inner,11.32,q,.065,1.61,WOOD);
                beam(x-.22,q-.17,x+4.67,q+.16,12.37,.57,VELVET);
            }
            hip(x+2.18,9.39,3.36,8.39,12.62,3.32,0x344347,GOLD);
            for(double q:new double[]{4.71,8.59,12.47}){
                double a=west?outer+.84:outer-.84;
                trim(a-.51,q-.91,a+.51,q+.91,y,.54,0xA34C42);
                trim(outer-.21,q-1.09,outer+.21,q+1.11,y+1.46,.37,PLUM);
            }
        }
        // Public stairs and stage remain accessible without a ticket.
        b.clear(55.17,14.17,68.42,17.08,.86,4.68);
        var r=gallery();
        deck(47.06,-15.62,52.06,-1.81,G,0xB48B69);
        r.add(p(68.01,G,-11.31));r.add(p(60.85,G,-11.31));
        r.add(p(60.85,G,13.69));
        for(int i=0;i<3;i++)r.add(p(60.85,G+(i+1)*.41,14.7+i*.86));
        r.add(p(60.85,2.34,22.56));r.add(p(60.85,2.34,16.42));
        r.add(p(60.85,1.93,15.56));r.add(p(60.85,1.52,14.7));
        r.add(p(60.85,G,13.69));r.add(p(60.85,G,-13.83));r.add(p(49.31,G,-13.83));
        for(int i=0;i<16;i++){
            double q=-13.02+i*.68,h=G+.40*(i+1);
            deck(47.34,q,51.26,q+.682,h,0xB17149);
            trim(47.31,q,51.29,q+.682,h-.52,.18,WOOD);
            for(double x:new double[]{47.27,51.34}){
                wall(x-.12,q,x+.12,q+.684,G-.07,h+.84,PLUM);
                trim(x-.16,q,x+.16,q+.702,h+.83,.17,GOLD);
            }
            r.add(p(49.31,h,q+.34));
        }
        r.add(p(49.31,y,-.23));r.add(p(61.16,y,-.23));
        r.add(p(73.39,y,-.23));r.add(p(73.39,y,14.31));
        finish(r);
        balcony(51.46,-2.09,75.6,-1.91,y,PLUM);
        balcony(47.08,-2.1,47.31,2.16,y,PLUM);
        balcony(75.45,-2.06,75.63,1.99,y,PLUM);
        balcony(51.34,1.88,71.24,2.06,y,PLUM);
        for(double x:new double[]{52.23,69.82}){
            wall(x-.63,-1.89,x+.64,-1.09,y,14.38,0x80332A);
            wall(x-.63,1.03,x+.64,1.77,y,14.38,0x80332A);
            trim(x-.76,-1.92,x+.76,1.89,11.26,2.25,0x80332A);
        }
        // Folded fan. The hinge sits on the rear mezzanine lintel.
        for(int i=-11;i<=11;i++){
            double t=i*.09,d=Math.sin(t),e=Math.cos(t);
            for(int k=0;k<13;k++){
                double a=61.14+1.32*k*d,q=-3.78+1.27*k*e,
                    h=13.67+.32*k+1.22*Math.sin(k*.34)+.22*(i&1),w=.32+k*.066;
                double dx=Math.abs(.73*d),dz=Math.abs(.7*e);
                trim(a-w*e-dx,q-w*Math.abs(d)-dz-.08,a+w*e+dx,q+w*Math.abs(d)+dz+.08,h,.66,
                     i%4==0?0x742B31:k==12?0xD89651:k==11?0xBF5133:i%2==0?0xC24A3D:0xE08B5B);
                if(i%2==0){
                    trim(a-dx-.132,q-dz-.138,a+dx+.132,q+dz+.138,h-.27,.36,BRONZE);
                    if(k==12)light(a-.36,h-.42,q-.34,a+.38,h-.19,q+.34,0xFFB553);
                }
            }
        }
        trim(51.74,-4.09,70.34,-1.29,13.36,.63,VELVET);
        for(int j=0;j<5;j++){
            double w=3.74-.51*j;
            trim(61.14-w,-4.29,61.14+w,-1.13,13.61+j*.39,.42,j%2==0?BRONZE:PLUM);
        }
        // Open diamond lattice on the rear balcony catches the red
        // reflection from the canopy when viewed from the stage.
        for(int i=0;i<21;i++){
            double x=53.18+i*.788;
            for(int j=0;j<6;j++){
                double a=x+.36*Math.sin(j*Math.PI/2+i*Math.PI),h=8.41+j*.81;
                trim(a-.19,-1.87,a+.19,-1.55,h,.91,j%3==0?GOLD:PLUM);
                if((i+j)%4==1)light(a-.18,h+.27,-1.54,a+.18,h+.65,-1.47,SUN);
            }
        }
        // Moon in the staged landscape and paired staggered eaves.
        for(int i=-6;i<=6;i++){
            double width=Math.sqrt(46-i*i)*.181;
            light(62.86-width,6.29+i*.18,26.02,62.86+width,6.48+i*.18,26.22,0xFFF2BB);
        }
        for(int k=0;k<22;k++){
            double a=50.74+k*.973,h=11.18+1.82*Math.pow(Math.abs(k-10.5)/10.5,3);
            for(int j=0;j<3;j++){
                double q=14.56+j*.72;
                trim(a-.19,q,a+1.02,q+.77,h+.34*j,.49,j==0?GOLD:j==1?CINNABAR:INK);
            }
            trim(a,15.17,a+.83,18.91,10.51,h-10.19,PLUM);
            if(k%3==1)lantern(a+.35,9.04,15.62,1.13,0xFFBF6B);
        }
        for(int i=0;i<7;i++){
            double a=52.39+i*2.78;
            trim(a-.46,-1.91,a+.46,1.85,6.41,.49,WOOD);
            light(a-.23,6.24,1.64,a+.23,6.44,1.95,0xFFB976);
        }
    }

    // Grain market. A pair of waterwheels at the opening, produce stalls
    // on the south aisle, a real threshing loft, and a suspended ripe
    // panicle for the length of the nave; its stems follow the vault.
    private void granary(){
        for(int sign:new int[]{-1,1}){
            double x=69.17,z=sign*15.84,y=7.72;
            for(double a:new double[]{x-1.23,x+1.27}){
                for(int k=0;k<9;k++){
                    double w=2.37-.19*k;
                    trim(a-.42,z-w,a+.42,z+w,G+k*.74,.82,k==8?BRONZE:WOOD);
                }
            }
            trim(x-2.49,z-.62,x+2.51,z+.62,y-.62,1.24,0x3E3B34);
            for(int j=0;j<48;j++){
                double a=Math.PI*j/24,q=z+5.96*Math.cos(a),h=y+5.96*Math.sin(a);
                trim(x-.81,q-.48,x+.81,q+.48,h-.49,.97,j%4==0?WOOD:BRONZE);
                if(j%4==0){
                    trim(x-.94,q-.77,x+.98,q+.77,h-.67,1.32,0x593C2B);
                    light(x+.98,h-.28,q-.34,x+1.06,h+.28,q+.34,SUN);
                    for(int k=1;k<=8;k++){
                        double v=z+k*.68*Math.cos(a),u=y+k*.68*Math.sin(a);
                        trim(x-.28,v-.36,x+.28,v+.36,u-.37,.74,0xBB8345);
                    }
                }
            }
        }
        // A common line of stalls frames, not blocks, the running route.
        for(int i=0;i<4;i++){
            double a=44.6+i*6.82,q=-5.1-1.27*(i%2);
            int dye=(new int[]{VELVET,JADE,0xB56D38,0x456B66})[i];
            wall(a-2.66,q-1.62,a+2.66,q-1.21,G,4.75,WOOD);
            trim(a-2.45,q+.94,a+2.45,q+1.86,G,.96,0x90563D);
            trim(a-2.56,q+.81,a+2.56,q+1.98,G+.94,.17,SAND);
            for(int j=0;j<8;j++){
                double v=a+(j-3.5)*.67;
                for(int k=0;k<4;k++)
                    trim(v-.36,q-1.77+k*1.04,v+.36,q-.68+k*1.04,4.71-.24*k,.34,j%3==2?PEARL:dye);
                light(v-.28,3.83,q+2.34,v+.28,4.11,q+2.48,j%3==2?WARM:0xFFC969);
                for(int k=0;k<3;k++){
                    double x=v+.06*(k-1);
                    trim(x-.25,q+.94+.27*k,x+.24,q+1.29+.27*k,G+1.1,.23+.09*((k+j)%2),
                        (new int[]{0xD97B39,0xA2B44C,0xB43E32,0xECE2BF})[(i+j/2)%4]);
                }
            }
            for(double v:new double[]{a-2.46,a+2.46})post(v,G,q+1.43,.15,3.06,WOOD);
        }
        // Folded grains grow from one continuous stem; there is room for
        // the passenger below the tips, and the roof ties really meet it.
        for(int i=0;i<29;i++){
            double x=39.93+i*1.046,z=1.33+2.38*Math.sin(i*.19),
                h=7.97+2.12*Math.sin(i*.19+.39);
            trim(x-.55,z-.28,x+.56,z+.28,h-.31,.64,0x8C682D);
            if(i%7==0){
                trim(x-.113,z-.13,x+.12,z+.13,h,16.95-h,BRONZE);
                trim(x-1.03,z-.16,x+1.04,z+.16,15.88,.35,WOOD);
            }
            if(i%2==0)for(int sign:new int[]{-1,1}){
                for(int j=0;j<8;j++){
                    double a=x-.38*j,q=z+.84*sign*(j+.31),y=h+.37*j+.72*Math.sin(j*.59);
                    double w=.31+.24*Math.sin(j*.44);
                    trim(a-w,q-.5,a+w,q+.5,y-.35,.87,j>=6?0xCF7132:0xD3973C);
                    light(a-w+.03,y-.41,q-.47,a+w-.03,y-.27,q+.47,
                        (i+j)%4==0?0xFFF1BD:0xFFC95E);
                }
            }
        }
        var r=gallery();
        double y=6.71;
        for(int i=0;i<14;i++){
            double a=57.42-.7*i,h=G+.4*(i+1);
            deck(a-.702,14.63,a,18.2,h,0xBC8648);
            wall(a-.703,14.44,a,14.67,G-.06,h+.87,JADE);
            trim(a-.71,14.38,a,14.71,h+.81,.15,GOLD);
            shade(a-.7,18.11,a,18.27,h-.42,h+.96,GREEN);
            r.add(p(a-.35,h,16.48));
        }
        deck(42.43,5.97,47.64,19.29,y,0xA57548);
        for(double z:new double[]{6.81,13.76,18.34}){
            wall(42.91,z-.41,47.06,z+.41,G,y-.25,0x49645D);
            trim(42.53,z-.76,47.49,z+.74,y-1.01,.42,BRONZE);
        }
        balcony(42.41,5.98,42.62,19.24,y,WOOD);
        balcony(42.55,5.97,47.61,6.18,y,WOOD);
        balcony(42.55,19.11,47.61,19.27,y,WOOD);
        balcony(47.42,6.14,47.62,14.52,y,WOOD);
        balcony(47.42,18.16,47.62,19.24,y,WOOD);
        for(int j=0;j<12;j++){
            double a=43.47+.68*(j%2),q=8.31+1.8*(j/2);
            trim(a-.29,q-.48,a+.29,q+.48,y,.82+.31*(j%3),0xAF7942);
            trim(a-.31,q-.51,a+.31,q+.51,y+.52,.18,0x78522D);
        }
        r.add(p(46.32,y,16.48));r.add(p(46.32,y,7.12));finish(r);
    }

}
