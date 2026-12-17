package rail380.app;

import rail380.app.LocalStation.Builder;
import rail380.app.LocalStation.Part;
import rail380.app.LocalStation.Point;
import rail380.app.LocalStation.Walk;
import java.util.ArrayList;
import java.util.List;

/** The working exchange hall is a designed building in each district, not the
 * common ticket geometry wearing another facade. The four route thresholds,
 * security positions and ticket desks remain interoperable. */
final class AtelierStation {
    private record Palette(int tile, int crest, int timber, int plaster, int stone, int glow) {}
    private static final Palette MIST=new Palette(0x415955,0x698C82,0x765142,0xD5D0BD,0xA0A499,0xF1C884);
    private static final Palette LAKE=new Palette(0x31565D,0x4B878B,0x715445,0xD8E2D6,0x90A5A0,0xEAD59E);
    private static final Palette BRICK=new Palette(0x49424C,0x6D606D,0x843D35,0xDDCEC4,0xAA8F82,0xF4C383);
    private static final Palette JADE=new Palette(0x424C48,0x657662,0x935642,0xE0D7C0,0xA39A89,0xEECF94);
    private static final Palette INK=new Palette(0x383D46,0x656D76,0x674550,0xE1DED7,0x9B9593,0xF1D9A9);
    private static final Palette GOLDEN=new Palette(0x4B514D,0x827852,0x9A483C,0xE0C49C,0xB5A296,0xFFCF80);

