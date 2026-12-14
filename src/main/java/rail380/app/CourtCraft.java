package rail380.app;

import rail380.app.LocalStation.*;
import static rail380.app.LocalStation.Part.*;

/**
 * The pond and the kiln share no building plan. Both use the existing
 * undertown: each new deck has a physical walk from its original stair.
 */
final class CourtCraft extends Craft {
    private CourtCraft(Builder b){super(b);}
    static void shrine(Builder b){new CourtCraft(b).court();}
    static void ware(Builder b){new CourtCraft(b).kiln();}
    static final int MINT=0x7DAD9A, COBALT=0x243E80, LAPIS=0x2A6197, PINK=0xF7B196, AZURE=0x73ABBE;
    static final double A=139.1,F=40.75;

    private void court(){
        final double ground=-3.69,upper=4.31;
        // The lookout entered from the third stair run overlooks a gold
        // flower basin. West of it the narrow gallery returns to the station.
        deck(132.73,34.53,145.47,49.16,upper,0xCC8061);
        for(double x:new double[]{132.82,145.3}){
            balcony(x-.07,35.58,x+.07,48.35,upper,JADE);
            for(double z:new double[]{35.16,47.86}){
                wall(x-.57,z-.66,x+.59,z+.67,ground,6.92,0x3B7671);
                for(int j=0;j<6;j++){
                    double width=.74+.148*Math.abs(3-j);
                    trim(x-width,z-width,x+width,z+width,5.83+j*.48,.5,j%2==0?MINT:JADE);
                }
                trim(x-1.33,z-1.45,x+1.33,z+1.45,8.66,.42,GOLD);
                for(double v:new double[]{z-.33,z+.33})
                    light(x-.63,ground+.64,v-.05,x+.65,3.45,v+.05,0xFFBF61);
            }
        }
        balcony(133.41,34.53,144.74,34.71,upper,GOLD);
        deck(136.36,47.01,143.36,51.7,upper,0xB96B53);
        for(double x:new double[]{136.36,143.36})
            balcony(x-.04,49.12,x+.04,50.56,upper,GOLD);
        for(int s:new int[]{-1,1}){
            double x=A+s*6.18;
            beam(x-.61,33.71,x+.61,49.37,8.68,.94,JADE);
            double z=F+s*6.18;
            beam(131.91,z-.54,146.27,z+.54,8.72,.89,0x8B4D4A);
            trim(131.87,z-.58,146.32,z+.58,8.57,.18,GOLD);
            for(int i=-4;i<=4;i++) {
                double v=A+i*1.17;
                double k=.48+.36*Math.pow(Math.cos(i*.84),2);
                lantern(v,8.57-1.22*k,z-.35,k,i%2==0?0xFFB576:0xFFE2AC);
            }
        }
        // Nine radial roof petals, each with an underside rib, a rose
        // heart and a pale rim. Their changing widths form real apertures.
        for(int petal=0;petal<10;petal++){
            double a=petal*Math.PI/5,ca=Math.cos(a),sa=Math.sin(a);
            for(int i=0;i<14;i++){
                double u=i/13.0,radius=5.64+8.88*u;
                double y=9.24+.77*u+7.39*Math.pow(u,2.64)+.61*(petal%2)*u;
                double w=.57+3.13*Math.pow(Math.sin(u*Math.PI),.69);
                double depth=1.21+Math.pow(u,3.1)*1.42;
                double x=A+ca*radius,z=F+sa*radius;
                for(int strip=-2;strip<=2;strip++){
                    double off=strip*w*.44,wave=.178*strip*strip;
                    double p=x-sa*off,q=z+ca*off;
                    double dx=.55*Math.abs(ca)+(.226*w+.05)*Math.abs(sa);
                    double dz=.55*Math.abs(sa)+(.226*w+.05)*Math.abs(ca);
                    int color=Math.abs(strip)==2?0xEDF2D3:strip==0?0xD76557:i<6?0xD68678:PINK;
                    beam(p-dx,q-dz,p+dx,q+dz,y+wave,depth,color);
                    if(strip==0)trim(p-dx-.03,q-dz-.02,p+dx+.03,q+dz+.02,y-.143,.18,GOLD);
                }
                if(i%2==1)light(x-.33,y-.28,z-.33,x+.33,y+.4,z+.33,0xFFD191);
            }
        }
        // Open crown; one sees a rosette, not the back of a flat roof
        // when looking up from the occupied terrace.
        for(int i=0;i<40;i++){
            double a=i*Math.PI/20;
            double x=A+5.9*Math.cos(a),z=F+5.9*Math.sin(a);
            trim(x-.59,z-.59,x+.59,z+.59,9.11,.74,0x98452E);
            if(i%2==0)light(x-.36,8.68,z-.36,x+.36,9.17,z+.36,0xFFE087);
            if(i%4==0){
                double h=3.63+.91*(i%8==0?1:0);
                post(x,9.52,z,.23,h,BRONZE);light(x-.47,9.52+h,z-.47,x+.47,10.33+h,z+.47,WARM);
            }
        }
        // A second, human-scale echo of the ceiling on the inner floor.
        for(int i=0;i<24;i++){
            double a=i*Math.PI/12,r=2.37+.55*Math.cos(6*a);
            for(int j=0;j<2;j++){
                double y=j==0?upper:ground, k=j==0?r:1.31*r;
                double x=A+k*Math.cos(a),z=F+k*Math.sin(a);
                b.box(x-.19,y+.007,z-.19,x+.19,y+.026,z+.19,i%2==0?GOLD:0xBB5147,false,MARKING);
            }
        }
        // White stone arcade at the water's edge and low lotus leaf lamps.
        for(double x:new double[]{112.73,165.61}){
            double s=x<A?-1:1;
            wall(x-.43,24,x+.43,59.25,.93,3.25,0x587D70);
            for(int i=0;i<6;i++){
                double z=26.97+i*5.66;
                wall(x-.51,z-2.73,x+.51,z+2.73,3.25,4.27+(i%3)*.63,PEARL);
                hip(x+s*.18,z,1.31,3.15,4.24+(i%3)*.63,1.58,JADE,SAND);
                for(int m=-2;m<=2;m++){
                    double q=z+m*.59;
                    beam(x-.71,q-.16,x+.71,q+.18,1.14+.19*Math.abs(m),.86,BRONZE);
                    light(x-.74,1.36+.19*Math.abs(m),q-.08,x+.74,1.97+.19*Math.abs(m),q+.11,0xF7C067);
                }
            }
        }
        for(double x:new double[]{126.7,150.47}){
            for(double z:new double[]{35.2,41.87,47.38}){
                for(int i=0;i<6;i++){
                    double a=i*Math.PI/3,p=x+.84*Math.cos(a),q=z+.8*Math.sin(a);
                    trim(p-.48,q-.43,p+.48,q+.43,ground,.32,0x417253);
                    trim(p-.39,q-.39,p+.39,q+.39,ground+.29,.45,i%2==0?PINK:RICE);
                }
                light(x-.51,ground+.28,z-.51,x+.51,ground+.94,z+.51,0xFFE78B);
            }
        }
        // Ground-level lead-in is flanked by banks, not a bare concrete
        // causeway. Their open facets aim at the illuminated lotus.
        for(int sign:new int[]{-1,1}){
            for(int j=0;j<5;j++) {
                double x=78.1+20.21*j,z=sign*9.52;
                if(sign>0&&j==3)continue;
                deck(x-8.64,z-4.16,x+8.64,z+4.16,1.11,0xB1BEAA);
                double v=sign*6.55;
                trim(x-8.13,v-.5,x+8.13,v+.5,1.11,.49,JADE);
                for(int m=-2;m<=2;m++){
                    double u=x+2.88*m;
                    trim(u-.87,v-.73,u+.87,v+.73,1.59,.34,BRONZE);
                    post(u,1.93,v,.14,1.49,0xAE7355);
                    lantern(u,3.21,v,.94,WARM);
                }
            }
        }
        b.clear(132.62,34.42,145.51,51.70,upper-.39,8.23);
    }

