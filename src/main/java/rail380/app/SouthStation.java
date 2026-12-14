package rail380.app;

import java.util.ArrayList;
import java.util.List;
import rail380.app.LocalStation.*;
import static rail380.app.LocalStation.Part.*;

/**
 * Eight southern exchanges along the circuit. Each town has its own plan,
 * ceiling section and surface route. Parts in these halls are as physical
 * as the platform: the same geometry is used for walking, route clearance,
 * local culling and lighting. The optional spurs are the older port/local
 * workshops at the edges of these districts, not the route to the ticket hall.
 */
final class SouthStation extends Craft {
    private static final int[] SIDES={-1,1};
    private static final double G=1.11;
    private final int n;
    private final double edge,front,h;
    private SouthStation(Builder b){super(b);n=b.index+1;edge=b.edge;front=b.front;h=b.half;}
    static boolean owns(int i){return switch(i+1){case 13,14,15,17,18,20,21,22->true;default->false;};}
    static void build(Builder b){new SouthStation(b).town();SouthRelief.finish(b);}
    static void cover(Builder b){new SouthStation(b).exchange();}
    private static Point town(double x,double z){return new Point(x,G,z);}
    static List<Point> approach(Builder b){
        ArrayList<Point> p=new ArrayList<>();
        p.add(town(b.edge-2.4,0));
        switch(b.index+1){
            case 13->{
                p.add(town(133,0));p.add(town(119,-2.7));p.add(town(110,-11));
                p.add(town(78,-11));p.add(town(66,0));
            }
            case 14->{
                p.add(town(115.5,0));p.add(town(104,0));
                for(int i=0;i<=16;i++){
                    double t=Math.PI*i/16;
                    p.add(town(80+19.8*Math.cos(t),19.8*Math.sin(t)));
                }
            }
            case 15->{
                p.add(town(91.75,0));p.add(town(84,0));p.add(town(84,-9.5));
                p.add(town(63.9,-9.5));p.add(town(63.9,0));
            }
            case 17->{
                p.add(town(106.2,0));p.add(town(101,5));
                span(p,100,71,5,10);
                p.add(town(63,0));
            }
            case 18->{
                p.add(town(130.9,0));p.add(town(117,0));p.add(town(110,14));
                p.add(town(96,14));p.add(town(88,4.5));p.add(town(79,4.5));p.add(town(68,0));
            }
            case 20->{
                p.add(town(104.27,0));p.add(town(98,0));p.add(town(98,-12));
                p.add(town(86,-12));p.add(town(86,-22));p.add(town(71,-22));
                p.add(town(71,-9));p.add(town(62,-9));p.add(town(62,0));
            }
            case 21->{
                p.add(town(133.2,0));p.add(town(120,0));p.add(town(120,-14));p.add(town(104,-14));
                p.add(town(104,2));p.add(town(88,2));p.add(town(88,-6));p.add(town(72,-6));p.add(town(72,0));
            }
            case 22->{
                p.add(town(155.8,0));p.add(town(142,0));p.add(town(142,-7));
                span(p,139,71,-7,16);p.add(town(65,-7));p.add(town(65,0));
            }
            default->throw new AssertionError();
        }
        p.add(town(53,0));p.add(town(b.front-1,0));return List.copyOf(p);
    }
    private static void span(ArrayList<Point> p,double x,double end,double z,int treads){
        p.add(town(x+.7,z));
        for(int i=0;i<treads;i++)p.add(new Point(x-.72*i-.36,G+.4*(i+1),z));
        p.add(new Point(end+.72*treads+.63,G+.4*treads,z));
        for(int i=treads-1;i>=0;i--)p.add(new Point(end+.72*i+.36,G+.4*(i+1),z));
        p.add(town(end-.7,z));
    }
    private void span(double x,double end,double z,double half,int steps,int stone,int edgeInk){
        for(int i=0;i<steps;i++)for(double u:new double[]{x-.72*i-.72,end+.72*i}){
            double y=G+.4*(i+1);
            solid(u,y-.64,z-half,u+.7201,y,z+half,i%4==0?SAND:stone,STAIR);
            b.clear(u,z-half,u+.7202,z+half,y-.68,y+3.21);
            for(int d:SIDES){double a=z+half*d;balcony(u,a-.14,u+.72,a+.14,y,edgeInk);}
        }
        double l=end+.72*steps,r=x-.72*steps,y=G+.4*steps;
        deck(l,z-half,r,z+half,y,stone);
        for(int d:SIDES){double a=z+half*d;
            balcony(l,a-.14,r,a+.14,y,edgeInk);
            beam(l-1.43,a-.34,r+1.43,a+.34,y-.82,.46,edgeInk);
            light(l,y-.59,a-.36,r,y-.48,a+.36,WARM);
        }
    }
    private void town(){
        switch(n){
            case 13->harbour();case 14->moon();case 15->scriptorium();case 17->terraces();
            case 18->grotto();case 20->lakes();case 21->go();case 22->sky();
            default->throw new AssertionError();
        }
    }
    // A dark or glazed backing cut into individual lamps, shutters and a
    // narrow frieze. Buildings away from the guest route use closed facades.
    private void shop(double x,double z,double X,double Z,double y,double Y,int coat,int sill,int windows){
        // Ground-level loggias face the public lane. Higher, shallow and
        // remote bays are closed, with a lattice in front of the window.
        double w=X-x,d=Z-z,c=(x+X)*.5,v=(z+Z)*.5;
        boolean publicRoom=(n==21||n==22||n==13||n==20||n==14)
            &&Math.abs(y-G)<.39&&d>6&&w>6&&Y>G+3.31;
        int sideFacing=v>0?-1:1;
        if(!publicRoom)wall(x,z,X,Z,y,Y,coat);
        else{
            double front=sideFacing>0?Z:z,back=sideFacing>0?z:Z;
            deck(x,z,X,Z,G,0xC28D60);
            wall(x,z,x+.57,Z,G,Y,coat);
            wall(X-.57,z,X,Z,G,Y,coat);
            wall(x,back-.33,X,back+.33,G,Y,coat);
            beam(x,z,X,Z,Y-.46,.46,WOOD);
            double opening=Math.min(3.3,w*.36);
            wall(x,front-.27,c-opening,front+.27,G,Y,coat);
            wall(c+opening,front-.27,X,front+.27,G,Y,coat);
            trim(c-opening,front-.33,c+opening,front+.33,G+3.06,Y-G-3.06,coat);
            trim(c-opening-.17,front-.68,c+opening+.17,front+.68,G+2.83,.26,BRONZE);
            for(int h:SIDES){
                double u=c+h*(opening+.13),q=front+sideFacing*.43;
                trim(u-.157,q-.13,u+.157,q+.13,G,2.92,sill);
                light(u-.21,G+2.1,q-.18,u+.21,G+2.75,q+.18,0xFFBC70);
            }
            if(d>7.7&&w>7.61){
                kettle(c,v,G,WOOD);
                for(int dir:SIDES)rest(c+dir*(w*.5-1.83),G,v,1.85,JADE);
            }else rest(c,G,back+sideFacing*1.41,w*.56,WOOD);
            lantern(c,Y-1.91,v,1.18,WARM);
            trim(c-1.46,back-.46,c+1.46,back+.46,G+.91,1.92,GOLD);
            trim(c-1.32,back-.487,c+1.32,back+.487,G+1.03,1.69,JADE);
            b.clear(x,z,X,Z,G-.42,Y);
        }
        if(!publicRoom)trim(x-.22,z-.24,X+.22,Z+.24,y+.12,.29,sill);
        trim(x-.33,z-.3,X+.32,Z+.3,Y-.39,.38,sill);
        int bays=Math.clamp((int)(d/3.35),1,6);
        for(int side:SIDES){
            double a=side<0?x-.091:X+.091;
            for(int k=0;k<bays;k++){
                double u=z+(k+.5)*d/bays,bw=d/bays*.332;
                trim(a-.092,u-bw,a+.092,u+bw,y+.85,Y-y-1.72,windows);
                trim(a-.17,u-bw-.10,a+.17,u+bw+.10,Y-.86,.13,sill);
                light(a-.201,y+1,u-.048,a+.201,Y-1,u+.048,WARM);
            }
            double edge=side>0?Z+.095:z-.095;
            int count=Math.clamp((int)(w/3.51),1,7);
            for(int k=0;k<count;k++){
                double span=w/count,mid=x+(k+.5)*span;
                if(publicRoom&&side==sideFacing&&Math.abs(mid-c)<Math.min(3.3,w*.36)+span*.36)continue;
                trim(mid-span*.37,edge-.11,mid+span*.37,edge+.11,y+.91,Y-y-1.73,windows);
                trim(mid-span*.39,edge-.13,mid+span*.39,edge+.13,Y-.77,.13,sill);
                trim(mid-.075,edge-.14,mid+.075,edge+.14,y+.90,Y-y-1.68,coat);
            }
        }
    }
    // Low street furniture and hanging lights are independent of the
    // active station gates. Leave the edge around the tracks untouched.
    private void lampPost(double x,double z,double y,int base,double scale){
        double r=.27*scale,a=y+1.18*scale;
        wall(x-r,z-r,x+r,z+r,y,a,base);
        trim(x-r*1.35,z-r*1.35,x+r*1.35,z+r*1.35,a,.13,BRONZE);
        light(x-r,y+1.18*scale+.13,z-r,x+r,a+.65*scale+.13,z+r,WARM);
        trim(x-r*1.53,z-r*1.53,x+r*1.53,z+r*1.53,a+.65*scale+.13,.16,INK);
    }
    private void square(double x,double z,double half,double y,int stone,int mid){
        // flush inlaid stone seal. It cannot displace a passenger.
        for(int side:SIDES){
            b.box(x-half,G+.015,z+side*half-.12,x+half,G+.021,z+side*half+.12,stone,false,MARKING);
            b.box(x+side*half-.12,G+.014,z-half,x+side*half+.12,G+.022,z+half,stone,false,MARKING);
        }
        for(int i=-6;i<=6;i++){
            double w=half*(.91-.127*Math.abs(i)),v=z+i*half*.134;
            b.box(x-w,y+.023,v-half*.067,x+w,y+.026,v+half*.067,mid,false,MARKING);
        }
    }
    private void thread(double a,double z,double X,double Z,double y,int howMany,int ink){
        if(X<a){double u=a;a=X;X=u;}
        if(Z<z){double u=z;z=Z;Z=u;}
        trim(a-.06,z-.06,X+.06,Z+.06,y,.084,WOOD);
        for(int i=0;i<howMany;i++){
            double t=(i+.51)/howMany,x=a+(X-a)*t,v=z+(Z-z)*t,d=.45+.27*Math.sin(i*.72);
            post(x,y-d,v,.04,d,WOOD);
            lantern(x,y-d-.97,v,.89,i%2==0?ink:WARM);
        }
    }
    private void kettle(double x,double z,double y,int color){
        double s=.62;
        wall(x-s,z-s,x+s,z+s,y,y+.61,INK);
        trim(x-.73,z-.73,x+.73,z+.73,y+.61,.12,color);
        for(int d:SIDES)rest(x,y,z+d*1.53,2.21,color);
    }
    private void channel(double x,double z,double X,double Z,double y,int m){
        trim(x-.06,z-.06,X+.06,Z+.06,y-.39,.2,m);
        light(x,y-.2,z,X,y+.015,Z,WARM);
    }
    private void exchange(){
        double y=b.roofY, c=(9.1+front)*.5, a=(front-9.1)*.5;
        switch(n){
            case 13->{
                // Folded porcelain sails, with a wide raised light slot.
                for(int d:SIDES)for(int j=0;j<15;j++){
                    double w=(h+2.1)/15,z=d*(j+.5)*w,k=(j+.5)/15.0;
                    double u=y+.72+(d==1?10:5.3)*(1-Math.sin(k*1.42));
                    beam(8.3,z-w*.5,front+3,z+w*.5,u,.61,j%5==0?BRONZE:RICE);
                    if(j%3==1)channel(8.8,z-.09,front+1,z+.09,u,JADE);
                    if(j<14)pane(front-.13,z-w*.5,front+.16,z+w*.5,y-.01,u+.01,TERN);
                    double u2=y+.72+(d==1?10:5.3)*(1-Math.sin((j+1.5)/15*1.42));
                    if(j<14)trim(8.33,z+d*w/2-.09,front+3,z+d*w/2+.09,u2+.42,u-u2+.016,WOOD);
                }
                beam(7.9,-.29,front+3.4,.29,y+5.1,6.21,JADE);
            }
            case 14->{
                // One circular lantern above the ticket hall, not a flat
                // dome decoration: a square shoulder holds the deep drum.
                beam(7.6,-h-2.2,front+4,h+2.2,y,.46,JADE);
                for(int k=0;k<12;k++){
                    double r=(a-1)*Math.sqrt(1-Math.pow((k+.65)/12,2));
                    medal(c,0,y+.4+k*.67,r,.69,k%4==0?BRONZE:TERN);
                }
                eye(c,0,y-.04,7.35,JADE,BRONZE);
            }
            case 15->{
                for(int i=-12;i<=12;i++){
                    double z=(h+2)*i/12,up=y+.018*i*i;
                    beam(c-a-1.31,z-(h+2)/24,c+a+3.52,z+(h+2)/24,up,.62,i%3==0?WOOD:PEARL);
                    if(i%4==0)channel(c-a,z-.15,c+a+2.9,z+.15,up,BRONZE);
                }
                for(int d:SIDES)hip(c-1.6,d*(h-4),a+4.1,5.21,y+2.3,4.53,INK,BRONZE);
            }
            case 17->{
                for(int k=-1;k<=1;k++){
                    double z=k*(2*h/3),up=y+(k==0?5.23:k>0?1.76:0);
                    if(up>y)pane(9,z-h/3,front,z+h/3,y,up,TERN);
                    hip(c+2*k,z,a+3,h/3+2.23,up,5.1+k,MOSS,BRONZE);
                }
            }
            case 18->{
                for(int k=0;k<9;k++){
                    double z=(2*k-8)*(h+1)/9,up=y+1.01+(k%4)*1.15;
                    beam(8.25,z-(h+1)/9,front+2.1,z+(h+1)/9,y-.01,up-y+2,k%3==1?0x984835:0xc57551);
                    trim(8.14,z-(h+1)/9,front+2.23,z+(h+1)/9,up+1.91,.31,SAND);
                    channel(10.16,z-.3,front-2.05,z+.3,y,BRONZE);
                }
            }
            case 20->{
                hip(c,0,a+3.5,h+2.35,y+1.04,6.2,JADE,WOOD);
                for(int d:SIDES)hip(front-1.22,d*(h-4),9.1,8.05,y-.74,5.07,INK,BRONZE);
                for(int j=-1;j<=1;j++)hip(c-1.39,j*11.3,a-.5,5.15,y+5.19,4.62,INK,BRONZE);
            }
            case 21->{
                for(int i=0;i<3;i++)for(int j=0;j<5;j++){
                    double u=8+(a*2+4)*i/3,z=(j-2)*(2*h+3)/5;
                    double d=(a*2+4)/3,k=(2*h+3)/10,up=y+1.46*((i+1)*j%3);
                    beam(u,z-k,u+d,z+k,y,up-y+.64,((i+j)&1)==1?INK:PEARL);
                    if(i!=1&&j%2==1)medal(u+d/2,z,up+.64,3.21,1.04,i==0?INK:RICE);
                    channel(u+.29,z-k+.1,u+d-.32,z-k+.29,y,WOOD);
                }
            }
            case 22->{
                for(int d:SIDES)for(int i=0;i<16;i++){
                    double l=(h+2)/16,z=(i+.5)*l*d,u=y+.071*i*i;
                    beam(8.45,z-l/2,front+1.9,z+l/2,u,.81,i%4==0?BRONZE:NIGHT);
                    pane(front-.06,z-l/2,front+.19,z+l/2,y-.01,u+.14,TERN);
                    pane(9.1,z-l/2,9.38,z+l/2,y-.01,u+.14,JADE);
                    if(i%3==1)channel(8.93,z-.13,front+1,z+.13,u,BRONZE);
                }
                beam(8.45,-h-1.42,9.2,h+1.42,y,1.2,NIGHT);
            }
            default->throw new AssertionError();
        }
        b.clear(8.82,-h-.22,front+.5,h+.22,y-.31,y+2.8);
    }
    private void medal(double x,double z,double y,double r,double k,int ink){
        int steps=Math.clamp((int)Math.round(1.34*r),7,21);
        for(int i=-steps;i<=steps;i++){
            double t=2*r/(2*steps+1),w=r*Math.sqrt(1-Math.pow(t*i/r,2));
            beam(x-w,z+(i-.5)*t,x+w,z+(i+.5)*t,y,k,ink);
        }
    }
    private void eye(double x,double z,double y,double r,int m,int edge){
        for(int i=0;i<40;i++){
            double t=Math.PI*i/20,u=x+r*Math.cos(t),v=z+r*Math.sin(t),q=r*.092;
            trim(u-q,v-q,u+q,v+q,y-.46,.45,i%5==0?edge:m);
            if(i%2==0)light(u-q*.62,y-.54,v-q*.62,u+q*.62,y-.45,v+q*.62,WARM);
        }
    }
    /** Two junk sails, not towers: each window course narrows into its
     * curved yard. People pass between the billowing glass and the harbour. */
    private void harbour(){
        deck(55.97,-22.41,81,11.93,G,PEARL);
        deck(81,-22.41,108,-7.12,G,WOOD);
        deck(81,6,108,11.93,G,PEARL);
        deck(108,-22.41,123,11.93,G,PEARL);
        deck(123,-12.61,edge,6.01,G,SAND);
        mirror(81,-7.12,108,6,G);
        for(int d:SIDES){
            double z=d<0?-7.14:6;
            balcony(81,z-.13,108,z+.13,G,JADE);
            for(int i=0;i<11;i++){
                double a=81.25+2.45*i;
                trim(a,z-.27,a+.18,z+.27,G-.83,1.97,WOOD);
            }
        }
        for(double x:new double[]{61,116})kettle(x,6.37,G,WOOD);
        for(double x:new double[]{76.4,90.33,106.52,116.4})rest(x,G,-15.84,4.91,JADE);
        for(int d:SIDES){
            double center=d<0?88:97,z=d<0?-22.41:11.93,r=d<0?32:21,h=d<0?30:21;
            double lo=center-r,hi=center+r;
            wall(lo,z-1.14,hi,z+1.14,-6.65,G+.32,SLATE);
            for(int k=0;k<17;k++){
                double t=k/17.,dx=center+d*(8*t-4),half=r*(1-.85*Math.pow(t,1.4));
                double zc=z-d*7.25*Math.sin(t*Math.PI),y=G+t*h;
                // Opaque woven canvas along the curved keel. The previous
                // thin glass strip was nearly invisible at retail distances.
                double next=z-d*7.25*Math.sin((k+1)*Math.PI/17);
                double low=Math.min(zc,next)-.49,high=Math.max(zc,next)+.49;
                wall(dx-half,low,dx+half,high,y,y+h/17+.04,k%4==3?0x89B1AC:0xEADBB5);
                trim(dx-.21,low-.11,dx+.21,high+.11,y,h/17+.07,WOOD);
                double wing=half*.44;
                for(int side:SIDES)trim(dx+wing*side-.075,low-.021,dx+wing*side+.075,high+.021,y,h/17+.03,BRONZE);
                trim(dx-half-.37,zc-1.14,dx+half+.37,zc+1.14,y,.21,k%4==0?BRONZE:JADE);
                for(int f:SIDES){
                    double u=dx+f*half;
                    trim(u-.54,zc-1.45,u+.54,zc+1.45,y,h/17+.11,WOOD);
                    if(k%4==1)light(u-.36,y+.4,zc-1.61,u+.36,y+1.19,zc+1.61,WARM);
                }
                if(k%4==2)beam(dx-half-.85,zc-1.55,dx+half+.85,zc+1.55,y+.17,.27,JADE);
            }
            // The narrow mast runs through the sail, not the path.
            post(center,z<0?G-.13:G-.2,z,.55,h+3.69,WOOD);
            trim(center-2.4,z-.68,center+2.4,z+.68,G+h+2.41,.32,BRONZE);
            lantern(center,G+h+2.74,z,1.12,0xFFE399);
        }
        // Bent copper ribs span between the sails and enclose the narrow
        // promenade on the west. Clerestory is open above the central pool.
        for(int i=0;i<16;i++){
            double x=57+i*4.01,u=11.4+5.6*Math.sin(i*.216);
            beam(x,-17.65,x+.62,7.19,u,.59,INK);
            // A continuous pair of gunwales carries every deep rib.
            double t=11.4+5.6*Math.sin((i+1)*.216);
            if(i<15)for(double z:new double[]{-16.39,5.01}){
                double floor=Math.min(t,u);
                beam(x,z-.34,x+4.63,z+.34,floor,Math.abs(t-u)+.61,INK);
            }
            channel(x+.15,-16.2,x+.51,6.22,u,BRONZE);
            if(i<15){
                pane(x,-17.21,x+4.09,-8.96,u+.47,u+.82,0x83AAAF);
                pane(x,3.17,x+4.09,6.81,u+.47,u+.82,0x83AAAF);
            }
        }
        for(int d:SIDES){
            double u=133+d*19.68;
            wall(u-1.28,11.98,u+1.28,52.94,-5.32,-2.35,SLATE);
            for(int j=0;j<2;j++){
                double a=15+j*25;
                shop(u-3.11,a,u+3.11,a+10.9,-2.35,4.18,JADE,WOOD,WARM);
                hip(u,a+5.45,4.92,7.14,4.16,4.3,INK,GOLD);
            }
        }
        // A high port beacon, visible first from the passenger landing.
        for(int i=0;i<4;i++){
            double x=145,z=-17.4,r=7.5-i*1.02,y=G+i*6.37;
            shop(x-r,z-r,x+r,z+r,y,y+5.95,i%2==0?FIRE:WOOD,BRONZE,0xEBBE72);
            beam(x-r-1.34,z-r-1.34,x+r+1.34,z+r+1.34,y+5.94,.46,JADE);
        }
        hip(145,-17.4,6.1,6.1,26.58,6.41,INK,GOLD);
        lantern(145,33.39,-17.4,1.39,WARM);
        for(int j=0;j<5;j++){
            double x=126.8+j*7.49;
            double t=8.57+1.41*Math.sin(j*.91);
            beam(x,-12.82,x+.56,6.55,t,.53,WOOD);
            wall(x,-13.1,x+.56,-12.39,8.44,Math.max(t+.37,8.52),WOOD);
            trim(x-.11,-12.91,x+.66,-12.19,8.21,.38,BRONZE);
            lantern(x+.26,6.82+1.41*Math.sin(j*.91),-2,1.06,WARM);
        }
        wall(124,-13.39,160,-12.25,-6.85,8.71,JADE);
        for(int j=0;j<5;j++){
            double x=123.29+j*7.91;
            if(x>130&&x<138)continue;
            shop(x,5.39,x+5.52,9.58,G,8.67,WOOD,BRONZE,TERN);
        }
        for(int k=0;k<7;k++){
            double x=75.7+6.81*k;
            lampPost(x,-7.36,G,JADE,.96);
            lampPost(x,-15.13,G,INK,.79);
        }
        thread(77,-8.24,110,-8.24,7.37,7,0xF7975A);
        for(double u:new double[]{77,110})post(u,G,-8.24,.16,6.42,INK);
        square(136,0,3.59,G,WOOD,CLOUD);
        b.clear(55.98,-22.79,123,12.67,G-.35,17.5);
        b.clear(123,-12.51,163.4,6.01,G-.36,10.84);
    }
    /** A crescent with the walk in its wall thickness. Every curved bay
     * follows its own floor chord; the lantern well and pool are open. */
    private void moon(){
        deck(55.97,-5.55,65.4,5.7,G,PEARL);
        deck(94.6,-6.05,edge,6.05,G,PEARL);
        mirror(65.4,-13.1,94.6,13.1,G);
        for(int i=0;i<=32;i++){
            double t=Math.PI*i/32,s=Math.sin(t),c=Math.cos(t),y=6.67+15.1*s*s;
            double x=80+19.8*c,z=19.8*s;
            deck(x-3.61,z-3.71,x+3.61,z+3.71,G,i%4==3?SAND:CLOUD);
            double a=80+25.41*c,w=25.41*s,tx=80+15.58*c,tz=15.58*s;
            double d=1.40*Math.abs(s)+.71*Math.abs(c),k=1.40*Math.abs(c)+.71*Math.abs(s);
            if(i>1&&i<31){
                wall(a-d,w-k,a+d,w+k,-6.84,G+.7,SLATE);
            pane(a-d,w-k,a+d,w+k,G+.7,y,i%4==0?JADE:0x67A39F);
            trim(a-d-.2,w-k-.2,a+d+.2,w+k+.2,y-.65,.47,GOLD);}
            double u=2.03*s+5.83*Math.abs(c),v=2.03*Math.abs(c)+5.83*s;
            beam(x-u,z-v,x+u,z+v,y,1.16,JADE);
            trim(x-u-.09,z-v-.09,x+u+.09,z+v+.09,y+.93,.37,BRONZE);
            light(tx-.36,y-.21,tz-.36,tx+.36,y+.03,tz+.36,WARM);
            if(i>1&&i<31)shade(tx-.81,tz-.8,tx+.81,tz+.8,G-.36,G+.93,JADE);
            if(i%4==0){
                lantern(x,y-2.05,z,1.41,WARM);
                if(i>0&&i<32)rest(x+2.54*c,G,z+2.54*s,2.8,TERN);
            }
        }
        // A second, smaller reflected curve peels off toward the lower court.
        for(int i=0;i<17;i++){
            double t=Math.PI*i/16,u=80+18.31*Math.cos(t),v=-15.35*Math.sin(t);
            wall(u-2.33,v-1.92,u+2.33,v+1.92,-6.82,G-.09,ROCK);
            if(i>1&&i<15){
                deck(u-2.27,v-1.92,u+2.27,v+1.92,G,SLATE);
                if(i%3==0)garden(u,v,G,5.48+1.04*Math.sin(i),MOSS);
            }
        }
        coverMoon(80,19.9,22.91);
        // Crescent lantern in the well, seen at eye level through the
        // unglazed side. The cutout is an actual ring, not a paint layer.
        double x0=80, q=1.1;
        for(int j=0;j<28;j++){
            double t=-1+(j+.5)/14.,u=x0+9.82*t,w=9.32*Math.sqrt(1-t*t);
            double gap=8.12*Math.sqrt(Math.max(0,1-Math.pow(t*9.82/8.38,2)));
            double off=Math.min(.9,(w-gap)*.62);
            if(gap<.01)trim(u-.352,q-.37,u+.352,q+.37,G+8.6-w,2*w,BRONZE);
            else{
                light(u-.351,G+8.6-w,q-.42,u+.351,G+8.6-gap+off,q+.42,WARM);
                trim(u-.352,q-.39,u+.352,q+.39,G+8.6+gap+off,w-gap-off,GOLD);
                light(u-.351,G+8.6+gap+off,q-.415,u+.351,G+8.6+gap+off+.12,q+.415,WARM);
            }
        }
        for(double a:new double[]{73.1,86.9}){
            wall(a-1.53,-1.65,a+1.53,3.04,G-.72,4.11,JADE);
            trim(a-1.75,-1.81,a+1.75,3.11,4.1,.36,GOLD);
        }
        for(int i=0;i<7;i++){
            double t=Math.PI*i/6.0,u=80+16.71*Math.cos(t),v=16.71*Math.sin(t);
            if(i>0&&i<6)lampPost(u,v,G,JADE,.97);
        }
        // Open loggia on the dry shore; its lower stair remains clear.
        for(int d:SIDES){
            double u=115.5+d*11;
            shop(u-3.01,-13.18,u+3.01,-5.73,G,8.13,INK,BRONZE,LAKE);
            hip(u,-9.45,5.29,5.79,8.11,4.78,JADE,BRONZE);
            for(int j=0;j<3;j++){
                double z=-17.91-8*j;
                double x=115.5+d*19.43;
                shop(x-2.94,z-4.16,x+2.94,z+4.16,-3.08,4.72,0x644738,BRONZE,0x9CC9BE);
                hip(x,z,4.16,5.29,4.71,3.15,INK,JADE);
            }
        }
        for(int i=0;i<10;i++){
            double x=101+i*3.51,u=7.52+2.15*Math.sin(.36*i);
            beam(x,-5.93,x+3.51,5.96,u,.81,i%3==0?CLOUD:JADE);
            channel(x,-5.93,x+.21,5.96,u,BRONZE);
        }
        b.clear(94.64,-5.98,edge,6,G-.37,10.61);
    }
    private void coverMoon(double x,double z,double y){
        // An oculus and the flared eaves around it. Moonlight actually
        // drops through the square aperture; no painted ceiling texture.
        for(int k=0;k<8;k++){
            double r=9.01-.52*k,t=y+k*.47;
            for(int d:SIDES){
                double a=x+d*(r+2.1)/2;
                beam(a-(r-2.1)/2,z-r,a+(r-2.1)/2,z+r,t,.48,k==0?GOLD:INK);
                double v=z+d*(r+2.1)/2;
                beam(x-2.1,v-(r-2.1)/2,x+2.1,v+(r-2.1)/2,t,.48,k==0?GOLD:INK);
            }
        }
        eye(x,z,y+3.74,3.08,JADE,GOLD);
    }
    /** A scroll unfurls over the real reading rooms. Book bays double as
     * solid walls around the two changes of direction. */
    private void scriptorium(){
        deck(55.96,-18.67,edge,6.02,G,0xD9BC8C);
        deck(56,6.02,80,20.81,G,0xD9BC8C);
        for(int j=0;j<3;j++){
            double x=59.81+j*8.27;
            kettle(x,12.08,G,WOOD);
            rest(x,G,17.14,3.49,JADE);
        }
        for(double[] plan:new double[][]{
                {56.8,-18.34,119.31,-15.92,14},{67,-5.4,80,3.95,15.89},
                {86.91,-11.41,114.81,-5.89,9},{56.48,5.76,61.37,19.95,12.61},
                {76.91,5.82,80.31,19.95,12.61}}){
            double a=plan[0],q=plan[1],u=plan[2],v=plan[3],height=plan[4];
            wall(a,q,u,v,G,height,WOOD);
            for(int k=0;k<(int)(height-G-1);k++){
                double y=G+.19+k;
                trim(a-.17,q-.15,u+.17,v+.15,y,.11,BRONZE);
                double length=u-a>v-q?u-a:v-q;
                int count=Math.max(1,(int)(length/1.27));
                for(int j=0;j<count;j++){
                    double low=j*length/count,top=(j+1)*length/count-.101;
                    int m=switch(Math.floorMod(11*j+7*k+j*k,8)){
                        case 0,1->VELVET;case 2,3->JADE;case 4->SAND;case 5->0xA96546;default->NIGHT;};
                    if(u-a>v-q)trim(a+low,v-.04,a+top,v+.139,y+.12,.72,m);
                    else trim(u-.03,q+low,u+.13,q+top,y+.12,.72,m);
                }
            }
        }
        // Open leaves incline in opposite directions. Their ends roll back,
        // exposing vermilion edges and illuminated paper underneath.
        for(int f=0;f<2;f++)for(int d:SIDES)for(int i=0;i<22;i++){
            double w=(f==0?29.3:21.2)/22,x=(f==0?85.21:106.52)+d*(i+.5)*w;
            double v=f==0?-5.7:14.72,k=i/21.,y=f==0?16.4:13.6;
            double t=y+(d>0?8.1:10.31)*Math.sin(k*2.21);
            if(i>0){
                double prev=y+(d>0?8.1:10.31)*Math.sin((i-1)*2.21/21);
                double sx=x-d*w*.5,depth=f==0?14.95:10.17;
                trim(sx-.117,v-depth,sx+.117,v+depth,Math.min(prev,t)+.24,Math.abs(prev-t)+.43,WOOD);
            }
            double r=f==0?14.95:10.17;
            beam(x-w*.5,v-r,x+w*.5,v+r,t,.77,i%7==0?BRONZE:PEARL);
            trim(x-w*.5,v-r-.25,x+w*.5,v-r+.18,t,.76,CINNABAR);
            trim(x-w*.5,v+r-.18,x+w*.5,v+r+.25,t,.76,CINNABAR);
            if(i%3==0)channel(x-.12,v-r,x+.12,v+r,t,WOOD);
        }
        for(double x:new double[]{62.21,84.16,111.93}){
            beam(x-.52,-18.21,x+.52,6.77,14.78,1.71,WOOD);
            for(double z:new double[]{-12.71,-6.1,2.91})lantern(x,12.61,z,1.32,WARM);
        }
        shop(56,19.86,80.03,24.73,G,12.61,VELVET,WOOD,CLOUD);
        hip(68,13.6,14.11,12.51,12.59,6.61,INK,BRONZE);
        // Side reading room reaches the existing real stair, with a lower
        // clear opening under the suspended east wing.
        shop(82.32,28.66,102.71,34.29,G+4.8,12.66,CINNABAR,WOOD,SAND);
        // Two solid library spines carry the folio ridges and light shafts.
        wall(84.11,-18.27,86.21,-15.85,G,16.88,VELVET);
        wall(105.52,19.08,107.52,22.12,G-.44,14.21,VELVET);
        wall(59.45,-18.24,63.12,-16.04,G,15.28,WOOD);
        wall(110,-18.24,113.8,-16.21,G,15.75,WOOD);
        beam(62,-17.7,112,-16.56,14.16,1.74,WOOD);
        for(int d:SIDES){
            double x=92.05+d*8.84;
            wall(x-.55,30.04,x+.55,33.97,-6.86,G+4.88,WOOD);
        }
        // Thin paper lattices break up the blank rear and give evening light.
        for(int i=0;i<7;i++){
            double x=60.68+8.51*i;
            trim(x-2.67,-18.82,x+2.67,-18.33,G+.91,9.03,VELVET);
            for(int k=0;k<3;k++){
                double s=x-1.51+1.51*k;
                trim(s-.59,-18.96,s+.59,-18.81,G+1.3,8.11,PEARL);
                for(int j=1;j<=4;j++){
                    double t=s+.25*Math.sin(j+k);
                    trim(t-.21,-19.01,t+.23,-18.93,G+1.62+1.5*j,.36,INK);
                }
            }
            lantern(x,11.43,-18.96,.94,WARM);
        }
        beam(61.92,-4.72,112.44,-4.23,14.91,.65,WOOD);
        for(double x:new double[]{64.28,82.41,101.12}){
            post(x,8.91,-4.51,.109,6.17,BRONZE);
            trim(x-.67,-4.72,x+.67,5.61,8.93,.16,WOOD);
            thread(x,-4.33,x,5.24,8.86,3,0xFF9156);
        }
        for(double u:new double[]{97.86,105.4,116.5}){
            wall(u-1.92,18.94,u+1.92,22.84,-7.82,G-.16,ROCK);
            trim(u-2.06,18.86,u+2.06,22.92,G-.16,.18,JADE);
        }
        square(97,0,3.22,G,WOOD,PEARL);
        for(double x:new double[]{88.81,99.37,109.93,120.49})lampPost(x,-4.06,G,WOOD,.97);
        hip(92.51,31.49,11.44,4.72,12.65,4.52,INK,GOLD);
        b.clear(56,-18.61,121.37,6.09,G-.37,23.33);
        b.clear(56,6,80,20.81,G-.37,12.83);
    }
    /** Layered terrace theatre. Arrival crosses the upper arc; the
     * stepped garden has a second, shaded ground-level path underneath. */
    private void terraces(){
        deck(55.98,-8.18,edge,14.32,G,0xC3BC99);
        span(100,71,5,3.45,10,PEARL,JADE);
        for(int i=0;i<7;i++){
            double x=65.8+i*6.88;
            wall(x-1.31,1.61,x+1.31,2.54,-6.56,G-.05,JADE);
            if(i>1&&i<5){
                wall(x-.7,1.61,x+.7,2.29,G,4.39,JADE);
                wall(x-.7,7.72,x+.7,8.39,G,4.39,JADE);
            }
        }
        // One complete, inhabited hillside: stepped rice terraces rise to
        // the observatory. A front cutout looks down onto the lit traverse.
        for(int k=0;k<20;k++){
            double u=(k-9.5)/9.5,x=62+k*3.1,r=1.55,z=10.1+9*u*u;
            for(int j=0;j<4;j++){
                double a=z+j*5.21,y=G+1.88+j*3.56+1.83*(1-u*u);
                wall(x-r,a,x+r,a+5.21,-6.76,y-.55,j%2==0?0x766E52:0x596B56);
                trim(x-r,a-.19,x+r,a+5.22,y-.55,.19,0xC9A468);
                trim(x-r,a-.21,x+r,a+5.24,y-.35,.35,j%2==1?MOSS:0x8A995C);
                if((k+2*j)%4==1)pine(x,y,a+2.24,3.51+(k*j%3),0x35594B,0x618256);
            }
            if(k<18&&k>0){
                double base=9.15-2.63*u*u;
                double v=-8.1-5*u*u;
                if(k<=11){
                    wall(x-r,v-4.83,x+r,v,-6.77,base-.68,0x5D7556);
                    trim(x-r,v-5.07,x+r,v+.31,base-.68,.68,0x9AA562);
                    if(k%3==0)garden(x,v-1.83,base,4.31,MOSS);
                }
                if(k%3==0)lantern(x,10.9+4.11*(1-u*u),3.62,1.33,WARM);
            }
        }
        // Elevated wings arc with the shape of the cliff. The high side is
        // a glazed belvedere; the lower edge is a deep canopy over the path.
        for(int k=0;k<22;k++){
            double u=(k-10.5)/10.5,x=56.1+k*2.81,t=10.74+7.03*(1-u*u),d=3.86*u*u;
            double low=-8.18+d,high=13.62+2.1*d;
            beam(x,low,x+2.81,high,t,.81,k%7==0?0xB39A51:0x275C53);
            trim(x,low-.41,x+2.81,low+.23,t-.41,.54,GOLD);
            trim(x,high-.13,x+2.81,high+.56,t-.37,.53,BRONZE);
            pane(x,high-.36,x+2.81,high,4.81,t,0x719485);
            if(k%2==1)channel(x+1.27,low,x+1.54,high,t,WOOD);
        }
        for(int i=0;i<3;i++){
            double x=70+15.57*i,z=26.09+4.71*Math.abs(i-1),r=i==1?6.41:4.68,y=i==1?15.12:14.32;
            shop(x-r,z-5.61,x+r,z+5.61,y-1.2,y+4.81,WOOD,JADE,0xBBC3A8);
            hip(x,z,r+2.06,7.44,y+4.78,4+1.29*(i==1?1:0),0x254A43,BRONZE);
            if(i==1){
                shop(x-4.23,z-4.32,x+4.23,z+4.32,y+7.33,y+11.74,CINNABAR,GOLD,WARM);
                hip(x,z,6.32,6.45,y+11.7,4.51,INK,GOLD);
            }
        }
        for(double a:new double[]{58.8,111.1}){
            garden(a,-5.01,G,6.48,0x767E41);
            kettle(a,10.33,G,WOOD);
        }
        // The side staircase turns into the original observatory. Preserve
        // all of its landings between z=-22 and z=-37.72.
        shop(71.2,-34,87.5,-16.83,-6.42,6.03,JADE,WOOD,CLOUD);
        hip(79.35,-25.42,10.71,10.44,6.01,7.72,0x2A5048,BRONZE);
        // Lacquer and amber underside visible as the passenger climbs.
        for(double x:new double[]{66.3,77.93,89.12,100.18,111.39}){
            double ceiling=10.61+6.77*(1-Math.pow((x-85.61)/29.63,2));
            trim(x-.26,-7.34,x+.26,14.06,ceiling-.26,.53,BRONZE);
            double tie=10.74+7.03*(1-Math.pow(((x-56.1)/2.81-10.5)/10.5,2));
            trim(x-.31,9.06,x+.31,10.27,Math.min(tie,ceiling)-.16,.67+Math.abs(tie-ceiling),WOOD);
            trim(x-.17,-7.34,x+.17,14.06,ceiling-.47,.29,WOOD);
            thread(x,-5.1,x,12.32,ceiling-.46,4,0xFFB67A);
        }
        for(int j=0;j<5;j++){
            double x=80+j*3;
            for(int d:SIDES){lampPost(x,5+d*3.45,G+4,JADE,.74);}
        }
        // A painted yellow stone sun, nestled into the southern slope.
        for(int k=-9;k<=9;k++){
            double x=85.2+k*.78,s=7.54*Math.sqrt(1-Math.pow(k/9.5,2));
            trim(x-.39,13.15,x+.39,13.57,10.24-s,s*2,0xD88A3A);
            if(k%3==0)light(x-.23,10.3,13.12,x+.23,10.3+s*.74,13.27,0xF9D674);
        }
        b.clear(56.01,-8.18,edge,12.1,G-.40,16.7);
    }
    /** The stone lane bends around three hollowed cliffs. Each face is
     * stratified, with shallow caves of its own; the through-lane remains
     * a real void rather than a tunnel decal or a teleport. */
    private void grotto(){
        deck(55.97,-7.43,edge,23.52,G,0xDCAD83);
        // Width varies independently of the band heights to avoid a pile of
        // identical stone slabs. Insets leave the southern open-air hall.
        cliff(55.83,-17.31,77.38,-4.79,22.39,0);
        cliff(58.79,11.51,80.52,24.66,28.26,1);
        cliff(78.73,-18.42,91.62,-1.31,35.13,2);
        cliff(92.83,-5.89,108.51,8.54,24.57,3);
        cliff(83.4,20.05,119.21,29.78,30.87,4);
        cliff(116.14,10.51,135.37,23.61,22.21,5);
        cliff(107.27,-21.24,121.01,-5.82,19.14,6);
        cliff(138.13,-20.65,152.55,-5.67,26.63,7);
        cliff(140.31,6.31,151.83,19.16,15.83,8);
        arch(true,146.39,.29,G,12.33,10.13,15.41,10.81,0xAD583B,SAND);
        arch(true,100.67,14.26,G,13.21,12.42,22.7,14.14,0xAF5C40,0xF4CE88);
        arch(true,70.1,3.24,G,17.93,14.65,21.57,14.28,0x9A452A,0xCF8550);
        // Thin LED lines are recessed in the rock shelter.
        for(int k=0;k<6;k++){
            double x=63.9+2.25*k;
            for(int d:SIDES)light(x,8.39,3.24+7.79*d,x+.3,10.72,3.24+7.79*d+.24,WARM);
            lantern(94.56+2.39*k,10.7,14.23,1.32,WARM);
        }
        for(double[] tab:new double[][]{{67,3,21.52,7.81},{82,-8,28.14,5.49},{114,23.3,23.6,5.5},{146,1,15.38,5.2}}){
            double x=tab[0],z=tab[1],y=tab[2],r=tab[3];
            shop(x-r,z-r*.7,x+r,z+r*.7,y-.08,y+4.4,WOOD,BRONZE,WARM);
            hip(x,z,r+2,r*.7+1.72,y+4.37,4.19,0x2F4641,GOLD);
        }
        // A high, thin shrine above the two cavities, only where the rock
        // carries it; loggia and lit ledge are visible from the lower street.
        beam(77,18.38,96,22.31,18.05,1.49,WOOD);
        balcony(77,18.43,96,18.81,19.54,CINNABAR);
        for(int k=0;k<4;k++){double x=80.18+4.2*k;lantern(x,16.1,19.12,1.24,WARM);}
        for(double x:new double[]{127.56,134.6})rest(x,G,6.12,4.28,WOOD);
        // The side gallery rises into the red cliff independently.
        cliff(113.82,-46.83,121.72,-23.11,18.31,9);
        cliff(140.49,-45.28,150.53,-19.73,19.8,10);
        // The lower eaves carry the uphill steps from the side gallery.
        for(double z:new double[]{-24.21,-30.11,-36.08})for(int d:SIDES){
            double x=130.9+4.42*d;
            beam(x-.47,z-2.74,x+.47,z+2.69,10.59,.66,WOOD);
            trim(x-.55,z-2.97,x+.55,z+2.97,10.51,.17,GOLD);
        }
        for(int k=0;k<3;k++){
            double x=69.31+30.67*k,z=k==1?14.22:2.68;
            square(x,z,3.35,G,0x874738,0xE4B687);
        }
        for(double x:new double[]{141.5,145.2,149.21}){
            thread(x,-5.9,x,6.31,8.53,5,0xF08D4A);
        }
        // Stairs turn through a lantern court below the high cliff.
        for(int j=0;j<7;j++){
            double x=92.61+2.62*j;
            if(j>0)lampPost(x,9.61,G,0x855042,.94);
            lampPost(x,18.6,G,0x855042,.94);
        }
        b.clear(56.05,-7.29,edge,23.49,G-.39,15.67);
        b.clear(78.72,4.78,95.41,21.04,G-.39,25.61);
    }
    private void cliff(double x,double z,double X,double Z,double total,int id){
        int[] bands={0xA8523A,0x98462D,0xC67246,0x943F2E,0xCA744E,0xD28B5F};
        for(int k=0;k<13;k++){
            double a=1.33*Math.sin(id*2.73+k*.81),r=(k/12.)*(k/12.);
            double u=x+a+1.61*r,v=X-.4*a-2.4*r,s=z+.57*a+.62*r,w=Z+.41*a-.66*r;
            double y=G+total*k/13;
            wall(u,s,v,w,k==0?-6.66:y,y+total/13+.07,bands[Math.floorMod(k*7+id,6)]);
            if(k%3==1){
                trim(u-.29,s-.24,v+.32,w+.39,y+.12,.29,0xE3A46E);
                if(k>5&&k<10)lantern(v+.31,y+.47,(s+w)*.5,.95,WARM);
            }
        }
        int windows=Math.max(1,(int)((Z-z)/4.2));
        for(int i=0;i<windows;i++){
            double mid=z+(Z-z)*(i+.5)/windows;
            wall(X-.23,mid-1.52,X+.59,mid+1.52,G+.71,G+4.96,0x733726);
            pane(X+.59,mid-1.16,X+.61,mid+1.16,G+.99,G+4.48,0x573730);
            trim(X+.59,mid-1.32,X+.93,mid+1.32,G+3.92,.21,BRONZE);
            lantern(X+.84,G+2.02,mid,.89,WARM);
        }
        pine((x+X)*.5,total+G,(z+Z)*.5,3.83+id%3,MOSS,0x749555);
    }
    /** The main approach is a real nine-turn bridge, with only low
     * rails at the shoreline. The three source-water pavilions alternate
     * their frontage; some roofs cover the bridge, not the entire pond. */
    private void lakes(){
        deck(55.93,-16.01,66.06,6.13,G,SAND);
        deck(95.41,-4.16,edge,6.13,G,CLOUD);
        mirror(66.06,-36.83,110.32,-4.16,G-.13);
        mirror(66.06,-4.16,95.41,6.13,G-.13);
        deck(58.82,-36.88,66.06,-16.01,G,SLATE);
        deck(110.32,-36.88,edge,-4.16,G,SLATE);
        // Deck, bronze shoes and short stone hand rails. Gaps at every
        // return are kept wider than the player's half-width.
        for(double[] a:new double[][]{
                {95.51,-14.48,100.49,-3.34},{83.51,-14.48,95.51,-9.52},
                {83.51,-24.48,88.49,-14.48},{68.51,-24.48,83.51,-19.52},
                {68.51,-19.52,73.49,-6.52},{65.88,-11.48,68.51,-6.52}}){
            deck(a[0],a[1],a[2],a[3],G,WOOD);
            double u=(a[0]+a[2])/2,w=(a[1]+a[3])/2;
            wall(u-.74,w-.74,u+.74,w+.74,-4.92,G-.36,SLATE);
            trim(u-.89,w-.89,u+.89,w+.89,G-.89,.36,BRONZE);
        }
        for(double[] a:new double[][]{
                {95.56,-9.55,95.72,-4.13},{100.32,-14.45,100.49,-4.13},
                {88.42,-14.45,100.39,-14.29},{83.54,-9.71,95.65,-9.53},
                {88.28,-24.39,88.45,-14.36},{83.54,-19.56,83.71,-9.61},
                {68.55,-24.46,88.34,-24.28},{73.35,-19.72,83.62,-19.54},
                {68.52,-24.37,68.72,-11.35},{73.28,-19.62,73.47,-6.57},
                {66,-11.47,68.64,-11.29},{66,-6.71,73.36,-6.54}}){
            balcony(a[0],a[1],a[2],a[3],G,0xB88E62);
            for(int i=0;i<4;i++){
                double x=a[0]+(a[2]-a[0])*i/3,z=a[1]+(a[3]-a[1])*i/3;
                post(x,G,z,.18,1.21,WOOD);
                light(x-.13,G+1.21,z-.13,x+.13,G+1.41,z+.13,WARM);
            }
        }
        // A painted gallery at the water's edge: rooms front the turns.
        for(int i=0;i<3;i++){
            double x=66.57+i*17.52,y=G-1,r=6.83+1.94*(i%2);
            shop(x-r,-40.91,x+r,-29.39,y,y+5.64,0x953C31,WOOD,0xFFDD97);
            hip(x,-35.15,r+1.72,7.21,y+5.62,4.15,0x31524D,BRONZE);
            if(i!=1)continue;
            shop(x-5.1,-39.81,x+5.1,-30.48,y+7.3,y+12.9,CINNABAR,GOLD,0xEBC38E);
            hip(x,-35.15,7.44,6.25,y+12.86,4.41,INK,GOLD);
            lantern(x,y+17.83,-35.15,1.21,WARM);
        }
        for(int i=0;i<3;i++){
            double cx=119.42,cz=-10.42-10.36*i,y=G+4.33*i;
            shop(cx-6.22,cz-4.26,cx+6.22,cz+4.26,G-.34,y+5.68,JADE,WOOD,WARM);
            hip(cx,cz,7.79,5.86,y+5.66,4.83,0x263C45,BRONZE);
            garden(110.91,cz,G,4.58,MOSS);
        }
        for(double[] q:new double[][]{{71,-22},{98,-12}}){
            double x=q[0],z=q[1];
            for(int d:SIDES)for(int f:SIDES){
                double u=x+2.28*d,v=z+2.28*f;
                post(u,G,v,.16,4.71,WOOD);
                trim(u-.38,v-.38,u+.38,v+.38,5.37,.53,BRONZE);
            }
            hip(x,z,4.57,4.58,5.78,3.18,INK,GOLD);
            lantern(x,4.31,z,.88,WARM);
        }
        // A long asymmetric reflection wall behind the towerlet.
        deck(66.08,5.86,95.42,10.54,G,CLOUD);
        wall(66.08,9.63,86.37,10.54,-6.1,7.56,PEARL);
        hip(76.2,10.09,11.33,1.74,7.52,1.34,INK,WOOD);
        for(int i=0;i<4;i++){
            double u=68.51+4.9*i;
            pane(u-1.68,9.52,u+1.68,9.63,G+.58,6.62,i%2==0?JADE:TERN);
            lantern(u,5.38,8.92,.86,WARM);
        }
        deck(56.15,6.01,65.99,18.11,G,SLATE);
        shop(56.3,11.4,64.82,17.89,G,9.93,WOOD,GOLD,CLOUD);
        hip(60.59,14.65,5.94,4.78,9.92,5.27,JADE,GOLD);
        for(double x:new double[]{88.8,116.05}){
            beam(x-.32,37.23,x+.32,49.53,2.04,.56,WOOD);
            trim(x-.49,37.17,x+.49,49.63,1.87,.17,BRONZE);
            lantern(x,.62,38.28,.93,WARM);
        }
        // Step-perched, brass-tipped observatory at the far shore.
        for(int j=0;j<3;j++){
            double r=5.83-.97*j,top=6.62*j;
            shop(61.38-r,-32.27-r,61.38+r,-32.27+r,top,top+5.71,CINNABAR,WOOD,WARM);
            hip(61.38,-32.27,r+2.14,r+1.71,top+5.66,j==2?4.61:3.13,JADE,GOLD);
        }
        for(int i=0;i<5;i++)lampPost(106.82+i*3.47,5.01,G,0x43746B,.91);
        b.clear(66.05,-36.81,110.34,6.14,G-.89,G+6.92);
        b.clear(56,-16.11,66.12,6.1,G-.39,6);
    }
    /** The grid is a place to wander. Cross streets run amid a field of
     * black and ivory bowls, with a second group of rooms one level up. */
    private void go(){
        deck(55.97,-29.92,edge,6.18,G,0xCA945F);
        deck(56,6.18,102.3,24.96,G,0xCFA265);
        deck(102.3,6.18,126.77,12.03,G,0xCFA265);
        for(int i=0;i<13;i++){
            double x=56+8*i;
            b.box(x-.042,G+.009,-29.89,x+.042,G+.018,x<102?24.86:6.15,INK,false,MARKING);
        }
        for(int i=0;i<7;i++){
            double z=-22+8*i;
            b.box(56,G+.011,z-.044,z>6.14?102.29:159,G+.021,z+.044,INK,false,MARKING);
        }
        // Open bottom corners allow a new view of the board at each turn.
        for(int i=0;i<11;i++){
            double[] q=new double[][]{{64,-17},{80,-16},{96,-22},{111,-5.7},{128,-14},
                    {144,-14},{80,7.9},{64,16},{94,15},{114,7.73},{144,9.4}}[i];
            double x=q[0],z=q[1],r=i==1||i==5||i==8?7.1:5.42;
            boolean black=i==0||i==2||i==3||i==6||i==7||i==10;
            int w=black?0x24373B:0xF4DFBA,band=black?BRONZE:0x885038;
            double y=G+4.86+(i*7%5)*2.04;
            shop(x-r+.39,z-r+.39,x+r-.39,z+r-.39,G-.1,y,w,band,black?0xE9BA76:0x458080);
            beam(x-r-.17,z-r-.17,x+r+.17,z+r+.17,y,.44,band);
            for(int j=0;j<7;j++){
                double k=(j+.62)/7;
                medal(x,z,y+.42+j*.39,(r+.44)*Math.sqrt(1-k*k),.4,w);
            }
            if(i==1||i==8)eye(x,z,y+.08,r,JADE,BRONZE);
            wall(x-r+.71,z-r+.71,x+r-.71,z+r-.71,-6.97,G-.05,0x777067);
        }
        // Two inclined beams carry a thin checkerboard screen above the
        // largest central courtyard. Walls at the ends carry the load.
        for(int i=0;i<9;i++){
            double x=66+i*6.39,y=11.51+1.03*Math.sin(i*.73);
            for(int j=0;j<5;j++){
                double z=-16+j*5.77;
                if((i==3||i==4)&&(j==1||j==2||j==3))continue;
                if((i+j)%2==1)pane(x,z,x+6.39,z+5.77,y,y+.39,0x578284);
                else beam(x,z,x+6.39,z+5.77,y,.53,0xE8D7B7);
                trim(x-.07,z,x+.07,z+5.77,y-.29,.42,0x62452E);
                trim(x,z-.07,x+6.39,z+.07,y-.29,.42,0x62452E);
                if((i+j)%4==0)lantern(x+.24,y-1.43,z+.26,.83,WARM);
            }
        }
        // Pair of open tea tables outside the turning path.
        for(double x:new double[]{72.3,88.1,104.11,120.37,136.23}){
            kettle(x,-23.49,G,WOOD);
            for(int k=0;k<6;k++){
                double a=x-.38+.15*k,v=-23.44+.32*Math.sin(k*2.3);
                solid(a-.061,G+.73,v-.061,a+.061,G+.79,v+.061,k%2==0?INK:RICE,FURNITURE);
            }
        }
        for(int i=0;i<5;i++){
            double x=67+i*19.34-(i==2?5.2:0);
            garden(x,-28.13,G,4.9+i%3,0x5F714B);
            rest(x+3.22,G,-27.01,3.71,JADE);
        }
        // The four remote tea houses are cantilevered over the
        // checkerboard rim. Tie each roof into its pier and landing.
        for(double x:new double[]{108.7,142.64})for(double z:new double[]{20.01,41.33}){
            wall(x-7.36,z-3.67,x-6.64,z+4.26,-7.93,8.91,0x774C37);
            beam(x-7.51,z-4.44,x+7.02,z-3.68,7.91,1.42,WOOD);
            beam(x-7.51,z+4.08,x+7.02,z+4.96,7.91,1.42,WOOD);
            beam(x-7.5,z-4.45,x-6.83,z+4.96,8.52,1.06,WOOD);
            for(int d:SIDES)wall(x-5.93,z+3.16*d-.21,x+5.89,z+3.16*d+.21,3.78,4.15,WOOD);
        }
        // Inset pebble islands mark star points of the board.
        for(double x:new double[]{108.7,142.64}){
            wall(x-1.85,21.23,x+1.85,42.39,-6.91,3.68,0x8C614E);
            beam(x-2.59,20.74,x+2.59,42.82,3.66,.55,JADE);
        }
        for(double[] a:new double[][]{{128,1},{96,-6},{112,-14},{80,-6},{72,2}}){
            double x=a[0],z=a[1];
            square(x,z,1.87,G,0x5F4031,0xECC888);
        }
        for(double x:new double[]{63,72,81,90,99,108,117})lampPost(x,-10.58,G,INK,.91);
        b.clear(56,-29.92,edge,6.17,G-.4,13.12);
        b.clear(56,6.17,102.3,24.95,G-.4,10.51);
    }
    /** The street and its open-front opera houses extend beneath the
     * station approach. Both runs of the high bridge are physically stepped. */
    private void sky(){
        deck(55.98,-25.51,edge,6.14,G,0xD4BE9F);
        deck(56,6.14,102.97,23.82,G,SAND);
        deck(103,6.14,148.95,19.43,G,SAND);
        deck(164.99,6.14,edge,24.31,G,SAND);
        span(139,71,-7,3.36,16,0xD9C8AE,0x783333);
        // Stair cheeks ground the bridge; the open space between the
        // arches and the underside is a complete second street at G.
        for(int d:SIDES){
            double z=-7+d*3.23;
            for(double x:new double[]{82.52,103.81,127.48})
                wall(x-2.34,z-.42,x+2.34,z+.42,G,7.12,0x724536);
            for(double x:new double[]{92.87,115.6})
                arch(false,x,z,G,18.94,4.64,6.96,.81,0x895440,BRONZE);
        }
        // Staggered lantern towers. Their inner corners cantilever over
        // either side of the pedestrian route but never fill the high street.
        for(double[] q:new double[][]{{65.8,-19,7.23,3},{88.61,6.83,10.3,5},{108.72,-20.13,11.32,6},
                {132.33,9.36,8.84,4},{157.42,-17.33,11.3,4},{177.3,12.93,9.3,5},
                {77.42,16.52,6.63,2},{104.7,9.58,6.19,2},{179.34,-16.63,7.69,2}}){
            int floors=(int)q[3];double x=q[0],z=q[1],r=q[2];
            double a=r,k=r*.68,cap=G;
            for(int i=0;i<floors;i++){
                int skin=i%2==0?0x763236:0x365961;
                shop(x-a,z-k,x+a,z+k,cap-.11,cap+4.68,skin,0xB28753,i%2==0?0xF5D190:0x83A4A4);
                for(int side:SIDES){
                    double u=x+side*(a+.04);
                    for(int sign:SIDES){
                        double v=z+sign*k;
                        trim(u-.22,v-.22,u+.22,v+.22,cap,.41,BRONZE);
                        light(u-.12,cap+.45,v-.12,u+.12,cap+4.51,v+.12,WARM);
                    }
                }
                beam(x-a-1.01,z-k-1.03,x+a+1.01,z+k+1.03,cap+4.68,.47,INK);
                trim(x-a-1.11,z-k-1.11,x+a+1.11,z+k+1.11,cap+5.07,.19,GOLD);
                cap+=5.25;
                a*=.921;k*=.967;
                x+=.39;z+=.46*Math.signum(z);
            }
            hip(x,z,a+2.92,k+2.23,cap-.1,4.67,0x243443,BRONZE);
            if(floors>4){
                shop(x-a*.51,z-k*.57,x+a*.51,z+k*.57,cap+1.97,cap+7.29,VELVET,WOOD,WARM);
                hip(x,z,a*.51+1.32,k*.57+1.41,cap+7.28,3.43,INK,GOLD);
                lantern(x,cap+11.09,z,1.14,WARM);
            }
        }
        for(int i=0;i<5;i++){
            double x=78.7+13.43*i,y=14.05+4.01*Math.sin(i*.91);
            beam(x-1.43,-18.81,x+1.43,6.91,y,.72,WOOD);
            trim(x-1.46,-18.92,x+1.46,6.98,y+.65,.46,GOLD);
            for(int k=0;k<5;k++){
                double z=-13.1+3.05*k;
                lantern(x,y-2.45,z,1.31,k%2==1?0xFFD07A:0xFF9958);
                post(x,y-.94,z,.08,.94,WOOD);
            }
        }
        // A branch already climbs behind the southern end. The side stage
        // joins it visually, but does not connect street and paid hall.
        for(double x:new double[]{62.1,92.01,124.9,145.35,164.78}){
            rest(x,G,-12.92,3.73,WOOD);
        }
        for(int k=0;k<8;k++){
            double x=84.72+5.68*k;
            lampPost(x,-10.36,G+6.4,WOOD,.92);
            lampPost(x,-3.64,G+6.4,WOOD,.92);
        }
        square(145,0,3.12,G,BRONZE,0x814132);
        b.clear(56,-25.11,edge,6.08,G-.37,16.03);
    }
}