    /** Access sill is integrated into the original flight. Different districts
     * take a branch at a specific height and side: lower wharfs vs high plazas. */
    record Terrace(int tread,int side,double projection,double span,int program) {}
    static Terrace terrace(int st){
        return switch(st+1){
            case 2 -> new Terrace(5,1,13.4,6.3,1);
            case 3 -> new Terrace(10,-1,14.8,6.8,3);
            case 4 -> new Terrace(7,1,13.6,8.1,2);
            case 5 -> new Terrace(13,-1,12.5,5.3,0);
            case 6 -> new Terrace(15,1,21.8,8.4,0);
            case 7 -> new Terrace(3,-1,19.5,7.7,1);
            case 8 -> new Terrace(8,1,15.3,5.1,3);
            case 9 -> new Terrace(6,-1,16.4,7.5,2);
            case 10 -> new Terrace(12,-1,15.5,6.3,2);
            case 11 -> new Terrace(15,1,16.8,8.1,3);
            case 13 -> new Terrace(13,1,22.4,8.3,0);
            case 14 -> new Terrace(16,-1,19.9,7.2,0);
            case 15 -> new Terrace(5,1,15.2,6.6,3);
            case 16 -> new Terrace(7,1,22.6,9.3,2);
            case 17 -> new Terrace(10,-1,14.8,7.9,1);
            case 18 -> new Terrace(4,-1,18.6,6.7,1);
            case 19 -> new Terrace(11,1,19.2,7.1,2);
            case 20 -> new Terrace(14,1,21.7,8.4,0);
            case 21 -> new Terrace(6,-1,18.0,6.4,3);
            case 22 -> new Terrace(9,-1,23.3,8.6,2);
            default -> throw new AssertionError(st);
        };
    }
    static void streetTerrace(Builder b,Terrace t,List<Point> access,int treads){
        new AtelierStation(b).street(t,access,treads);
    }
    private void street(Terrace t,List<Point> access,int treads){
        int k=t.tread()+1, side=t.side();
        double y=1.11-8.11*(k+1)/treads;
        double center=b.edge+k*.6+.30,u=b.edge+t.tread()*.6,v=u+1.80;
        double start=side*7.05,end=side*t.projection();
        double z=Math.min(start,end),Z=Math.max(start,end);
        // Short running board joins the rail cutout to a deeper independent
        // terrace. Its edge runs parallel to the approach flight.
        double a=center-t.span()*.53,c=center+t.span()*.47;
        double join=side*9.7, inner=side*9.65;
        double s0=Math.min(start,join),s1=Math.max(start,join);
        box(u,y-.34,s0,v,y,s1,p.stone,Part.WALKABLE);
        b.clear(u-.12,s0-.12,v+.12,s1+.12,y-.36,y+2.62);
        double f=Math.min(inner,end),g=Math.max(inner,end);
        box(a,y-.35,f,c,y,g,p.stone,Part.WALKABLE);
        b.clear(a-.16,f-.16,c+.16,g+.16,y-.36,y+2.76);
        // The visible lower edge is a bonded plinth; it cannot destabilize
        // the railway or the original approach treads.
        box(a+.09,-7.07,f+.12,c-.09,y-.34,g-.12,p.stone,Part.WALL);
        box(a-.08,y-.63,f-.08,c+.09,y-.36,g+.09,p.plaster,Part.WALL);
        for(double j:new double[]{a+.135,c-.135})
            box(j-.14,y, f+.12,j+.14,y+.86,g-.12,p.timber,Part.RAILING);
        box(a+.13,y,end-.11,c-.13,y+.85,end+.11,p.timber,Part.RAILING);
        if(t.program()==0){
            double outer=side*(t.projection()-.2);
            box(a+.42,y-.075,Math.min(end,outer),c-.44,y+.10,Math.max(end,outer),p.crest,Part.LANDSCAPE);
        }else if(t.program()==1){
            for(double j:new double[]{a+.46,c-.48}){
                double q=side*(t.projection()-1.36);
                box(j-.27,y,q-.61,j+.27,y+.47,q+.61,p.tile,Part.LANDSCAPE);
                box(j-.23,y+.46,q-.51,j+.21,y+.94,q+.50,p.crest,Part.LANDSCAPE);
            }
        }else if(t.program()==2){
            double q=side*(t.projection()-1.65);
            for(double j:new double[]{a+.46,c-.47}){
                box(j-.12,y,q-.12,j+.12,y+1.42,q+.12,p.timber,Part.FURNITURE);
                box(j-.24,y+1.25,q-.22,j+.24,y+1.54,q+.22,p.glow,Part.LIGHT);
            }
        }else{
            double q=side*(t.projection()-1.50);
            box(a+.33,y,q-.31,center-1.05,y+.45,q+.31,p.timber,Part.FURNITURE);
            box(center+1.06,y,q-.31,c-.34,y+.45,q+.31,p.timber,Part.FURNITURE);
        }
        var path=new ArrayList<Point>();
        // From the street to the actual chosen level. Equal-height z branch
        // then all the way to the usable pause point, not just a waypoint above it.
        for(Point point:access){
            path.add(point);
            if(Math.abs(point.x()-center)<.025)break;
        }
        path.add(new Point(center,y,side*(t.projection()-1.30)));
        b.walks.put(Walk.STREET_TERRACE,List.copyOf(path));
    }
    private final Builder b;
    private final double F,H,W,V;
    private final Palette p;
    private AtelierStation(Builder b){
        this.b=b; F=b.front; H=b.roofY; W=b.half; V=F-8.6;
        p=switch(b.index+1){
            case 2,8,11,21->MIST;
            case 6,13,14,20->LAKE;
            case 4,10,15,19->BRICK;
            case 3,7,17,18->JADE;
            case 5,9->INK;
            default->GOLDEN;
        };
    }
    static void build(Builder b){new AtelierStation(b).build();}
    private void box(double a,double y,double z,double c,double Y,double Z,int color,Part t){
        if(c>a+.001&&Y>y+.001&&Z>z+.001)b.box(a,y,z,c,Y,Z,color,true,t);
    }
    private void shade(double a,double y,double z,double c,double Y,double Z,int color){
        box(a,y,z,c,Y,Z,color,Part.EAVE);
    }
    private void mark(double a,double z,double c,double Z,int color){
        if(c>a+.001&&Z>z+.001)b.box(a,1.111,z,c,1.125,Z,color,false,Part.MARKING);
    }
    private void orientation(boolean alongX,double a,double c,double n,double N,double lo,double hi,int color,Part part){
        if(alongX)box(a,lo,n,c,hi,N,color,part); else box(n,lo,a,N,hi,c,color,part);
    }
    /** Curve on the short axis, hip up to the ridge, then lift the four
     * ends. No full-height columns are used in the public floor volume. */
    private double roof(double ax,double cx,double az,double cz,double e,double rise,boolean alongX,double hip,double flip){
        double u=alongX?ax:az,v=alongX?cx:cz,a=alongX?az:ax,c=alongX?cz:cx;
        double d=(c-a)*.5,m=(a+c)*.5;
        hip=Math.min((v-u)*.25,hip);
        // Rather than a hidden flat plate closing off the hall, the
        // stepped tile slopes are also its visible ceiling.
        int steps=d<2.5?4:d<4.1?5:11;
        for(int i=0;i<steps;i++){
            double t=i/(double)steps,n=(i+1)/(double)steps;
            double lo=e+rise*(.22*t+.78*t*t),hi=e+rise*(.22*n+.78*n*n)+.105;
            double s=hip*t,j=hip*n;
            orientation(alongX,u+s,v-s,a+d*t,a+d*n+.018,lo,hi,p.tile,Part.ROOF);
            orientation(alongX,u+s,v-s,c-d*n-.018,c-d*t,lo,hi,p.tile,Part.ROOF);
            if(hip>.04){
                orientation(alongX,u+s,u+j+.018,a+d*n-.022,c-d*n+.022,lo,hi,p.tile,Part.ROOF);
                orientation(alongX,v-j-.018,v-s,a+d*n-.022,c-d*n+.022,lo,hi,p.tile,Part.ROOF);
            }
        }
        orientation(alongX,u+hip-.20,v-hip+.20,m-.16,m+.16,e+rise-.02,e+rise+.24,p.crest,Part.EAVE);
        for(double side:new double[]{a,c}){
            orientation(alongX,u,v,side-.18,side+.18,e-.16,e+.065,p.timber,Part.EAVE);
            orientation(alongX,u+.03,v-.03,side-.23,side+.23,e+.057,e+.168,p.crest,Part.EAVE);
            for(int s:new int[]{-1,1}){
                double k=s<0?u:v;
                int ends=d<4.1?3:5;
                for(int i=0;i<ends;i++){
                    double t=i/(double)ends,n=(i+1)/(double)ends;
                    double q=k+s*t*1.25,j=k+s*n*1.25;
                    orientation(alongX,Math.min(q,j)-.068,Math.max(q,j)+.068,side-.26,side+.26,
                                e+flip*t*t,e+flip*n*n+.19,p.crest,Part.EAVE);
                }
            }
        }
        double lx=alongX?1.34:.34,lz=alongX?.34:1.34;
        b.clear(ax-lx,az-lz,cx+lx,cz+lz,e-.20,e+Math.max(rise+.39,flip+.29));
        return e+rise;
    }
    private void hip(double x,double X,double z,double Z,double e,double r,boolean horizontal){
        roof(x,X,z,Z,e,r,horizontal,Math.min((horizontal?X-x:Z-z)*.21,5.6),.60);
    }
    private void gable(double x,double X,double z,double Z,double e,double r,boolean horizontal){
        roof(x,X,z,Z,e,r,horizontal,0,.34);
    }
    private void glazed(double x,double X,double z,double Z,double y,double hi,boolean alongX,int bays){
        // Structural panels with quiet broad glazing, never columns in the hall.
        double a=alongX?x:z,c=alongX?X:Z,v=alongX?z:x,V=alongX?Z:X;
        if(c-a<.6 || hi-y<.4)return;
        orientation(alongX,a,c,v,V,y,hi,p.stone,Part.GLASS);
        for(int k=0;k<=bays;k++){
            double q=a+(c-a)*k/bays;
            orientation(alongX,q-.065,q+.065,v-.095,V+.095,y,hi,p.timber,Part.EAVE);
        }
        for(double z0:new double[]{y,hi})orientation(alongX,a-.05,c+.05,v-.08,V+.08,z0-.076,z0+.076,p.crest,Part.EAVE);
    }
    private void belt(double x,double X,double z,double Z,double lo,double hi,int n){
        glazed(x,X,z,z+.1,lo,hi,true,n);glazed(x,X,Z-.1,Z,lo,hi,true,n);
        glazed(x,x+.1,z,Z,lo,hi,false,n);glazed(X-.1,X,z,Z,lo,hi,false,n);
        b.clear(x-.16,z-.16,X+.16,Z+.16,lo-.15,hi+.17);
    }
    private void glow(double x,double z,double y,double size){
        shade(x-.056,y+.55,z-.055,x+.055,y+1.25,z+.055,p.timber);
        if(size<.01)return;
        box(x-size,y,z-size,x+size,y+.59,z+size,p.glow,Part.LIGHT);
        shade(x-size-.11,y+.55,z-size-.11,x+size+.11,y+.67,z+size+.11,p.crest);
    }
    private void shaft(double x,double z,double y,double width){
        double w=width*.5;
        box(x-w-.17,1.11,z-w-.17,x+w+.17,1.65,z+w+.17,p.stone,Part.WALL);
        box(x-w,1.64,z-w,x+w,y,z+w,p.timber,Part.WALL);
        shade(x-w-.38,y-.35,z-w-.42,x+w+.38,y+.16,z+w+.42,p.crest);
    }
    private void beam(double x,double near,double far,double y,double depth){
        if(x>=12.40&&x<=16.82&&y<10.91)x=17.65; // preserve raised crossover stair/catwalk
        shade(x-depth,y-.36,near,x+depth,y+.08,far,p.timber);
        shade(x-depth*.83,y+.05,near,x+depth*.83,y+.21,far,p.crest);
    }
    private void cross(double x,double X,double z,double y){
        shade(x,y-.39,z-.24,X,y+.11,z+.24,p.timber);
        shade(x+.03,y+.06,z-.31,X-.03,y+.17,z+.31,p.crest);
    }
    private void solidEnd(double x,double z,double Z,double y,double rise){
        for(int k=0;k<7;k++){
            double a=k/7.,c=(k+1)/7.,d=(Z-z)*a*.39;
            box(x-.29,y+rise*a,z+d,x+.29,y+rise*c,Z-d,p.plaster,Part.WALL);
            shade(x-.36,y+rise*c-.035,z+d-.08,x+.36,y+rise*c+.07,Z-d+.08,p.crest);
        }
    }
    /** Free 8.2 m front-door throat plus physically separate exit at z≈-11.
     * Masses outside that envelope are real wings with furniture, not backdrops. */
    private void entrance(double x,double X,double z,double Z,double e,double r,int kind){
        double mid=(z+Z)*.5;
        if(kind==0){
            roof(x-.63,X+.63,z-.51,Z+.51,e,r,false,3.2,.66);
            for(double s:new double[]{z+.68,Z-.68})shaft(X-.82,s,e-.56,.65);
            beam(X-1.02,z+.10,Z-.10,e-.22,.31);
        }else if(kind==1){
            gable(x-.47,X+.48,z-.55,Z+.55,e,r,true);
            for(double s:new double[]{z+.48,Z-.48}){
                box(x,1.11,s-.12,X,e+.06,s+.12,p.plaster,Part.WALL);
                shade(x-.14,e-.1,s-.20,X+.12,e+.17,s+.20,p.crest);
            }
        }else if(kind==2){
            hip(x-.60,X+.60,z-.56,Z+.59,e,r,false);
            belt(x+1.3,X-1.25,z+2.6,Z-2.6,e+r*.44,e+r*.44+1.02,3);
            hip(x+1.01,X-.98,z+2.34,Z-2.34,e+r*.44+.99,r*.61,false);
            for(double v:new double[]{z+.82,Z-.82})shaft(X-.87,v,e-.46,.81);
        }else{
            for(double t:new double[]{z+.50,Z-.50})shaft(X-1.17,t,e-.44,.78);
            cross(x,X,z+.53,e-.25);cross(x,X,Z-.53,e-.25);
            for(int i=0;i<6;i++){
                double z0=z+(Z-z)*i/6.0;
                double z1=z+(Z-z)*(i+1)/6.0;
                box(x-.44,e+i*.214,z0,X+.42,e+i*.214+.34,z1,p.tile,Part.ROOF);
                shade(x-.51,e+i*.214+.34,z0,X+.51,e+i*.214+.41,z0+.105,p.crest);
            }
        }
        if(X-x>4 && Z-z>5.5)glow(X-1.53,mid,e-2.0,.32);
        b.clear(x-.76,z-.72,X+.77,Z+.74,.75,e+r+2.85);
    }
    private void bench(double x,double z,boolean reflected){
        if(b.spatial&&x>23&&x<32&&z>13.7&&z<20.2)return;
        b.bench(x,z,reflected?-1:1);
        box(x-.64,1.11,z-1.09,x-.40,1.28,z+1.09,p.stone,Part.FURNITURE);
    }
    private void upperBand(double x,double X,double z,double Z,double y,int n){
        belt(x,X,z,Z,y,y+1.92,n);
    }
    private record Canopy(int mode,double e,double half,double rise,double skew) {}
    private static Canopy canopy(int st){
        return switch(st){
            case 2->new Canopy(2,5.45,20,1.48,2);
            case 3->new Canopy(1,5.30,20,.88,3);
            case 4->new Canopy(0,5.78,22,1.56,0);
            case 5->new Canopy(3,5.33,18,.71,2);
            case 6->new Canopy(0,5.32,22,1.14,1);
            case 7->new Canopy(2,5.63,22,1.63,4);
            case 8->new Canopy(3,5.36,19,.88,3);
            case 9->new Canopy(1,5.66,20,1.43,3);
            case 10->new Canopy(2,5.54,19,1.22,2);
            case 11->new Canopy(0,5.20,23,.82,0);
            case 13->new Canopy(1,5.62,21,1.31,3);
            case 14->new Canopy(3,5.42,21,1.04,1);
            case 15->new Canopy(0,5.51,21,1.12,0);
            case 16->new Canopy(2,5.91,22,1.96,2);
            case 17->new Canopy(1,5.35,18,1.14,4);
            case 18->new Canopy(3,5.75,22,1.32,1);
            case 19->new Canopy(2,5.82,21,1.73,4);
            case 20->new Canopy(0,5.42,21,1.0,0);
            case 21->new Canopy(3,5.45,21,1.12,4);
            case 22->new Canopy(1,5.84,22,1.63,3);
            default->throw new AssertionError(st);
        };
    }
    static void platformCanopies(Builder b,int platform,int dir){
        if(platform==0||platform==1)new AtelierStation(b).platformCanopies(platform==0,dir);
    }
    private void platformCanopies(boolean front,int dir){
        double a=front?2.60:-23.75,c=front?9.05:-17.67;
        Canopy f=canopy(b.index+1);
        for(int k:new int[]{-1,1}){
            double center=k*(61+f.skew()),lo=center-f.half(),hi=center+f.half();
            double height=f.e()+doubleLane(front,k)*.13;
            if(f.mode()==0){
                roof(a,c,lo,hi,height,f.rise(),false,3.65,.45);
            }else if(f.mode()==1){
                gable(a,c,lo,center+1.1,height,f.rise(),false);
                hip(a,c,center-1.34,hi,height+.54,f.rise()*.81,false);
            }else if(f.mode()==2){
                roof(a,c,lo,hi,height,f.rise(),false,2.45,.54);
                roof(a+.94,c-.91,center-f.half()*.45,center+f.half()*.45,
                     height+.67,f.rise()*.78,false,1.19,.41);
            }else{
                for(int i=0;i<4;i++){
                    double A=a+(c-a)*i*.25,C=a+(c-a)*(i+1)*.25;
                    double h=height+i*f.rise()*.245;
                    box(A,h,lo,C+.021,h+.17,hi,p.tile,Part.ROOF);
                    shade(A-.03,h+.10,lo-.14,C+.05,h+.23,lo+.16,p.crest);
                    shade(A-.03,h+.10,hi-.16,C+.05,h+.23,hi+.14,p.crest);
                }
                b.clear(a-.10,lo-.25,c+.12,hi+.25,height-.21,height+f.rise()+.29);
            }
            double px=front?8.29:-23.16;
            for(double q:new double[]{center-f.half()*.69,center,center+f.half()*.69}){
                shaft(px,q,height-.31,f.mode()==3?.60:.36);
                shade(a+.20,height-.44,q-.20,c-.22,height+.061,q+.20,p.timber);
                // Each roof course must seat on its bent. The shallow gable,
                // raised inner roof and stepped sawtooth have different datums.
                if(f.mode()==3)for(int j=1;j<4;j++){
                    double x=a+(c-a)*(j+.5)/4;
                    shade(x-.23,height-.01,q-.19,x+.23,height+.085+j*f.rise()*.245,q+.19,p.timber);
                }
                else if(f.mode()==1&&q>=center)
                    shade(a+.19,height-.11,q-.21,c-.22,height+.61,q+.21,p.timber);
                else if(f.mode()==2&&q==center)
                    shade(a+.97,height-.09,q-.21,c-.99,height+.72,q+.21,p.timber);
                glow(px-dir*1.29,q,height-1.05,.18);
            }
            b.bench(front?8.11:-22.78,center+5.9,dir);
        }
    }
    private int doubleLane(boolean front,int end){return front?(end<0?1:0):(end>0?1:0);}

