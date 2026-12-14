package rail380.app;

import java.util.ArrayList;
import java.util.List;
import rail380.app.LocalStation.*;

/** Sixteen public precincts. Each scene has its own pedestrian section;
 * only stonework, stairs and carpentry are shared, not whole station plans. */
final class RealmStation {
    private static final double G=1.11;
    private record Ink(int wall,int stone,int tile,int wood,int light){}
    private static final Ink HILL=new Ink(0xC2AA88,0x777C7B,0x3E5250,0x9C5D45,0xF4CD87),
         WATER=new Ink(0xDBD5BD,0x748F91,0x315C64,0xAB6B52,0xF3D2A0),
         CITY=new Ink(0xE0D0B6,0x988293,0x494552,0x9F493B,0xF4C486),
         STONE=new Ink(0xD8D2BC,0x4E686D,0x30434B,0x935A43,0xE3CD93),
         WOOD=new Ink(0xDAC29C,0x768178,0x4C6053,0x84503A,0xF1C28D);
    private final Builder b;
    private final Ink p;
    private final double e;
    private final ArrayList<Point> walk=new ArrayList<>();
    private RealmStation(Builder b){
        this.b=b;e=b.edge;p=switch(b.index+1){case 13,14,20->WATER;case 5,18->STONE;
              case 4,9,10,22->CITY;case 2,17,21->HILL;default->WOOD;};
    }
    static void build(Builder b){new RealmStation(b).build();}
    static Design design(int index,Design old){
        String[] a=switch(index+1){
            case 2->new String[]{"晓岭悬书台","石垣里折升到悬书连廊，越出挑台后回看车站；桥下仍通行。"};
            case 3->new String[]{"桃坞光庭","从半层坞台走过桃影桥，沿横窗跌入较低的茶室；铁路厅在最后一道光院之后。"};
            case 4->new String[]{"白马门洞街","厚石城台开出三道尺度不一的穿洞；旅客走进城洞转上门顶步道。"};
            case 5->new String[]{"石桥叠巷","白墙石巷上下错开半层，敞开天井把楼上廊与楼下街连成能回走的环。"};
            case 8->new String[]{"疏林索影廊","三角错置的树林边架起连桥，缓升到树影窗厅；折回山道才见站台。"};
            case 9->new String[]{"文华八面井","八面采光堂收束来路，圆角墙外可环行；从前庭阶下入中央礼井。"};
            case 10->new String[]{"孔城檐市","下层砖街上架着工坊灯阁，去闸机要穿过一个真实上下相通的市集。"};
            case 11->new String[]{"青石风穗台","低阔的风棚下面让出穿堂，站前两侧打开田阶与开放式长桌。"};
            case 13->new String[]{"双港潮帆厅","船帆在港池两面张开，旅客绕过通高画舫厅入站，另一支下到候船灯室。"};
            case 14->new String[]{"练潭月轮庭","弧形天井从候车室向水边打开；绕潭入站，也可下到水边小院。"};
            case 15->new String[]{"桐荫天书馆","从翻卷的书页下穿行，在层叠书架和书桌之间拐进站厅；侧阶上到藏书室。"};
            case 17->new String[]{"宜台千叠翠","走上弧展的层台，俯看山色叠景，从另一面走下接上候车厅。"};
            case 18->new String[]{"红岩千龛殿","穿过丹霞石窟之间的狭长光缝，回转到宽阔的洞殿上车。"};
            case 20->new String[]{"临水曲折津","临水馆廊沿湖岸错开，入站走九曲桥，另一边下至掌灯的临水榭。"};
            case 21->new String[]{"长原围棋坊","黑白落子在廊棚上，在院内沿棋线折行，台阶边有安静的对弈小屋。"};
            case 22->new String[]{"大观云街","穿过错层灯市，走高桥俯看下街；另一端沿长阶回到检票口。"};
            default->null;
        };
        return a==null?old:new Design(a[0],a[1],old.approachX());
    }
    private void box(double x,double y,double z,double X,double Y,double Z,int rgb,Part part){
        box(x,y,z,X,Y,Z,rgb,true,part);
    }
    private void box(double x,double y,double z,double X,double Y,double Z,int rgb,boolean sold,Part part){
        if(X>x+.001&&Y>y+.001&&Z>z+.001)b.box(x,y,z,X,Y,Z,rgb,sold,part);
    }
    private Point pt(double x,double y,double z){return new Point(x,y,z);}
    private void at(double x,double y,double z){walk.add(pt(x,y,z));}
    private void slab(double x,double z,double X,double Z,double y,int mat){
        box(x,y-.40,z,X,y,Z,mat,Part.WALKABLE);
        b.clear(x-.04,z-.04,X+.04,Z+.04,y-.42,y+2.43);
    }
    private void wall(double x,double z,double X,double Z,double y,double h,int mat){
        box(x,y,z,X,h,Z,mat,Part.WALL);
    }
    private void edge(double x,double z,double X,double Z,double y){
        box(x,y,z,X,y+.78,Z,p.stone,Part.RAILING);
        box(x-.04,y+.76,z-.04,X+.04,y+.88,Z+.04,p.wood,Part.EAVE);
    }
    private void earth(double x,double z,double X,double Z,double y){
        wall(x,z,X,Z,-7.1,y-.41,p.stone);
        for(int k=0;k<3;k++){
            double t=y-4.12+k*1.58;
            box(x-.08,t,z-.08,X+.08,t+.15,Z+.08,k==1?p.wood:p.tile,Part.EAVE);
        }
    }
    private void glass(double x,double z,double X,double Z,double y,double h){
        box(x,y,z,X,h,Z,p.stone,Part.GLASS);
        box(x-.10,y-.10,z-.09,X+.10,y+.12,Z+.09,p.wood,Part.EAVE);
        box(x-.10,h-.12,z-.09,X+.10,h+.10,Z+.09,p.wood,Part.EAVE);
    }
    private void lamp(double x,double y,double z,double r){
        box(x-r,y,z-r,x+r,y+.43,z+r,p.light,Part.LIGHT);
        box(x-r-.06,y+.40,z-r-.06,x+r+.06,y+.51,z+r+.06,p.tile,Part.EAVE);
    }
    private void tree(double x,double y,double z,double r){
        box(x-.13,y,z-.13,x+.13,y+2.16*r,z+.13,p.wood,Part.LANDSCAPE);
        for(int i=0;i<4;i++){
            double a=(1.16-.22*i)*r;
            box(x-a,y+(1.62+.23*i)*r,z-a*.72,x+a,y+(2.38+.24*i)*r,z+a*.72,
                i<1?0x43594B:i<3?0x5F7962:0x849979,Part.LANDSCAPE);
        }
    }
    private void pool(double x,double z,double X,double Z,double y){
        box(x,y,z,X,y+.21,Z,p.stone,Part.LANDSCAPE);
        box(x+.26,y+.211,z+.27,X-.25,y+.239,Z-.25,0x477F88,false,Part.LANDSCAPE);
        for(double q:new double[]{z+.1,Z-.1})box(x,y+.22,q-.075,X,y+.33,q+.075,p.wood,Part.EAVE);
    }
    private void lounge(double x,double y,double z,double w){
        box(x-w,y,z-.41,x+w,y+.36,z+.41,p.stone,Part.FURNITURE);
        box(x-w-.05,y+.36,z-.47,x+w+.06,y+.51,z+.47,p.wood,Part.FURNITURE);
    }
    private void roof(double x,double z,double X,double Z,double e,double rise,boolean onX,int steps){
        // Exposed tile strips are the ceiling. No false opaque flat ceiling.
        double a=onX?z:x,c=onX?Z:X,d=(c-a)*.5;
        for(int i=0;i<steps;i++){
            double t=i/(double)steps,v=(i+1)/(double)steps;
            double lo=e+rise*(.31*t+.69*t*t),hi=e+rise*(.31*v+.69*v*v)+.105;
            double inset=i*.10;
            double A=a+d*t,B=a+d*v+.012,C=c-d*v-.012,D=c-d*t;
            if(onX){
                box(x+inset,lo,A,X-inset,hi,B,p.tile,Part.ROOF);
                box(x+inset,lo,C,X-inset,hi,D,p.tile,Part.ROOF);
            }else{
                box(A,lo,z+inset,B,hi,Z-inset,p.tile,Part.ROOF);
                box(C,lo,z+inset,D,hi,Z-inset,p.tile,Part.ROOF);
            }
        }
        for(double u:new double[]{a,c}){
            if(onX)box(x-.2,e-.22,u-.17,X+.21,e+.095,u+.17,p.wood,Part.EAVE);
            else box(u-.17,e-.22,z-.2,u+.17,e+.095,Z+.21,p.wood,Part.EAVE);
        }
        b.clear(x-.32,z-.32,X+.32,Z+.32,e-.24,e+rise+.29);
    }
    private void arch(double x,double z,double floor,double lo,double hi,double crown,boolean across){
        // Solid mass either side, broad continuous clearance inside.
        double r=(hi-lo)*.5, center=(hi+lo)*.5;
        for(int k=0;k<13;k++){
            double j=k/13.,v=(k+1)/13.;
            double gap=Math.max(r*.57,r*Math.sqrt(Math.max(0,1-v*v*.74)));
            double y=floor+crown*j,Y=floor+crown*v+.018;
            for(int f:new int[]{-1,1}){
                double A=Math.min(center+f*gap,center+f*(r+1.21)),B=Math.max(center+f*gap,center+f*(r+1.21));
                if(across)wall(x-.79,A,x+.79,B,y,Y,k%3==1?p.stone:p.wall);
                else wall(A,z-.79,B,z+.79,y,Y,k%3==1?p.stone:p.wall);
            }
        }
        if(across)wall(x-.81,lo-1.2,x+.81,hi+1.2,floor+crown,floor+crown+.55,p.stone);
        else wall(lo-1.2,z-.81,hi+1.2,z+.81,floor+crown,floor+crown+.55,p.stone);
    }
    private Point stair(double x,double z,double y,int dx,int dz,int n,int slope,double width){
        double pitch=.88,span=width*.5;
        for(int i=0;i<n;i++){
            double a=x+dx*i*pitch,c=z+dz*i*pitch;
            double h=y+slope*.40*(i+1);
            double minX=dx==0?a-span:Math.min(a,a+dx*pitch),maxX=dx==0?a+span:Math.max(a,a+dx*pitch);
            double minZ=dz==0?c-span:Math.min(c,c+dz*pitch),maxZ=dz==0?c+span:Math.max(c,c+dz*pitch);
            box(minX,h-.45,minZ,maxX+.0006,h,maxZ+.0006,i%4==0?p.wall:p.stone,Part.STAIR);
            b.clear(minX-.04,minZ-.04,maxX+.04,maxZ+.04,h-.50,h+2.22);
            for(double side:new double[]{-1,1}){
                if(dx==0){double q=a+side*(span+.06);box(q-.055,h-.42,minZ,q+.055,h+.84,maxZ+.001,p.wood,Part.RAILING);}
                else{double q=c+side*(span+.06);box(minX,h-.42,q-.055,maxX+.001,h+.84,q+.055,p.wood,Part.RAILING);}
            }
            at(a+dx*pitch*.5,h,c+dz*pitch*.5);
        }
        return pt(x+dx*n*pitch,y+slope*.40*n,z+dz*n*pitch);
    }
    private record Portal(int type,double spread,double reach,double lift,double roof,double offset){}
    private Portal portal(){
        return switch(b.index+1){
            case 2->new Portal(1,8.2,5.6,5.72,2.71,-1.3);
            case 3->new Portal(2,8.7,5.29,4.71,2.81,1.47);
            case 4->new Portal(3,10.15,6.0,6.61,3.54,-.19);
            case 5->new Portal(4,7.42,4.52,5.15,2.44,-.58);
            case 8->new Portal(0,9.75,6.12,4.35,1.84,1.06);
            case 9->new Portal(3,11.03,6.2,6.42,3.24,2.11);
            case 10->new Portal(2,9.1,4.74,4.96,2.73,-1.43);
            case 11->new Portal(0,10.2,6.41,3.82,1.65,.21);
            case 13->new Portal(0,11.45,5.8,4.63,2.36,-1.38);
            case 14->new Portal(1,8.7,4.7,5.13,2.22,1.95);
            case 15->new Portal(4,8.13,5.18,4.9,2.41,.92);
            case 17->new Portal(0,9.36,5.1,4.97,2.84,-.77);
            case 18->new Portal(3,8.71,6.21,6.31,3.17,-1.6);
            case 20->new Portal(1,9.15,5.41,4.65,2.13,.62);
            case 21->new Portal(2,9.88,5.69,5.21,2.62,1.82);
            case 22->new Portal(3,11.25,6.17,6.78,3.49,.11);
            default->throw new AssertionError();
        };
    }
    private void gate(double x,double y,int legacy){
        if(SouthStation.owns(b.index))return;
        var q=portal();double w=q.spread(), h=y+q.lift();
        double A=x-q.reach(),X=Math.min(e-.29,x+2.56),o=q.offset();
        slab(A-.81,-w-1.62,X+.20,w+1.62,y,p.wall);
        for(double s:new double[]{-w+.55,w-.55})earth(A+.06,s-.72,X-.20,s+.72,y);
        switch(q.type()){
            case 0 -> {
                // An inhabited long verandah with a roof shelf skewed to the
                // garden side. The stone ends, not extra legs, carry the span.
                for(double s:new double[]{-w+.64,w-.64})wall(A,s-.61,X,s+.61,y,h,p.stone);
                roof(A-.33,-w-.97,X+.41,w+.92,h,q.roof(),false,9);
                double k=o>0?w:-w;
                roof(A-1.19,Math.min(k,k+o*2.11)-.77,X-.81,Math.max(k,k+o*2.11)+.77,h-.81,q.roof()*.73,true,7);
                lounge((A+X)*.5,y,w-2.18,2.61);
            }
            case 1 -> {
                // One side carries an optically lifted lantern room. Other
                // end turns sideways and thins into an open waiting canopy.
                double s=o>0?1:-1;
                for(double v:new double[]{-w+.68,w-.68})wall(A,v-.56,X,v+.56,y,h-.26,p.stone);
                roof(A-.63,-w-.84,X+.51,w+.85,h,q.roof(),false,9);
                double z=s*w;
                glass(A+.28,z-2.84,X-.71,z-2.63,h+.57,h+2.21);
                glass(A+.28,z+2.62,X-.71,z+2.83,h+.57,h+2.21);
                wall(A+.31,z-2.71,A+.62,z+2.71,h+.34,h+2.22,p.wall);
                roof(A-.32,z-3.56,X-.25,z+3.53,h+2.23,q.roof()*.85,true,8);
            }
            case 2 -> {
                // Two service-sized bays either side of a broad timber
                // crosspiece, asymmetrically low/high rather than fake towers.
                for(int s:new int[]{-1,1}){
                    double z=s*w,d=3.25+s*o*.21,H=h+s*o*.44;
                    wall(A,z-d,A+.64,z+d,y,H,p.wall);
                    wall(X-.54,z-d,X-.09,z+d,y+.12,H,p.stone);
                    wall(A,z-d,X,z-d+.46,y,H,p.stone);
                    roof(A-.49,z-d-.61,X+.38,z+d+.60,H,q.roof(),s>0,9);
                    lamp(X+.09,y+2.46,z-d*.75,.44);
                }
                roof(A+.72,-w+2.57,X+.29,w-2.51,h-.66,q.roof()*.66,false,8);
            }
            case 3 -> {
                // Thick open arch plus a true low return floor, with a
                // high transom section spanning the public pathway.
                arch(X-.54,0,y,-w+1.38,w-1.35,q.lift()-.41,true);
                roof(A-.44,-w-.81,X+.74,w+.82,h,q.roof(),false,10);
                for(int s:new int[]{-1,1}){
                    double u=s*(w-.79),v=s*(w+1.4);
                    wall(A-.33,Math.min(u,v),X-.29,Math.max(u,v),y,h-1.18,p.stone);
                    for(int i=0;i<4;i++)box(A-.44,h-2.61+.44*i,Math.min(u,v)-.09,X+.06,
                                            h-2.49+.44*i,Math.max(u,v)+.09,i<2?p.wood:p.tile,Part.EAVE);
                }
                glass(A-.32,-w*.55,A-.12,w*.56,h+.88,h+2.23);
                roof(A-.68,-w*.58,A+2.21,w*.61,h+2.22,q.roof()*.72,false,7);
            }
            default->{
                // Regional firewalls turned toward the access bridge with
                // stepped cap and a noticeably lower side vestibule.
                for(int s:new int[]{-1,1}){
                    double z=s*w+o*.27;
                    for(int i=0;i<5;i++){
                        double a=A+(X-A)*i*.20,c=A+(X-A)*(i+1)*.20;
                        double H=h+.32*i;
                        wall(a,z-.51,c,z+.48,y,H,p.wall);
                        box(a-.11,H-.11,z-.66,c+.11,H+.04,z+.65,p.tile,Part.EAVE);
                    }
                }
                roof(A-.31,-w+.12,X+.36,w-.09,h-.09,q.roof(),false,9);
                roof(A+.63,w-.34,X-.58,w+4.01,h-1.58,q.roof()*.62,true,7);
            }
        }
        for(double s:new double[]{-w+.56,w-.56})lamp(X+.24,y+3.13,s,.44);
        b.clear(A-.93,-w-2.1,X+.84,w+2.10,y-.42,h+q.roof()+4.17);
        double tagY=y+Math.min(3.72,q.lift()-.28);
        double face=X+.59;
        for(Box box:b.boxes)if(box.x0()>A && box.x1()<X+1.5 && box.y0()<tagY+.61 &&
                box.y1()>tagY-.58 && box.z0()<4.18 && box.z1()>-4.18 && box.part()!=Part.WALKABLE)
            face=Math.max(face,box.x1()+.13);
        b.sign(Spot.NAME_SIGN,face,tagY,0,1,0,8.2,1.16,"");
    }
    private void axis(){
        if(SouthStation.owns(b.index)){
            slab(e-3.52,-8.21,e,8.21,G,p.stone);
            at(e-2.4,G,0);return;
        }
        slab(55.92,-6.05,e,6.05,G,p.wall);
        slab(e-3.52,-8.21,e,8.21,G,p.stone);
        for(double z:new double[]{-5.56,5.56}){
            earth(56.01,z-.23,e-.38,z+.26,G);
            box(56.0,G+.004,z-.066,e-.28,G+.013,z+.061,p.wood,false,Part.MARKING);
        }
        // A changing ground-edge mass across terrain; only its own top is
        // excavated, never outside the useful building/road footprint.
        slab(e-8.3,7.0,e,13.55,G,p.wall);
        switch(b.terrain){
            case HILLS -> {
                for(int i=0;i<3;i++)wall(e-3.35+i*.52,10.46+i*.27,e-1.16,12.31-i*.21,G,G+.47+i*.41,p.stone);
            }
            case WATER -> pool(e-7.52,8.18,e-.88,12.75,G);
            case FOREST -> {tree(e-4.9,G,11.45,1.44);tree(e-1.63,G,10.37,1.02);}
            case PLAIN -> lounge(e-3.83,G,10.9,2.18);
        }
        at(e-2.4,G,0);
    }
    private void build(){
        axis();
        switch(b.index+1){
            case 2->ledge();
            case 3->orchard();
            case 4->bailey();
            case 5->alley();
            case 8->forest();
            case 9->octagon();
            case 10->market();
            case 11->shelter();
            case 13->docks();
            case 14->moon();
            case 15->archive();
            case 17->three();
            case 18->cave();
            case 20->waterhouse();
            case 21->grid();
            case 22->drive();
            default->throw new AssertionError(b.index);
        }
        b.walks.put(Walk.PUBLIC_GALLERY,List.copyOf(walk));
    }
    private void ledge(){
        double x=101;
        slab(95.5,5.85,106.7,11.62,G,p.wall);
        at(x,G,0);at(x,G,11.08);
        Point a=stair(x,11.49,G,0,1,14,1,4.12);
        slab(93.9,a.z()-.02,108.84,30.41,a.y(),p.stone);
        slab(103.9,26.15,128.58,30.41,a.y(),p.wall);
        slab(118.9,28.58,131.1,44.7,a.y(),p.wall);
        earth(94.02,24.22,98.3,29.71,a.y());
        wall(125.24,30.82,128.25,43.5,G,a.y()+4.77,p.stone);
        wall(119.76,43.65,128.20,44.24,a.y(),a.y()+4.77,p.wall);
        roof(118.95,30.68,131.79,45.47,a.y()+4.62,3.12,true,10);
        edge(104,30.28,118.85,30.43,a.y());
        edge(120.12,30.2,121.7,30.35,a.y());
        lounge(125.03,a.y(),41.4,2.2);
        at(x,a.y(),27.22);at(123.1,a.y(),27.22);at(123.1,a.y(),38.2);
        gate(e-8.2,G,1);
    }
    private void orchard(){
        double x=110.3;
        slab(104.2,5.91,117.12,9.50,G,p.wall);
        at(x,G,0);at(x,G,9.08);
        Point a=stair(x,9.49,G,0,1,8,-1,4.32);
        slab(89.4,a.z()-.02,119.9,38.6,a.y(),p.stone);
        for(double u:new double[]{89.6,119.5})wall(u-.28,16.57,u+.27,38.7,a.y(),G+.68,p.wall);
        pool(94.75,22.7,103.0,35.8,a.y());
        pool(113.31,24.8,118.4,34.55,a.y());
        for(double z:new double[]{22.2,27.6,33.2})tree(91.39,a.y(),z,.94);
        arch(x,35.83,a.y(),105.3,115.3,3.86,false);
        roof(93.5,34.67,118.8,40.2,a.y()+3.92,2.74,true,10);
        lamp(110.2,a.y()+3.33,35.1,.45);
        at(x,a.y(),32.3);at(x,a.y(),37.36);
        gate(e-6.9,G,2);
    }
    private void bailey(){
        double x=116.55;
        slab(111.7,5.9,121.4,10.02,G,p.wall);
        at(x,G,0);at(x,G,9.51);
        Point a=stair(x,9.92,G,0,1,13,1,4.58);
        double y=a.y();
        slab(107.4,a.z()-.01,123.65,32.21,y,p.stone);
        slab(95.4,26.18,132.52,39.31,y,p.wall);
        for(double u:new double[]{96.4,130.78})earth(u-.53,26.29,u+.52,39.18,y);
        wall(95.81,39.10,132.21,39.72,G,y+3.9,p.wall);
        for(double u:new double[]{98.7,112.0,129.0})arch(u,38.04,y,u-4.41,u+4.41,3.73,false);
        for(double z:new double[]{32.26,38.66})edge(96.0,z-.07,132.04,z+.07,y);
        lounge(105.9,y,36.37,3.17);
        at(x,y,27.31);at(126.1,y,29.48);
        gate(e-6.5,G,3);
    }
    private void alley(){
        double x=102.3;
        slab(94.39,-9.8,112.25,-5.82,G,p.wall);
        at(x,G,0);at(x,G,-9.38);
        Point a=stair(x,-9.77,G,0,-1,8,-1,3.7);
        double y=a.y();
        slab(77.14,-30.06,110.65,a.z()+.014,y,p.stone);
        wall(77.2,-29.90,110.75,-29.64,y,G+1.0,p.wall);
        wall(77.2,-17.06,100.21,-16.80,y,G+1.0,p.wall);
        wall(104.38,-17.06,110.75,-16.80,y,G+1.0,p.wall);
        for(double x0:new double[]{79.0,86.0,93.0,106.5})roof(x0-2.17,-30.15,x0+4.34,-26.21,G+2.65,2.89,true,8);
        arch(87.5,-23.8,y,-27.3,-19.28,3.55,true);
        lamp(92.1,y+2.65,-24.2,.49);
        at(x,y,-23.8);at(81.75,y,-23.8);
        gate(e-5.7,G,4);
    }
    private void forest(){
        double x=101.23;
        slab(94.27,5.8,108.15,8.73,G,p.stone);
        at(x,G,0);at(x,G,8.34);
        Point a=stair(x,8.72,G,0,1,9,1,3.85);
        double y=a.y();
        slab(94.34,a.z()-.025,110.42,20.41,y,p.wall);
        slab(81.94,16.72,105.60,20.45,y,p.wall);
        slab(75.24,18.99,88.87,32.42,y,p.stone);
        edge(83.64,17.0,98.88,17.095,y);
        edge(85.21,20.29,98.88,20.385,y);
        earth(78.15,20.07,85.57,31.33,y);
        wall(76.12,28.22,76.49,32.43,y,y+3.66,p.wood);
        roof(74.93,23.79,89.4,33.08,y+3.6,2.42,true,8);
        for(double z:new double[]{24.5,30.2,37.4})tree(89.63,G,z,1.73);
        at(x,y,18.66);at(84.3,y,18.66);at(84.3,y,28.44);
        gate(e-3.6,G,1);
    }
    private void octagon(){
        double x=128.0;
        slab(120.4,5.8,135.7,10.39,G,p.wall);
        at(x,G,0);at(x,G,9.98);
        Point q=stair(x,10.37,G,0,1,10,-1,5.4);
        double y=q.y();
        slab(113.32,q.z()-.02,142.68,50.25,y,p.stone);
        // Eight-step corner return, with an open 9m wide entrance aligned on the descent.
        for(int j=0;j<7;j++){
            final double a=j*.82,w=1.67+j*.16;
            wall(113.34+a,19.00+a,113.77+a,19.99+a,y,G+4.7-j*.26,p.wall);
            wall(142.23-a,19.00+a,142.67-a,19.99+a,y,G+4.7-j*.26,p.wall);
            wall(113.34+a,49.31-a,113.77+a,50.30-a,y,G+4.7-j*.26,p.wall);
            wall(142.23-a,49.31-a,142.67-a,50.30-a,y,G+4.7-j*.26,p.wall);
        }
        for(double v:new double[]{114.95,141.31}){pool(v-.82,29.7,v+1.44,43.2,y);roof(v-2.15,27.44,v+2.44,48.9,G+4.70,3.7,false,9);}
        roof(114,46.5,142.06,50.66,G+4.676,2.41,true,8);
        lamp(126.8,y+3.10,46.61,.61);lamp(130.9,y+3.10,46.61,.61);
        at(x,y,37.7);
        gate(e-6.99,G,3);
    }
    private void market(){
        double x=106.3;
        slab(101.6,-11.22,110.96,-5.82,G,p.wall);
        at(x,G,0);at(x,G,-10.77);
        Point a=stair(x,-11.20,G,0,-1,10,-1,4.05);
        double y=a.y();
        slab(78.45,-38.01,118.91,a.z()+.018,y,p.stone);
        slab(81.14,-38.0,116.92,-26.61,y+4.92,p.wall);
        for(double t=79.3;t<113;t+=9.9){
            wall(t,-37.99,t+.62,-29.04,y,y+5.40,p.wall);
            roof(t-.43,-39.04,t+8.02,-27.45,y+5.5,2.89,true,9);
            lounge(t+3.38,y,-32.67,2.1);
            lamp(t+5.8,y+2.81,-30.3,.38);
        }
        at(x,y,-24.7);at(86.33,y,-24.7);
        gate(e-7.34,G,2);
    }
    private void shelter(){
        double x=73.78;
        slab(61.73,5.75,91.44,26.42,G,p.wall);
        earth(61.96,9.35,91.3,10.5,G);
        earth(62.07,26.10,91.28,26.43,G);
        at(x,G,0);at(x,G,14.12);
        roof(61.12,14.87,92.09,28.52,6.23,3.7,true,10);
        for(double u:new double[]{62.2,90.74})wall(u-.36,16.35,u+.39,26.60,G,6.21,p.wall);
        for(double u=65.5;u<89.2;u+=5.4){lounge(u,G,24.57,1.82);lamp(u,4.04,22.83,.33);}
        tree(64.7,G,12.3,.93);tree(87.2,G,12.7,.78);
        at(x,G,21.86);
        gate(e-5.3,G,0);
    }
    private void docks(){
        double x=133.0;
        slab(127.3,5.7,138.8,10.83,G,p.stone);
        at(x,G,0);at(x,G,10.4);
        Point a=stair(x,10.83,G,0,1,9,-1,4.86);
        double y=a.y();
        slab(113.3,a.z()-.015,152.72,27.6,y,p.wall);
        slab(114.14,27.53,152.12,55.61,y,p.stone);
        // Distinct harbor leaves and usable middle gangway. The ponds use
        // a dry base/visible surface, not a simulated navigable canal.
        pool(116.3,28.18,129.99,53.44,y);
        pool(136.0,28.18,149.78,48.61,y);
        for(double z:new double[]{28.0,42.13,52.97})for(double u:new double[]{115.06,151.0})lamp(u,y+.61,z,.40);
        roof(123.71,46.6,142.42,56.59,y+4.53,3.3,true,9);
        wall(123.91,46.94,124.53,55.65,y,y+4.55,p.stone);
        wall(141.32,46.94,141.94,55.65,y,y+4.55,p.stone);
        lounge(131.37,y,54.08,2.4);
        at(x,y,34.1);at(x,y,50.11);
        gate(e-6.33,G,0);
    }
    private void moon(){
        double x=115.5;
        slab(108.1,-10.69,122.88,-5.91,G,p.wall);
        at(x,G,0);at(x,G,-10.24);
        Point a=stair(x,-10.65,G,0,-1,10,-1,4.34);
        double y=a.y();
        slab(94.41,-45.64,133.62,a.z()+.019,y,p.stone);
        for(int k=0;k<8;k++){
            double q=-23.05-k*2.36, u=97.8+.169*(k-3.67)*(k-3.67),v=130.9-.164*(k-3.67)*(k-3.67);
            wall(u-.23,q-1.13,u+.34,q+1.24,y,y+3.28,k%3==1?p.stone:p.wall);
            wall(v-.38,q-1.13,v+.20,q+1.24,y,y+3.28,k%3==1?p.stone:p.wall);
            roof(u-.86,q-1.20,u+2.21,q+1.35,y+3.29,1.53,false,5);
            roof(v-2.21,q-1.20,v+.86,q+1.35,y+3.29,1.53,false,5);
        }
        pool(104.1,-38.36,112.01,-25.56,y);
        pool(119.28,-35.6,126.73,-24.55,y);
        arch(x,-40.16,y,110.59,120.53,5.48,false);
        roof(108.95,-42.36,122.2,-39.23,y+5.58,2.41,true,8);
        lounge(114.54,y,-44.45,2.19);
        at(x,y,-42.42);
        gate(e-5.98,G,1);
    }
    private void archive(){
        double x=91.75;
        slab(84.4,5.8,101.8,9.9,G,p.wall);
        at(x,G,0);at(x,G,9.48);
        Point a=stair(x,9.88,G,0,1,12,1,4.33);
        double y=a.y();
        slab(81.4,a.z()-.015,103.7,27.06,y,p.stone);
        slab(96.42,24.22,119.39,28.57,y,p.wall);
        slab(107.7,27.94,120.42,41.89,y,p.stone);
        for(double t:new double[]{108.38,119.84})glass(t-.12,31.17,t+.12,41.64,y,y+4.24);
        roof(106.8,31.03,121.47,42.31,y+4.24,3.48,false,10);
        lounge(113.92,y,39.03,2.55);
        for(double u:new double[]{97.86,105.4,116.5})tree(u,G,20.84,1.37);
        at(x,y,25.13);at(113.5,y,25.13);at(113.5,y,36.05);
        gate(e-6.4,G,4);
    }
    private void three(){
        double x=106.2;
        slab(99.58,-10.66,112.56,-5.8,G,p.stone);
        at(x,G,0);at(x,G,-10.27);
        Point a=stair(x,-10.67,G,0,-1,7,-1,3.86);
        double y=a.y();
        slab(91.1,-24.52,115.7,a.z()+.021,y,p.stone);
        at(x,y,-22.1);at(95.41,y,-22.1);at(95.41,y,-24.08);
        Point c=stair(95.41,-24.50,y,0,-1,10,1,3.62);
        double h=c.y();
        slab(89.2,-42.55,104.1,c.z()+.012,h,p.wall);
        for(double u:new double[]{89.32,103.66})earth(u-.21,-42.42,u+.21,-33.31,h);
        roof(88.87,-43.19,104.47,-37.38,h+3.47,2.18,true,7);
        wall(89.47,-42.56,89.96,-37.5,h,h+3.47,p.wall);
        wall(103.45,-42.56,103.94,-37.49,h,h+3.47,p.wall);
        lounge(96.41,h,-41.03,2.19);
        at(95.41,h,-37.72);
        gate(e-5.7,G,0);
    }
    private void cave(){
        double x=130.9;
        slab(125.36,-10.81,136.18,-5.9,G,p.wall);
        at(x,G,0);at(x,G,-10.34);
        Point a=stair(x,-10.78,G,0,-1,13,1,4.13);
        double y=a.y();
        slab(121.68,-39.55,139.42,a.z()+.02,y,p.stone);
        earth(119.68,-40.01,123.08,-21.91,y);
        earth(138.38,-40.01,141.58,-21.91,y);
        for(double q:new double[]{-24.21,-30.11,-36.08}){
            arch(x,q,y,126.7,135.1,4.78,false);
            roof(123.84,q-2.77,137.9,q+2.68,y+4.76,2.32,true,9);
            lamp(126.74,y+3.63,q-.27,.36);
        }
        slab(124.1,-47.89,137.99,-39.55,y,p.wall);
        edge(123.98,-47.78,138.11,-47.63,y);
        lounge(128.19,y,-45.01,2.1);
        at(x,y,-42.35);
        gate(e-6.38,G,3);
    }
    private void waterhouse(){
        double x=104.27;
        slab(97.30,6.00,111.2,9.58,G,p.wall);
        at(x,G,0);at(x,G,9.14);
        Point a=stair(x,9.56,G,0,1,9,-1,4.61);
        double y=a.y();
        slab(85.53,a.z()-.017,118.08,50.07,y,p.wall);
        pool(87.41,22.86,101.30,45.17,y);
        pool(107.42,23.65,115.52,42.54,y);
        roof(88.41,37.25,116.47,49.53,y+4.63,3.02,true,10);
        for(double k:new double[]{88.8,116.05}){
            glass(k-.12,38.14,k+.13,48.44,y,y+4.39);
            wall(k-.32,43.7,k+.32,44.4,-7.1,y+4.56,p.stone);
        }
        for(double k:new double[]{91.55,112.12}){
            earth(k-.9,47.43,k+.91,49.05,y);
            lounge(k,y,47.89,1.18);
        }
        for(double q:new double[]{25.7,32.8,40.77})lamp(107.2,y+.72,q,.24);
        at(x,y,44.9);
        gate(e-6.04,G,1);
    }
    private void grid(){
        double x=133.2;
        slab(128.96,5.83,137.62,9.92,G,p.wall);
        at(x,G,0);at(x,G,9.47);
        Point a=stair(x,9.87,G,0,1,10,1,4.0);
        double y=a.y();
        slab(123.04,a.z()-.01,143.19,29.84,y,p.stone);
        slab(105.29,25.66,136.41,31.88,y,p.wall);
        slab(105.29,29.9,122.12,39.97,y,p.wall);
        for(double u:new double[]{108.7,142.64}){
            for(double q:new double[]{23.11,37.21}){
                double z=q<25?q-3.1:q+4.12;
                slab(u-7.15,z-3.96,u+6.63,z+4.60,y-.66,p.stone);
                roof(u-7.51,z-4.39,u+7.01,z+4.96,y+2.95+((int)(u+q)%2)*.71,2.19,q<25,7);
                wall(u-7.41,z-3.79,u-7.16,z+4.49,y-.66,y+3.25,p.wall);
            }
        }
        at(x,y,27.20);at(112.7,y,27.2);at(112.7,y,36.9);
        gate(e-6.54,G,2);
    }
    private void drive(){
        double x=155.8;
        slab(149,5.79,162.58,12.87,G,p.wall);
        at(x,G,0);at(x,G,12.42);
        Point a=stair(x,12.87,G,0,1,16,1,5.04);
        double y=a.y();
        slab(142.42,a.z()-.01,165.22,39.09,y,p.stone);
        at(x,y,33.17);at(143.20,y,33.17);
        Point h=stair(142.81,33.17,y,-1,0,12,1,4.83);
        double hi=h.y();
        slab(103.2,25.87,h.x()+.019,41.72,hi,p.wall);
        slab(104.37,34.74,127.56,62.25,hi,p.stone);
        edge(103.3,26.01,124.89,26.16,hi);
        edge(103.3,41.45,118.74,41.60,hi);
        edge(120.43,41.45,124.89,41.60,hi);
        roof(103.17,44.2,127.79,62.79,hi+4.83,3.33,false,9);
        for(double q:new double[]{44.5,62.11})wall(103.3,q-.17,104.46,q+.19,hi,hi+4.82,p.wall);
        for(double k:new double[]{107.27,124.7})earth(k-.96,56.9,k+1.02,59.57,hi);
        for(double k:new double[]{110.8,122.18})lounge(k,hi,58.42,1.64);
        at(119.56,hi,33.17);at(119.56,hi,53.16);
        gate(e-7.7,G,3);
    }
}