    // Blue underglaze kiln district, no shared footprint with the lotus.
    // The kiln vault is real headroom over the market's lower street.
    private void kiln(){
        final double y=-5.29;
        for(int j=0;j<5;j++){
            double z=30.77+j*4.35;
            arch(false,91.6,z,y,8.02,5.58,.74,.6,0x713423,0xD17842);
            for(int d:new int[]{-1,1}){
                double x=91.6+4.19*d;
                wall(x-.42,z-.45,x+.42,z+.45,y,.76,0xA0472A);
                for(int t=0;t<7;t++){
                    double a=91.6+d*(3.78-.49*t);
                    double h=y+2.61+2.58*Math.sqrt(1-Math.pow((a-91.6)/4,2));
                    trim(a-.26,z-.51,a+.26,z+.5,h-.19,.51,t%2==0?0xEC9C51:0xB95D29);
                }
                light(x-.56,y+.62,z-.5,x+.56,y+1.87,z+.5,0xFFAB57);
            }
            if(j>0&&j<4){
                for(int d:new int[]{-1,1}){
                    double x=91.6+d*3.21;
                    trim(x-.57,z-2.8,x+.57,z-1.2,y,.69,0x723726);
                    pot(x,z-2.02,y+.69,.68,1.55,false);
                }
            }
        }
        for(int s:new int[]{-1,1}){
            double z=s<0?30.39:48.65;
            trim(87.57,z-.5,95.63,z+.5,y+5.48,.47,BRONZE);
        }
        // A warm kiln eye closes the lower path; the far end is not a
        // view into soil or into the underside of the upper public road.
        wall(81.44,51.05,97.02,51.77,y,1.11,0x8A402B);
        for(int j=-10;j<=10;j++){
            double u=91.6+.283*j,dh=2.51*Math.sqrt(1-Math.pow(j/10.2,2)),m=-2.16;
            trim(u-.142,50.63,u+.146,51.21,m-dh,dh*2,0xCE6E34);
            light(u-.14,m-dh*.84,50.43,u+.14,m+dh*.84,50.65,0xFF9C4F);
        }
        trim(88.73,48.74,94.56,50.08,y,.68,0xB55E32);
        pot(91.62,49.4,y+.68,1.33,3.84,false);
        // Front rooms cut into deep cobalt-and-white trade houses. Windows
        // look toward the layered catwalk and travelling line of vendors.
        int index=0;
        for(double x:new double[]{81.5,113.8,141.9,166.8}){
            double X=x+(x<90?15.5:7.2),mid=(x+X)/2;
            for(double z:new double[]{27.14,51.13}){
                double d=z<35?-1:1;
                for(int k=0;k<3;k++){
                    double a=1.75+k*5.12;
                    trim(x-.28,z-.21,X+.28,z+.21,a+3.58,.32,k%2==0?COBALT:LAPIS);
                    trim(x-.58,z-.5,X+.58,z+.5,a+3.83,.26,AZURE);
                    for(double t:new double[]{x+.18,X-.18})wall(t-.23,z-.28,t+.23,z+.28,a-.67,a+3.77,COBALT);
                    if(k==0)continue;
                    for(double u=x+.95;u<X-.18;u+=1.52){
                        double w=Math.min(X-.25,u+.64);
                        if(w<=u-.63)break;
                        pane(u-.63,z-.14,w,z+.14,a,a+3.59,k%2==0?AZURE:0x568B9C);
                        trim(u-.6,z-.18,w,z+.18,a+.67,.16,0xEEE3CB);
                        wall(u-.77,z-.19,u-.64,z+.19,a,a+3.65,0x325279);
                        light(u-.48,a+2.96,z-.23,w-.15,a+3.15,z+.22,0xFFD499);
                    }
                }
                // The narrower upper gallery wraps beneath an overhanging
                // gable, which is itself the foot of the flues.
                for(int k=0;k<4;k++){
                    double span=(X-x)/2+1.23-k*.36;
                    double v=z+d*(.19+k*.31);
                    trim(mid-span,v-.24,mid+span,v+.24,15.70-.28*k,.35,k==3?0xDFBD79:0x264866);
                }
            }
            for(double t:new double[]{x-.13,X+.13}){
                for(int k=0;k<4;k++){
                    double z=31.4+k*5.26;
                    trim(t-.22,z-2.23,t+.22,z+2.23,1.17,10.11,k%2==0?LAPIS:COBALT);
                    trim(t-.33,z-2.04,t+.33,z+2.04,1.27,9.83,PEARL);
                    for(int l=-4;l<=4;l++){
                        double u=z+l*.41,h=7.31-2.85*Math.pow(l/4.,2);
                        trim(t-.364,u-.205,t+.364,u+.205,h,.73,LAPIS);
                    }
                    trim(t-.37,z-1.99,t+.37,z+1.99,3.14,.26,LAPIS);
                }
            }
            double top=x>=140?19.42:17.7;
            double r=x<90?7.52:x>160?4.27:4.72;
            beam(x-.38,28.85,X+.38,49.95,top-.17,.63,COBALT);
            pot(mid,index%2==1?35.0:42.54,top+.46,r,2.64*r,true);
            if(x<90)pot(mid,31.01,top+.46,3.48,11.04,true);
            index++;
        }
        // Three white horse-head gables in stepped silhouette. Their raised
        // ends shade both the visitor's bridge and the porcelain stalls.
        for(double q:new double[]{99.74,112.37,150.70,165.23}){
            for(int k=0;k<5;k++){
                double h=8.86+2.47*k,z=34.52+1.62*k;
                wall(q-.54,z-1.1,q+.56,z+2.15,1.11,h,PEARL);
                trim(q-.76,z-1.24,q+.76,z+2.32,h-.12,.44,COBALT);
                trim(q-.66,z-1.07,q+.66,z+2.11,h-.76,.19,0x588AA1);
            }
        }
        // A real return for the upper-level weaving gallery overlooks
        // the working market. One can turn here, rather than hit a window.
        deck(120.88,25.89,139.98,34.26,7.51,0xD2AC7A);
        for(double x:new double[]{121.19,139.55}){
            wall(x-.27,29.59,x+.27,34.15,1.11,13.6,0x565D76);
            wall(x-.44,29.47,x+.43,30.09,7.52,13.23,0xB1563F);
        }
        balcony(121.09,31.02,121.27,33.99,7.51,COBALT);
        balcony(121.35,34.04,139.54,34.22,7.51,0x455E83);
        beam(120.37,26.42,140.54,34.73,13.26,.46,0x637E85);
        hip(130.57,30.49,11.79,5.34,13.62,4.82,0x213D5E,BRONZE);
        for(int i=0;i<9;i++){
            double u=122.55+i*1.98;
            trim(u-.64,32.87,u+.64,33.85,7.51,.78,0x8D6751);
            pot(u,33.36,8.29,.54,.9+.69*(i%2),false);
            lantern(u,12.11,26.62,.93,WARM);
            post(u,13.1,26.62,.05,.34,WOOD);
        }
        // The roof of the ordinary station hall is read as glazed eaves.
        // A continuous public stall boundary leaves the 3 transverse paths.
        for(int j=0;j<7;j++){
            double u=new double[]{66,77,103,113,138,161,177}[j];
            for(double v:new double[]{-5.21,5.21}){
                trim(u-2.37,v-.71,u+2.37,v+.71,1.11,.94,0x875340);
                trim(u-2.46,v-.79,u+2.46,v+.79,2.04,.14,0xDBB678);
                for(int i=-1;i<=1;i++)pot(u+1.31*i,v,2.18,.53,1.61-.32*(Math.abs(i)),false);
            }
        }
        // Cobalt square edging and sun-lattice on the south side façades.
        for(double[] v:new double[][]{{95.46,111.35,-20.38,5.76},{113.72,131.62,-23.14,5.11},
                    {137.2,149.83,-26.15,8.38},{160.54,175.83,-18.58,5.97}}){
            double x=v[0],X=v[1],z=v[2],h=v[3];
            trim(x-.36,z-.23,X+.36,z+.36,h-.49,.43,LAPIS);
            trim(x-.37,z-.31,X+.37,z+.52,h-.66,.18,BRONZE);
            for(double u=x+.88;u<=X-.48;u+=1.89){
                pane(u-.56,z-.11,u+.51,z+.21,2.1,h-.69,AZURE);
                wall(u-.73,z-.13,u-.55,z+.28,1.11,h-.51,COBALT);
                light(u-.42,2.42,z+.19,u+.33,2.65,z+.23,WARM);
            }
        }
        b.clear(120.88,25.89,139.98,34.26,7.14,13.25);
    }