    private void railZone(boolean raised){
        // The rail-side wall, facilities, and exact security logic are supplied
        // by the route. Treatment remains at the *station* side of the envelope.
        int bands=raised?4:3;
        for(int i=0;i<bands;i++){
            double q=-W+3.0+(2*W-6.0)*i/(bands-1);
            glow(12.7,q,6.26+(i%2)*.11,(raised?.42:.31));
        }
    }
    private record Face(int north,int south,int bays,double raised,double light,int furniture){}
    private static Face face(int st){
        return switch(st){
            case 2 -> new Face(4,0,3,.15,.20,1);
            case 3 -> new Face(1,3,4,.38,.55,2);
            case 4 -> new Face(2,2,3,.17,1.38,3);
            case 5 -> new Face(4,2,2,.25,-.15,1);
            case 6 -> new Face(0,5,3,.51,.69,4);
            case 7 -> new Face(3,0,2,.52,1.80,0);
            case 8 -> new Face(0,0,4,.10,.05,2);
            case 9 -> new Face(2,4,3,.22,.58,3);
            case 10 -> new Face(2,1,2,.45,.40,1);
            case 11 -> new Face(0,0,2,.14,-.22,4);
            case 13 -> new Face(0,5,2,.58,.99,4);
            case 14 -> new Face(5,4,3,.37,.48,1);
            case 15 -> new Face(1,1,4,.34,-.05,2);
            case 16 -> new Face(3,3,2,.52,1.12,3);
            case 17 -> new Face(4,5,3,.26,.44,2);
            case 18 -> new Face(2,2,2,.92,.92,1);
            case 19 -> new Face(2,4,4,.82,1.36,3);
            case 20 -> new Face(5,0,3,.22,.52,4);
            case 21 -> new Face(4,3,4,.44,.31,0);
            case 22 -> new Face(3,5,3,.60,1.20,3);
            default -> throw new AssertionError(st);
        };
    }
    static void decorate(Builder b){new AtelierStation(b).decorate();}
    private void decorate(){
        double x=F+.22;
        Face f=face(b.index+1);
        // Both gables close the high volume, but the wing elevations may open
        // as ribbons, brick reveals, pale stone or asymmetrical lattice strips.
        // Build at the outer plane of the task-specific hall, not behind glass.
        box(x-.42,7.12,-W,x+.06,H,W,p.plaster,Part.WALL);
        shade(x-.02,7.13,-W,x+.34,7.31,W,p.timber);
        shade(x-.03,H-.25,-W,x+.31,H-.13,W,p.crest);
        faceWing(x,-W+.66,-6.46,f.north(),f.bays(),f.raised());
        faceWing(x,6.48,W-.64,f.south(),f.bays(),f.raised());
        for(int side:new int[]{-1,1}){
            double q=side*(W-1.45);
            // Short seat and stoop against the operating room wall, not a
            // tall freestanding forest of supporting elements.
            double a=F+.75,c=F+4.07;
            box(a,1.11,q-.62,c,1.49,q+.62,p.stone,Part.FURNITURE);
            box(a-.07,1.48,q-.67,c+.08,1.62,q+.67,p.timber,Part.FURNITURE);
        }
        // Clear central aisle. Decorate the real edge of the waiting area;
        // upper fixtures are intentionally above ordinary ground headroom.
        double sx=27+f.furniture()*.67, q=17.21;
        switch(f.furniture()){
            case 0 -> {
                mark(24.8,14.98,35.5,15.045,p.crest);
                glow(sx,16.44,5.86+f.light(),.50);
                glow(sx,20.43,5.86+f.light(),.50);
            }
            case 1 -> {
                if(!b.spatial)box(29.04,1.11,q-1.16,32.1,1.53,q+1.47,p.stone,Part.FURNITURE);
                if(!b.spatial)box(29.14,1.53,q-1.08,32.0,1.69,q+1.37,p.timber,Part.FURNITURE);
                glow(sx+3.1,19.5,6.2+f.light(),.43);
            }
            case 2 -> {
                for(double v:new double[]{15.9,20.97})bench(sx,v,true);
                shade(25.5,6.59+f.light(),q-.80,33.8,6.72+f.light(),q+.81,p.crest);
                glow(sx+1.4,17.27,5.92+f.light(),.36);
            }
            case 3 -> {
                double y=6.36+f.light();
                for(double v:new double[]{-13.28,-6.87,6.83,14.96,19.91})glow(26.8,v,y,.38);
                beam(29.70,-W-.04,W+.04,y+1.13,.22);
            }
            default -> {
                for(double v:new double[]{16.19,21.02}){
                    bench(sx-2,v,false);
                    glow(sx,v,5.62+f.light(),.46);
                }
                mark(25.2,14.55,35.6,14.61,p.crest);
            }
        }
    }
    private void faceWing(double x,double z,double Z,int style,int bays,double rise){
        double lo=7.52+rise*.33,hi=H-.47,d=Z-z,unit=d/bays;
        switch(style){
            case 0 -> {
                box(x+.065,lo,z,x+.15,hi,Z,p.tile,Part.WALL);
                shade(x+.15,lo-.12,z-.15,x+.33,lo+.08,Z+.15,p.crest);
                for(int i=1;i<bays;i++){
                    double q=z+i*unit;
                    shade(x+.12,lo,q-.077,x+.38,hi,q+.077,p.timber);
                }
            }
            case 1 -> {
                for(int k=0;k<bays;k++){
                    double p0=z+unit*k+.28,p1=z+unit*(k+1)-.28;
                    box(x+.065,lo,p0,x+.18,hi,p1,p.tile,Part.WALL);
                    shade(x+.14,lo+.34,p0,x+.32,lo+.45,p1,p.crest);
                    double a=lo+(hi-lo)*.58;
                    shade(x+.145,a-.067,p0,x+.31,a+.067,p1,p.timber);
                }
            }
            case 2 -> {
                for(int i=0;i<bays;i++){
                    double a=z+i*unit,c=a+unit;
                    box(x+.05,lo-.14,a+.09,x+.33,hi-.18,c-.09,p.stone,Part.WALL);
                    double q=(a+c)*.5;
                    box(x+.33,lo+.21,q-unit*.34,x+.42,hi-.50,q+unit*.34,p.tile,Part.WALL);
                    shade(x+.28,hi-.48,q-unit*.38,x+.51,hi-.33,q+unit*.38,p.timber);
                }
            }
            case 3 -> {
                double a=z+d*.12,c=Z-d*.12;
                box(x+.052,lo+.03,a,x+.17,hi-.13,c,p.tile,Part.WALL);
                for(int i=0;i<3;i++){
                    double y=lo+(hi-lo)*i*.31;
                    shade(x+.16,y,a-.08,x+.40,y+.11,c+.08,i==1?p.crest:p.timber);
                }
                for(double q:new double[]{z+.22,Z-.22})
                    box(x+.055,lo-.26,q-.53,x+.37,hi+.03,q+.53,p.timber,Part.WALL);
            }
            case 4 -> {
                // Stepped plaster wings end rather than repeating wooden stick-work.
                for(int i=0;i<3;i++){
                    double a=z+d*i*.12,c=Z-d*i*.12;
                    double y=lo+(hi-lo)*i*.28;
                    box(x+.051,y,a,x+.34,y+.38,c,p.plaster,Part.WALL);
                    shade(x+.298,y+.38,a,x+.45,y+.49,c,p.crest);
                }
            }
            default -> {
                double a=z+d*.06,c=Z-d*.06;
                box(x+.045,lo,a,x+.167,hi,c,p.tile,Part.WALL);
                for(int i=0;i<4;i++){
                    double t=(i+.72)/4.;
                    double q=a+(c-a)*t;
                    double y=lo+(hi-lo)*i*.18;
                    shade(x+.17,y,q-d*.065,x+.32,y+.105,q+d*.065,p.crest);
                }
                shade(x+.12,hi-.20,a,x+.40,hi-.08,c,p.timber);
            }
        }
    }
    private void coves(double x0,double x1,double q,double w,int side){
        q=Math.max(14.78,q);
        for(int i=0;i<3;i++){
            double x=x0+(x1-x0)*i*.5;
            bench(x,q+(i%2)*side*.55,i%2==0);
            mark(x-.80,q-w,x+.77,q-w+.061,p.crest);
        }
    }
    private void beams(double a,double c,double e,int count,double u,double v){
        for(int i=0;i<count;i++)beam(a+(c-a)*i/Math.max(1,count-1),u,v,e,.28);
    }
    private void full(boolean turn,double e,double r){hip(8.30,F+.65,-W-.56,W+.56,e,r,turn);}
    private void build(){
        double C=F-3.0; // usable façade/landing on real front side
        int st=b.index+1;
        switch(st){
            case 2 -> { // 晓岭：低、平、陡的三道横坡，木屋顶逐级指向登山廊
                hip(8.21,23,-W-.55,W+.56,H,3.28,false);
                gable(20,34,-W-.51,7.1,H+.81,3.58,true);
                hip(24,F+.71,-7.5,W+.57,H+1.23,4.23,false);
                upperBand(27,34,-5.9,9.1,H-.55,3);
                entrance(F+.1,F+7.62,-7.5,7.5,6.82,3.71,1);
                beams(15,C,H-1.52,3,-W+.25,W-.25);
                coves(17.1,29.9,8.9,1.22,1);
            }
            case 3 -> { // 桃坞：两个错开的穿堂组成双院，中线长条采光抬起
                hip(8.32,27,-W-.52,-2.4,H+.03,3.77,false);
                hip(14,F+.78,4.2,W+.55,H+.71,4.16,false);
                gable(8.55,F+.32,-7.8,8.9,H+1.30,2.38,true);
                gable(25,F+.25,-W-.55,-4.8,H-.28,2.24,true);
                upperBand(12,C,-3.1,3.1,H+.01,4);
                entrance(F+.15,F+6.57,-7.7,7.5,6.12,3.19,0);
                glow(21.49,-3.9,7.61,.36);glow(32.09,5.92,8.21,.38);
            }
            case 4 -> { // 白马：双面阶墙取代通高柱，重檐悬于极长的横梁
                full(false,H,4.83);
                upperBand(20,32,-W*.75,W*.75,H+1.29,6);
                hip(18,34,-W*.78,W*.78,H+2.91,4.22,false);
                solidEnd(F-.21,-W-.49,-7.7,H-.15,4.97);
                solidEnd(F-.21,7.7,W+.49,H-.15,4.97);
                entrance(F+.28,F+8.35,-8.3,8.31,7.93,3.17,2);
                beams(18,31.7,8.58,3,-W+.26,W-.26);
                railZone(true);
            }
            case 5 -> { // 石桥：白灰马头墙围两条不同高度的窄巷
                gable(8.30,F+.52,-W-.50,-5.4,H,3.03,true);
                gable(8.26,F+.71,4.2,W+.51,H+.32,3.87,true);
                hip(10,34,-7.0,5.0,H+1.44,3.23,true);
                solidEnd(F-.07,-W-.56,-5.47,H-.3,4.39);
                solidEnd(F-.07,4.23,W+.56,H-.29,4.72);
                entrance(F+.16,F+6.04,-6.1,6.15,5.9,2.47,1);
                coves(16.9,28.2,15.15,1.1,1);
            }
            case 6 -> { // 清川：横铺双青瓦，浅背面天窗照船厅，檐下观水
                hip(8.22,F+.76,-W-.7,1.1,H-.06,4.42,false);
                hip(13.8,F+.71,-1.5,W+.69,H+.62,4.84,false);
                upperBand(18.5,C-1,-4.8,4.3,H-.15,7);
                gable(16.99,C+.24,-5.5,4.95,H+1.67,2.29,true);
                entrance(F+.33,F+8.14,-8.70,8.74,5.97,2.77,3);
                railZone(false);
            }
            case 7 -> { // 龙眠：迎面高阁不居中，伏檐从高到低回到站台
                full(false,H-.01,3.8);
                upperBand(22.5,F-1.8,-W+.7,-7.4,H+1.42,4);
                hip(21.82,F-1.03,-W-.05,-6.7,H+3.22,4.69,true);
                belt(25.55,34.15,-W+2.5,-9.4,H+5.42,H+7.11,4);
                hip(24.81,34.86,-W+1.8,-8.68,H+7.07,3.18,false);
                entrance(F+.17,F+8.24,-7.9,7.9,6.95,3.23,0);
                beams(13,31,H-1.22,4,-W+.3,W-.30);
            }
            case 8 -> { // 疏林：并列长屋退进留缝，把树影搬进浅檐
                gable(8.23,32,-W-.52,-5.4,H,3.40,true);
                gable(11,F+.69,-6.4,5.8,H+1.02,2.8,true);
                gable(16,F+.56,4.8,W+.58,H+.31,3.2,true);
                entrance(F+.39,F+7.05,-7.6,7.74,6.55,2.99,3);
                coves(16.8,30.6,11.05,1.25,1);
            }
            case 9 -> { // 文华：三进内厅在高低处收放，有横厅、有转折光廊
                hip(8.31,20.2,-W-.52,W+.57,H,3.21,false);
                gable(18,31.2,-W-.44,W+.45,H+2.1,4.30,false);
                hip(29.6,F+.70,-W-.56,W+.57,H+.56,3.66,false);
                upperBand(20.1,28.1,-W+.55,W-.55,H+.22,7);
                entrance(F+.18,F+8.04,-7.96,7.96,7.37,2.74,2);
                beams(12.8,C,8.32,4,-W+.3,W-.34);
            }
            case 10 -> { // 孔城：内街砖台体量在木会馆之前，檐口不等高
                gable(8.27,26,-W-.45,5.7,H,4.23,true);
                hip(11,F+.66,3.8,W+.52,H+.74,3.55,false);
                gable(25.6,F+.54,-W-.59,-8.2,H+.56,3.96,true);
                solidEnd(F-.08,-W-.6,-8.2,H+.10,3.81);
                entrance(F+.27,F+7.01,-7.98,8.02,6.79,2.67,1);
                coves(15.3,29.6,16.18,1.3,1);
            }
            case 11 -> { // 青石：像阔集棚一样低而通透，长榀灯梁不落柱
                full(true,H-.31,4.32);
                gable(9.5,F+.71,-4.64,4.71,H+2.04,2.17,true);
                entrance(F+.28,F+8.57,-8.35,8.35,5.69,2.0,0);
                beams(14.17,C,7.78,5,-W+.24,W-.24);
                coves(15.58,27.47,15.14,1.2,1);
            }
            case 13 -> { // 双港：两殿面对一条带带窗的桥脊
                gable(8.29,F+.62,-W-.53,-2.35,H+.07,5.19,true);
                hip(8.54,F+.67,2.35,W+.58,H+.31,5.74,true);
                upperBand(11,C-1.8,-3.45,3.49,H+.14,3);
                hip(10.4,C-.81,-4.35,4.39,H+1.92,2.44,true);
                entrance(F+.15,F+8.80,-8.45,8.47,7.18,3.82,2);
                railZone(true);
            }
            case 14 -> { // 练潭：中央月窗似横艇，错落翼顶对月门
                hip(8.24,28,-W-.57,2.1,H+.42,4.12,false);
                gable(24,F+.52,4.7,W+.54,H+.63,3.40,true);
                hip(19,F+.64,-9.65,9.73,H+1.85,5.23,true);
                gable(28,F+.47,-W-.57,-7.0,H-.04,3.42,true);
                entrance(F+.20,F+7.63,-8.2,8.15,6.74,2.52,3);
                railZone(false);
            }
            case 15 -> { // 桐荫：书院列廊低伏、纵深厅压住主轴
                gable(8.24,F+.55,-W-.54,-4.9,H,3.50,true);
                gable(8.24,F+.55,4.9,W+.54,H+.23,3.50,true);
                hip(9.84,F+.72,-7.82,7.86,H+2.11,4.08,true);
                entrance(F+.25,F+6.34,-7.57,7.59,6.57,3.42,1);
                beams(13.8,C,8.06,3,-W+.28,W-.29);
            }
            case 16 -> { // 朱阙：东西大梁、宽向藻井和门内副厅形成前后殿
                hip(8.22,31.6,-W-.75,W+.69,H,5.31,false);
                belt(19,31.3,-W*.63,W*.63,H+2.05,H+4.25,6);
                hip(17.9,32.13,-W*.67,W*.67,H+4.11,4.34,false);
                hip(29.20,F+.67,-W-.54,W+.62,H+.69,4.71,false);
                entrance(F+.25,F+8.75,-8.37,8.39,8.14,4.16,2);
                beams(13.82,C,8.50,4,-W+.24,W-.27);
                glow(22.2,-5.4,7.11,.53);glow(22.2,5.4,7.11,.53);
                railZone(true);
            }
            case 17 -> { // 宜台：三个短跨度候车凹间，一侧升顶，两翼层递
                hip(8.27,F+.64,-W-.56,-7.55,H,3.23,true);
                gable(11,F+.46,-8.7,8.2,H+1.42,4.29,true);
                hip(14,F+.49,7.35,W+.55,H+.60,3.62,true);
                entrance(F+.33,F+7.91,-7.91,7.92,6.21,2.70,3);
                coves(15.72,28.46,16.43,1.27,1);
            }
            case 18 -> { // 红岩：石垣向上叠台，以厚台而不是柱阵统领
                full(false,H,3.74);
                solidEnd(F-.12,-W-.47,-7.6,H-.18,5.91);
                solidEnd(F-.12,7.61,W+.47,H-.18,5.91);
                hip(18,F-.41,-14.46,14.46,H+3.04,4.63,false);
                entrance(F+.22,F+7.71,-7.92,7.94,7.33,3.36,1);
                beams(15.43,C,8.57,3,-W+.22,W-.22);
            }
            case 19 -> { // 新城：沿轴最后一重为大殿，两个实心砖翼压住外檐
                hip(8.24,23.75,-W-.58,W+.61,H,3.86,false);
                gable(20.9,F+.55,-W-.47,-8.12,H+.57,4.29,true);
                gable(21.7,F+.55,8.12,W+.50,H+.57,4.29,true);
                upperBand(22.4,C,-7.51,7.67,H+.55,4);
                hip(21.52,F+.78,-8.34,8.43,H+2.47,5.40,true);
                entrance(F+.23,F+8.39,-8.32,8.27,7.91,3.26,2);
                railZone(true);
            }
            case 20 -> { // 临水：两条长窗，暖厅和通风的开敞深廊并行
                gable(8.22,F+.64,-W-.64,2.81,H,4.36,true);
                hip(8.24,F+.74,1.25,W+.62,H+.49,3.83,true);
                upperBand(14.85,C-.6,-1.57,5.1,H+.17,5);
                gable(13.9,C+.4,-2.25,5.74,H+2.03,2.31,true);
                entrance(F+.28,F+8.47,-8.51,8.51,6.30,2.75,3);
                coves(16.17,30.12,15.50,1.14,1);
            }
            case 21 -> { // 长原：棋局四格、不等高，中心交叉亮厅
                hip(8.23,25.8,-W-.55,-3.1,H+.27,4.1,true);
                gable(8.23,25.4,3.1,W+.55,H,3.51,true);
                gable(25.1,F+.6,-W-.55,-3.1,H,3.51,true);
                hip(25.1,F+.6,3.1,W+.56,H+.34,4.12,true);
                hip(9.95,F+.66,-7.82,7.89,H+1.84,4.40,true);
                entrance(F+.21,F+8.12,-8.23,8.27,7.04,3.28,0);
                railZone(false);
            }
            case 22 -> { // 大观：十字廊绕过通高天窗，大开间木梁收束至站台
                full(false,H,4.05);
                hip(17.12,F+.74,-W-.68,W+.71,H+2.23,5.15,false);
                belt(17.2,C,-7.8,7.85,H+3.4,H+5.63,5);
                hip(16.35,F+.88,-8.6,8.65,H+5.65,3.23,true);
                entrance(F+.24,F+8.58,-8.57,8.6,8.18,3.63,2);
                beams(13.25,C,8.64,4,-W+.24,W-.24);
                railZone(true);
            }
            default -> throw new AssertionError(st);
        }
        // Interior paving is a quiet direction cue without obscuring a route.
        mark(9.5,-.96,F+.19,-.88,p.crest);
        mark(9.5,.88,F+.19,.96,p.crest);
    }
}