    // Successive square sections are turned into a ceramic profile.
    // For the skyline use clipped corners, a blue landscape belt and a neck.
    private void pot(double x,double z,double y,double r,double h,boolean skyline){
        final int n=skyline?23:7;
        for(int i=0;i<n;i++){
            double u=(i+.5)/n,p=y+i*h/n;
            double d=r*(u<.63?.54+.49*Math.pow(Math.sin(u/.66*Math.PI),.76):u<.85?.395:.48);
            int ink=i==0||i==n-1||i==n-2||i==n/2?COBALT:i%5==0?LAPIS:0xF7EDD0;
            trim(x-d,z-.56*d,x+d,z+.56*d,p,h/n+.005,ink);
            if(skyline){
                trim(x-.56*d,z-d,x+.56*d,z+d,p,h/n+.005,ink);
                trim(x-.84*d,z-.84*d,x+.84*d,z+.84*d,p,h/n+.005,ink);
                if(i==4||i==15||i==20)
                    light(x-.59*d,p+.04,z-d-.12,x+.59*d,p+h/n-.04,z+d+.12,0xF6C075);
                if(i>4&&i<14){
                    double a=Math.pow(Math.sin((i-4)*Math.PI/10),.46);
                    for(double sign:new double[]{-1,1}){
                        double v=z+d*sign;
                        trim(x-.34*d*a,v-.08,x+.34*d*a,v+.08,p,h/n+.02,i<7?0x81AFB3:COBALT);
                    }
                }
            }else trim(x-.59*d,z-.88*d,x+.59*d,z+.88*d,p,h/n+.008,ink);
        }
    }
}
