package rail380.app;

import java.util.ArrayList;
import java.util.List;
import rail380.app.LocalStation.*;

/**
 * Twenty individual site plans. Shared carpentry methods are building parts,
 * not whole templates: each plan determines its own routes and solids.
 * Rail access and ticketing are kept on the fixed, interoperable exchange hall.
 */
final class StationDistrict {
    private StationDistrict(){}
    private static final Design[] PLANS={
        new Design("青石田陌","街阶半腰接低台集场；木梁横越通透候车棚，沿田陌回廊进站。",98),
        new Design("晓岭层阁","高侧台接望岭折廊，三个错高坡屋依山势排开；进站厅从高窗见山。",141),
        new Design("桃坞双廊","半坡落座处回望桃庭；双候车翼错开成夹巷，长天窗把两院接成穿堂。",127),
        new Design("白马重门","面向南台的重门之后，白墙夹住宽顶候车大殿；横向抬梁让中轴有全宽视野。",137),
        new Design("石桥折巷","低阶驳岸连折巷，乌瓦与升阶白墙围住两个不同尺度的候车间。",119),
        new Design("清川水院","低部临水台和上部双池不等高；青瓦水殿下穿过庭院，候车厅的双脊与水面相望。",153),
        new Design("龙眠观山","山侧台、可登望山楼、候车厅偏置重阁从低到高展开，而非一排同高的柱廊。",171),
        new Design("疏林列院","候车与休息分在三座梳齿长屋，进站檐口留缝；半坡小座台朝向疏林。",113),
        new Design("文华三进","从石台入前庭，过横向天窗厅再转入候车间，三个不同高度的屋顶对应三进。",157),
        new Design("孔城会馆","砖台、内街与木会馆前后相接，进站厅取暖、候车，靠砖墙收住横廊。",136),
        new Design("双港对殿","低码头、对置双殿和上部桥脊；两条不同候车翼各有天光，中轴不被排柱切断。",166),
        new Design("练潭月廊","先到潭边低岸，过月门与错向候车厅；月窗顶与横铺雨廊相接。",139),
        new Design("桐荫书苑","书院低廊拥抱两间静室，通站厅纵脊高起；阶上小坐台向内院望树。",124),
        new Design("朱阙广场","石台远望双阙，入双重礼厅再到大梁候车殿；暖灯和层门纵向组织公共空间。",193),
        new Design("宜台三湾","半阶眺台连接三个不同进深的候车凹间，台边放低，中心开高。",126),
        new Design("红岩台馆","砖台贴地盘起，侧阶可休停；用厚垣和大斜顶统领可登红岩馆和运营厅。",160),
        new Design("新城五进","沿街侧下台回看白墙城阙，五进由两间可入城房展开至最后一重大殿。",195),
        new Design("临水远亭","从低水台望向临水挑廊与可登远亭；进站暖厅和通风候车廊并排而不重样。",129),
        new Design("长原棋庭","半阶棋台、四个错顶院格和中央过厅串成十字动线，候车区沿两侧展开。",161),
        new Design("大观回廊","错层前台引到大回廊；通高十字天窗让两翼厅与站台方向都清楚可见。",190)
    };
    private static int plan(int station){
        if(station>=1&&station<=9)return station; // 晓、桃溪、白马…孔城
        if(station==10)return 0; // 青石
        if(station>=12&&station<=21)return station-2;
        return Math.floorMod(station,PLANS.length);
    }
    static Design design(int station){return PLANS[plan(station)];}
    static void build(LocalStation.Builder b){ new District(b).build(); }

    private enum Roof { GABLE, HIP, WING, HIGH, STACK, FAN }
    private enum Shell { OPEN, TIMBER, BRICK, GLAZED }
    private static final int WALNUT=0x493230,JASPER=0x74513D,PLASTER=0xE7DDC5,FAIR=0xF1E1B8,
        GOLD=0xBB985E,GLASS=0x799397, CLAY=0x9C7460, GREEN=0x5C7253, BLUESTONE=0x68777D,
        PILASTER=0x999181, DARK=0x232B2C;

    private static final class District {
        final LocalStation.Builder b;
        final double edge;
        final int ka,brick,paving,roof,green;
        final ArrayList<Point> tour=new ArrayList<>();
        District(LocalStation.Builder b){
            this.b=b;edge=b.edge;
            ka=b.trim;roof=b.tile;
            brick=switch(b.terrain){case WATER->0x9AA7A7;case FOREST->0xA19B82;case HILLS->0xA18A76;case PLAIN->0xAEA493;};
            paving=switch(b.terrain){case WATER->0xA8B0A8;case FOREST->0xA29D83;case HILLS->0xAA9981;case PLAIN->0xADA794;};
            green=switch(b.terrain){case HILLS->0x668350;case WATER->0x648781;case FOREST->0x465C40;case PLAIN->GREEN;};
        }
        void put(double x,double y,double z,double X,double Y,double Z,int rgb,boolean solid,Part p){
            if(x<X-1e-8&&y<Y-1e-8&&z<Z-1e-8)b.box(x,y,z,X,Y,Z,rgb,solid,p);
        }
        void deck(double x,double X,double z,double Z){
            if(x>=X||z>=Z)return;
            put(x,.70,z,X,1.11,Z,paving,true,Part.WALKABLE);
            put(x,-.29,z,X,.70,Z,brick,true,Part.WALL);
            b.clear(x,z,X,Z,-.28,3.26);
        }
        void axis(double ca,double cb,double width){
            deck(ca,cb,-width,width);
            for(double lateral:new double[]{-2.7,2.7}){
                put(ca,1.11,lateral-.032,cb,1.125,lateral+.032,GOLD,false,Part.MARKING);
                put(ca,1.11,lateral-.39,cb,1.125,lateral-.34,PLASTER,false,Part.MARKING);
            }
            for(int i=0;i<(cb-ca)/8;i++){
                double x=ca+3+i*8;
                put(x,1.11,-.16,x+.24,1.128,.16,PLASTER,false,Part.MARKING);
            }
            piers(ca+4,cb-4,-width+1.1,width-1.1,12);
        }
        void piers(double x,double X,double z,double Z,double pitch){
            if(X<x||Z<z)return;
            // Below the path these are revetments, not single thin legs.
            // Stone courses only control collision in their own footprint;
            // terrain clearance still uses the walking surface/headroom.
            boolean pond=b.terrain==Terrain.WATER||plan(b.index)==5||plan(b.index)==11||plan(b.index)==17;
            boolean hill=b.terrain==Terrain.HILLS||plan(b.index)==6||plan(b.index)==15;
            for(double q:new double[]{z,Z}){
                double w=hill?1.15:pond?.78:.98;
                if(X-x>2){
                    put(x-.74,-1.45,q-w-.18,X+.74,-.28,q+w+.18,brick,true,Part.WALL);
                    if(hill||!pond)put(x-.71,-3.9,q-w,X+.71,-1.43,q+w,brick-0x0A0906,true,Part.WALL);
                    put(x-.87,-.76,q-w-.31,X+.87,-.38,q+w+.31,PILASTER,true,Part.EAVE);
                }
                double spacing=pond?pitch*.87:pitch*1.22;
                for(double p=x;p<=X+.12;p+=spacing){
                    double n=hill?Math.max(1.7,Math.min(3.1,spacing*.23)):pond?1.45:2.49;
                    put(p-n,-80,q-w,p+n,-1.40,q+w,brick-0x080602,true,Part.WALL);
                    put(p-n-.27,-5.48,q-w-.19,p+n+.27,-4.66,q+w+.22,PILASTER,true,Part.WALL);
                    if(hill||!pond)put(p-n-1.08,-6.96,q-w-.40,p+n+1.08,-5.45,q+w+.40,brick,true,Part.WALL);
                }
            }
        }
        void add(double x,double z){tour.add(new Point(x,1.11,z));}
        void tour(double x,double z){
            // One fully open physical connection between the road and its selected hall.
            add(x,0);
            add(x,z);
        }
        void connector(double x,double z){
            if(z>=0)deck(x-3.14,x+3.14,5.25,z+.55);
            else deck(x-3.14,x+3.14,z-.55,-5.25);
        }
        void pillar(double x,double z,double h,double w){
            put(x-w*.73,1.10,z-w*.73,x+w*.73,1.61,z+w*.73,brick,true,Part.COLUMN);
            put(x-w*.51,1.61,z-w*.51,x+w*.51,h-.59,z+w*.51,ka,true,Part.COLUMN);
            put(x-w*.77,h-.66,z-w*.67,x+w*.77,h-.39,z+w*.67,WALNUT,true,Part.EAVE);
            put(x-w*1.02,h-.44,z-w*.81,x+w*1.02,h-.22,z+w*.81,JASPER,true,Part.EAVE);
            put(x-w*1.23,h-.28,z-w*.96,x+w*1.23,h-.01,z+w*.96,GOLD,true,Part.EAVE);
        }
        void routineLights(double x,double X,double z,double Z,double h,int interval){
            for(double p=x+2;p<X-1;p+=interval)for(double q:new double[]{z+.5,Z-.5}){
                put(p-.07,h-.6,q-.07,p+.07,h+.01,q+.07,WALNUT,true,Part.LIGHT);
                put(p-.31,h-1.14,q-.25,p+.31,h-.66,q+.25,FAIR,true,Part.LIGHT);
                put(p-.39,h-1.24,q-.29,p+.39,h-1.10,q+.29,ka,true,Part.LIGHT);
            }
        }
        void wallLong(double x,double X,double z,double h,Shell style){
            if(X-x<.09||style==Shell.OPEN)return;
            if(style==Shell.BRICK){
                put(x,1.11,z-.16,X,h-.44,z+.17,PLASTER,true,Part.WALL);
                put(x,1.11,z-.20,X,1.96,z+.21,brick,true,Part.WALL);
                put(x,h-1.10,z-.21,X,h-.84,z+.21,ka,true,Part.WALL);
                return;
            }
            double sill=style==Shell.GLAZED?1.63:2.30;
            put(x,1.11,z-.16,X,sill,z+.17,brick,true,Part.WALL);
            put(x,sill,z-.086,X,h-1.09,z+.087,GLASS,true,Part.GLASS);
            put(x,h-1.09,z-.155,X,h-.44,z+.151,PLASTER,true,Part.WALL);
            double reach=style==Shell.GLAZED?8.6:5.15;
            for(double p=x+.22;p<X-.20;p+=reach){
                put(p-.052,sill,z-.12,p+.065,h-1.09,z+.12,ka,true,Part.WALL);
            }
            if(style==Shell.TIMBER){
                put(x,sill+.47,z-.138,X,sill+.53,z+.137,GOLD,true,Part.WALL);
                put(x,h-1.82,z-.136,X,h-1.75,z+.138,ka,true,Part.WALL);
            }
        }
        void wallShort(double x,double z,double Z,double h,Shell style){
            if(style==Shell.OPEN)return;
            put(x-.15,1.11,z,x+.15,style==Shell.BRICK?h-.43:2.17,Z,PLASTER,true,Part.WALL);
            if(style!=Shell.BRICK){
                put(x-.07,2.17,z,x+.073,h-.98,Z,GLASS,true,Part.GLASS);
                put(x-.17,h-.98,z,x+.17,h-.44,Z,PLASTER,true,Part.WALL);
                for(double q=z+1.18;q<Z-.19;q+=6.65)
                    put(x-.11,2.17,q-.055,x+.11,h-.98,q+.055,ka,true,Part.WALL);
            }
            put(x-.20,1.11,z,x+.20,1.48,Z,brick,true,Part.WALL);
        }
        void cheek(double a,double c,double v,double h){
            put(a,1.11,v-.145,c,h-.18,v+.145,ka,true,Part.COLUMN);
        }
        /** Enclosed halls have a 4.60 m actual door facing the spine. Open
         * colonnades need no wall planes. Seats are kept clear of the door. */
        double hall(double x,double X,int side,double inner,double outer,double h,double rise,Roof r,Shell shell){
            double z=Math.min(side*inner,side*outer),Z=Math.max(side*inner,side*outer);
            double t=(x+X)*.5,near=side*inner,far=side*outer;
            deck(x-.71,X+.71,z-.72,Z+.72);
            connector(t,near);
            // Near façade has a continuous public stoop with two ends, so a
            // perpendicular court does not turn the entrance into a blind alley.
            if(side>0)deck(x-1.9,X+1.85,near-3.1,near+.20);
            else deck(x-1.9,X+1.85,near-.20,near+3.1);
            connector(x-.9,near-side*1.0);
            connector(X+.9,near-side*1.0);
            piers(x+1.3,X-1.2,z+1.1,Z-1.1,11.8);
            double door=principalHall(x,X)?Math.min(4.78,(X-x)*.165):2.30;
            wallLong(x,X,far,h,shell);
            wallLong(x,t-door,near,h,shell);
            wallLong(t+door,X,near,h,shell);
            wallShort(x,z,Z,h,shell);
            wallShort(X,z,Z,h,shell);
            if(shell!=Shell.OPEN){
                cheek(t-door-.08,t-door+.08,near,h);
                cheek(t+door-.08,t+door+.08,near,h);
                boolean formal=door>2.31;
                double lintel=formal?Math.min(6.40,h-1.28):4.31;
                put(t-door,lintel,near-.135,t+door,h-.39,near+.135,brick,true,Part.WALL);
                put(t-door+.11,formal?lintel-.44:3.52,near-.13,t+door-.11,formal?lintel-.15:3.79,near+.13,ka,true,Part.EAVE);
                if(formal){
                    Dress material=SIGNATURE[plan(b.index)].color();
                    for(double k:new double[]{t-door,t+door})joinery(k,near,lintel-.30,.68,material);
                    put(t-door-.12,lintel+.15,near-.26,t+door+.12,lintel+.27,near+.26,material.color,true,Part.EAVE);
                }
            }
            // Columns support a pair of visible beams, never the door’s throat.
            double step=(X-x)/Math.max(2,Math.round((X-x)/((X-x)>38?14.2:10.6)));
            for(double p=x+.75;p<X;p+=step){
                if(Math.abs(p-t)>door+.49)pillar(p,near,h,.41);
                pillar(p,far,h,.49);
            }
            pillar(X-.45,near,h,.41);pillar(X-.45,far,h,.49);
            for(double q:new double[]{z+.27,Z-.27}){
                put(x-.41,h-.58,q-.19,X+.41,h-.34,q+.19,WALNUT,true,Part.EAVE);
                put(x-.42,h-.35,q-.25,X+.42,h-.12,q+.25,ka,true,Part.EAVE);
            }
            for(double p=x+Math.min(5.25,step*.5);p<X-.24;p+=Math.max(6.9,step)){
                put(p-.14,h-.28,z-.33,p+.14,h-.008,Z+.33,JASPER,true,Part.EAVE);
            }
            // A long building's ridge must follow its longer dimension, so the
            // transverse rise is over the short span, not a nearly flat long shed.
            boolean cross=(Z-z)<(X-x)*.98;
            double visualRise=Math.max(rise,Math.min((38-h)*.58,Math.min(X-x,Z-z)*.228));
            if(!signatureHall(x,X,z,Z,h,visualRise,cross))
                modeRoof(x-1.10,X+1.10,z-1.07,Z+1.07,h,visualRise,r,cross);
            if(shell==Shell.BRICK)horsehead(x,X,z,Z,h,visualRise,cross);
            routineLights(x,X,z,Z,h-.42,X-x>30?14:9);
            for(double p=x+2.6;p<X-1.5;p+=6.4){
                if(Math.abs(p-t)<2.9)continue;
                b.bench(p,far-side*1.58,p<t?1:-1);
            }
            if(principalHall(x,X))craftInterior(x,X,near,far,h,side);
            b.clear(x-.72,z-.72,X+.72,Z+.72,-.28,h+.19);
            String use=switch(shell){
                case OPEN->"休憩亭";
                case TIMBER->"地方展廊";
                case BRICK->"城市会客厅";
                case GLAZED->"候车附厅";
            };
            b.rooms.add(new Room(use,b.ground(t,near),b.ground(t,near+side*1.80)));
            if(shell!=Shell.OPEN)b.sign(Spot.GALLERY,t,door>2.31?Math.min(6.40,h-1.28)-.28:3.65,
                                  near-side*.276,0,-side,3.56,.45,use);
            return t;
        }
        void horsehead(double x,double X,double z,double Z,double h,double rise,boolean cross){
            // Hui-style fire gables with three setbacks and dark caps. Each
            // gable lies at the ends of the main ridge, rather than floating.
            double a=cross?z:x,c=cross?Z:X,edge=cross?x:z,last=cross?X:Z;
            for(double v:new double[]{edge-.12,last+.12}){
                for(int i=0;i<4;i++){
                    double e=(c-a)*i*.086,lo=a+e,hi=c-e;
                    double y0=h-.54+(i==0?0:rise*(i*.225-.14));
                    double y1=h+rise*(.13+i*.225);
                    oriented(lo,v-.16,y0,hi,v+.16,y1,PLASTER,Part.WALL,cross);
                    oriented(lo-.17,v-.24,y1-.06,hi+.17,v+.24,y1+.12,roof,Part.EAVE,cross);
                }
            }
            b.clear(x-.39,z-.39,X+.39,Z+.39,h-.6,h+rise*.81+.36);
        }
        void upperShell(double a,double c,double z,double Z,double y,double H,int rgb){
            // Structure below a clerestory, not an invisible fill across the visitable lower hall.
            put(a,y,z,c,H,z+.16,rgb,true,Part.WALL);put(a,y,Z-.16,c,H,Z,rgb,true,Part.WALL);
            put(a,y,z,a+.16,H,Z,rgb,true,Part.WALL);put(c-.16,y,z,c,H,Z,rgb,true,Part.WALL);
        }
        /** Roof orientation follows each hall, not the cardinal station orientation. */
        void modeRoof(double x,double X,double z,double Z,double y,double rise,Roof r,boolean cross){
            boolean hip=r!=Roof.GABLE;
            boxRoof(x,X,z,Z,y,rise,r,hip,cross);
            if(r==Roof.HIGH||r==Roof.STACK){
                double dx=(X-x)*(r==Roof.HIGH?.24:.19),dz=(Z-z)*(r==Roof.HIGH?.19:.22);
                double q=y+rise*.67;
                upperShell(x+dx,X-dx,z+dz,Z-dz,y+.65,q+1.02,PLASTER);
                boxRoof(x+dx-.48,X-dx+.48,z+dz-.51,Z-dz+.51,q+.37,rise*.60,Roof.HIP,true,cross);
            }
            if(r==Roof.FAN){
                double dx=(X-x)*.21,dz=(Z-z)*.24;
                boxRoof(x+dx,X-dx,z+dz,Z-dz,y+rise*.59,rise*.72,Roof.WING,true,!cross);
            }
        }
        void oriented(double a,double b0,double y,double c,double d,double Y,int color,Part p,boolean cross){
            if(cross)put(b0,y,a,d,Y,c,color,true,p);
            else put(a,y,b0,c,Y,d,color,true,p);
        }
        void boxRoof(double x,double X,double z,double Z,double y,double rise,Roof r,boolean hip,boolean cross){
            double a=cross?z:x,c=cross?Z:X,b0=cross?x:z,d=cross?X:Z;
            int steps=r==Roof.WING?9:7;
            double inset=hip?Math.min((d-b0)*.20,(c-a)*.23):0;
            double mid=(a+c)*.5,w=(c-a)*.5;
            oriented(a,b0,y-.11,c,d,y+.012,roof,Part.ROOF,cross);
            for(int i=0;i<steps;i++){
                double t=i/(double)steps,t1=(i+1)/(double)steps;
                double zf=hip?inset*t:0,tmp=hip?Math.min(inset*(t+1.0/steps),inset):0;
                double y0=y+rise*((r==Roof.WING?.19:.41)*t+(r==Roof.WING?.81:.59)*t*t);
                double y1=y+rise*((r==Roof.WING?.19:.41)*t1+(r==Roof.WING?.81:.59)*t1*t1)+.085;
                int clay=(i%3==1?roof+0x030303:roof);
                oriented(a+w*t,b0+zf,y0,a+w*t1+.018,d-zf,y1,clay,Part.ROOF,cross);
                oriented(c-w*t1-.018,b0+zf,y0,c-w*t,d-zf,y1,clay,Part.ROOF,cross);
                if(hip){
                    oriented(a+w*t1-.025,b0+zf,y0+.016,c-w*t1+.025,b0+tmp+.021,y1,clay,Part.ROOF,cross);
                    oriented(a+w*t1-.025,d-tmp-.021,y0+.016,c-w*t1+.025,d-zf,y1,clay,Part.ROOF,cross);
                }
            }
            oriented(mid-.13,b0+inset*.91,y+rise-.02,mid+.13,d-inset*.91,y+rise+.26,WALNUT,Part.EAVE,cross);
            for(double e:new double[]{a,c}){
                oriented(e-.16,b0-.045,y-.11,e+.16,d+.045,y+.121,ka,Part.EAVE,cross);
                oriented(e-.17,b0+.07,y+.11,e+.17,d-.07,y+.176,GOLD,Part.EAVE,cross);
                if(hip)for(double v:new double[]{b0,d})for(int i=0;i<3;i++){
                    double m=e+(e==a?1:-1)*i*.28,n=v+(v==b0?1:-1)*i*.29,h=y+(.24-i*.078);
                    oriented(m-.13,n-.14,h,m+.13,n+.14,h+.28,ka,Part.EAVE,cross);
                }
            }
            // Clear the roof's actual footprint through its peak. Do not fill below it.
            b.clear(x,z,X,Z,y-.13,y+rise+.32);
        }
        // Face proportions and construction layers for the four demonstration
        // districts. Every visible post, floor, roof and bracket here is real
        // station geometry, not a special render path.
        private record Dress(int wood,int dark,int tile,int seam,int color,int footing){}
        private static final Dress WATER_DRESS=new Dress(0x755751,0x3B3436,0x345C63,0x436E72,0xA9CCBB,0x919F98);
        private static final Dress MOUNTAIN_DRESS=new Dress(0x8E4B36,0x54382C,0x3E4840,0x536352,0xD5A76C,0x8B8174);
        private static final Dress CEREMONY_DRESS=new Dress(0x9D3E36,0x693029,0x304E58,0x456B70,0xD3A463,0xB7AC98);
        private static final Dress CITY_DRESS=new Dress(0x873C39,0x492D30,0x494456,0x605169,0xBF8977,0xAC9B92);

        void crest(double x,double X,double z,double Z,double e,double r,double sweep, Dress m){
            // Segmented concave flank; outer ends ramp upward and fan outward.
            // Roof is closed with a thin deck, not a solid invisible wedge.
            double h=(X-x)*.5, mid=(x+X)*.5, q=(Z-z)*.135;
            put(x+.06,e-.13,z+.08,X-.06,e+.01,Z-.08,m.dark,true,Part.ROOF);
            for(int i=0;i<11;i++){
                double u=i/11.0,v=(i+1)/11.0;
                double a=e+r*(.19*u+.81*u*u),c=e+r*(.19*v+.81*v*v);
                double end=q*Math.pow(u,.78);
                int shade=i%4==1?m.seam:m.tile;
                put(x+h*u,a,z+end,x+h*v+.024,c+.125,Z-end,shade,true,Part.ROOF);
                put(X-h*v-.024,a,z+end,X-h*u,c+.125,Z-end,shade,true,Part.ROOF);
                // Sloping exposed hip ends, instead of floating rectangular corners.
                double j=q*Math.pow(v,.78);
                put(x+h*v-.03,a,z+end,X-h*v+.03,c+.124,z+j+.02,shade,true,Part.ROOF);
                put(x+h*v-.03,a,Z-j-.02,X-h*v+.03,c+.124,Z-end,shade,true,Part.ROOF);
            }
            for(double a:new double[]{x,X}){
                boolean toward=a==X;
                put(a-.23,e-.26,z+.09,a+.23,e+.045,Z-.09,m.dark,true,Part.EAVE);
                put(a-.18,e+.03,z+.12,a+.18,e+.135,Z-.12,m.color,true,Part.EAVE);
                put(a-.29,e+.132,z+.15,a+.29,e+.29,Z-.15,m.seam,true,Part.EAVE);
                for(int side:new int[]{-1,1}){
                    double t=side<0?z:Z;
                    for(int i=0;i<6;i++){
                        double f=i/6.0,g=(i+1)/6.0,a1=t+side*1.62*f,a2=t+side*1.62*g;
                        double ex=a+(toward?1:-1)*.59*g;
                        double y1=e+.27+sweep*f*f,y2=e+.48+sweep*g*g;
                        put(Math.min(a,ex)-.21,y1,Math.min(a1,a2)-.07,Math.max(a,ex)+.21,y2,Math.max(a1,a2)+.07,m.seam,true,Part.EAVE);
                        put(ex-.18,y2-.06,Math.min(a1,a2)-.06,ex+.18,y2+.08,Math.max(a1,a2)+.06,m.color,true,Part.EAVE);
                    }
                }
            }
            put(mid-.18,e+r-.03,z+q-.64,mid+.18,e+r+.35,Z-q+.64,m.dark,true,Part.EAVE);
            put(mid-.11,e+r+.35,z+q-.58,mid+.11,e+r+.45,Z-q+.58,m.color,true,Part.EAVE);
            for(double s:new double[]{z+q-.60,Z-q+.60}){
                put(mid-.29,e+r+.12,s-.34,mid+.29,e+r+.56,s+.34,m.seam,true,Part.EAVE);
                put(mid-.17,e+r+.53,s-.21,mid+.17,e+r+.94,s+.21,m.color,true,Part.EAVE);
            }
            b.clear(x-.87,z-1.67,X+.87,Z+1.67,e-.28,e+Math.max(r+.98,sweep+.59));
        }

        void curved(double x,double X,double z,double Z,double e,double r,double sweep,Dress m,boolean ridgeX){
            if(!ridgeX){crest(x,X,z,Z,e,r,sweep,m);return;}
            // Make the identical carpentry run along the other building axis.
            // Only this batch and its excavation records are transformed.
            int start=b.boxes.size(),cuts=b.clearances.size();
            crest(z,Z,x,X,e,r,sweep,m);
            for(int j=start;j<b.boxes.size();j++){
                Box p=b.boxes.get(j);
                b.boxes.set(j,new Box(p.z0(),p.y0(),p.x0(),p.z1(),p.y1(),p.x1(),p.rgb(),p.solid(),p.part()));
            }
            for(int j=cuts;j<b.clearances.size();j++){
                Clearance p=b.clearances.get(j);
                b.clearances.set(j,new Clearance(p.z0(),p.x0(),p.z1(),p.x1(),p.floor(),p.top()));
            }
        }
        private record Character(double x,int profile,double lift,double flare,Dress color){}
        // Indexed by authored district rather than by generated place name.
        // Each specification points to an actual commissioned hall in that plan.
        private static final Character[] SIGNATURE={
            new Character(61,0,1.19,.61,MOUNTAIN_DRESS),  // market: low ridge with ventilated ends
            new Character(72,1,1.05,.79,MOUNTAIN_DRESS),  // mountains: tall daylight lantern
            new Character(61,2,1.07,.93,CITY_DRESS),     // orchards: two crossing pavilions
            new Character(63,1,1.15,1.08,CEREMONY_DRESS),// white horse: formal raised hall
            new Character(76,0,1.08,.30,WATER_DRESS),    // lime walls, suppressed dark eaves
            new Character(63,3,1.29,.98,WATER_DRESS),    // parallel reflected ridges
            new Character(62,4,1.16,1.33,MOUNTAIN_DRESS),// split profile echoes hill
            new Character(65,0,1.22,.63,MOUNTAIN_DRESS), // compressed roof in open forest
            new Character(119,1,1.19,.97,CITY_DRESS),    // civic portal below daylight roof
            new Character(62,0,1.23,.40,CITY_DRESS),     // dominance of stepped lime walls
            new Character(76,3,1.20,1.23,WATER_DRESS),   // pavilion one of opposite harbor halves
            new Character(93,2,1.05,.99,WATER_DRESS),    // moon court: perpendicular turn
            new Character(63,0,1.28,.55,MOUNTAIN_DRESS), // academy: high single quiet ridge
            new Character(126,1,1.11,1.39,CEREMONY_DRESS), // interior hall behind arrival
            new Character(70,2,1.14,.80,CITY_DRESS),     // three bays follow different directions
            new Character(79,0,1.09,.78,MOUNTAIN_DRESS), // low line above the brick base
            new Character(109,1,1.23,.96,CITY_DRESS),    // fifth-court formal hall
            new Character(95,2,1.12,.72,WATER_DRESS),    // out over water
            new Character(99,3,1.19,.96,MOUNTAIN_DRESS), // equal offset ridge squares
            new Character(127,4,1.17,1.48,CEREMONY_DRESS)// grand return: crest on crest
        };
        boolean principalHall(double x,double X){
            int type=plan(b.index);
            return Math.abs(x-SIGNATURE[type].x())<.001 && (type!=16||Math.abs(X-159)<.01);
        }

        void craftInterior(double x,double X,double near,double far,double h,int side){
            int ord=plan(b.index);
            Dress m=SIGNATURE[ord].color();
            double t=(x+X)*.5, interior=near+(far-near)*.55;
            double y=h-1.32;
            // The quiet middle bay has deliberate negative space. Beams and
            // pendants frame its approach but don't introduce new collisions
            // below the headroom. The settings change the bay's spatial rhythm.
            double window=(X-x)*.17;
            for(int k=-1;k<=1;k++){
                double p=t+k*window,q=interior+side*(k==0?0:(ord%3-1)*1.08);
                put(p-.15,y-.15,Math.min(near,far)+.34,p+.15,y+.14,Math.max(near,far)-.34,m.dark,true,Part.EAVE);
                if(h>8.1||h>=6.45&&k==0)pendent(p,q,Math.max(6.02,y),.38+.05*(ord%4),m);
                joinery(p,near+side*.62,y,.60,m);
            }
            double a=t-Math.min(8.6,(X-x)*.29),c=t+Math.min(8.6,(X-x)*.29);
            double q=far-side*4.23;
            // Three restrained court motifs double as useful indoor landmarks:
            // seats, an open reading alcove, or a raised planted window ledge.
            if(m==WATER_DRESS){
                for(double u:new double[]{a,c}){
                    put(u-1.46,1.11,q-.42,u+1.46,1.48,q+.42,m.footing,true,Part.FURNITURE);
                    put(u-1.49,1.48,q-.46,u+1.49,1.62,q+.46,m.wood,true,Part.FURNITURE);
                    put(u-1.38,1.62,q+side*.34-.038,u+1.38,1.92,q+side*.34+.038,m.seam,true,Part.FURNITURE);
                }
            }else if(m==MOUNTAIN_DRESS){
                for(double u:new double[]{a,c}){
                    stoneSeat(u-.91,u+.91,q);
                    put(u-.64,1.61,q+side*.47-.21,u+.64,1.86,q+side*.47+.21,m.wood,true,Part.FURNITURE);
                }
            }else if(m==CITY_DRESS){
                double a0=(ord%2==0?a:c);
                put(a0-1.1,1.11,q-.73,a0+1.1,1.45,q+.73,m.footing,true,Part.FURNITURE);
                put(a0-1.03,1.45,q-.66,a0+1.03,1.66,q+.66,m.wood,true,Part.FURNITURE);
                for(double u:new double[]{a0-.72,a0+.61})
                    put(u-.15,1.66,q-.21,u+.15,1.91,q+.24,m.color,true,Part.LANDSCAPE);
            }else{
                for(double u:new double[]{a,c})galleryLamp(u,q,3.45,m);
            }
        }

        boolean signatureHall(double x,double X,double z,double Z,double e,double r,boolean alongX){
            int ord=plan(b.index);
            var q=SIGNATURE[ord];
            if(!principalHall(x,X))return false;
            double a=x-1.25,c=X+1.25,f=z-1.21,g=Z+1.21;
            Dress m=q.color(); double rise=r*q.lift(),sweep=q.flare();
            // Remove a redundant old wall-adjacent cornice: the replacement
            // farther out frames real eaves, rather than doubling every edge.
            switch(q.profile()){
                case 0 -> curved(a,c,f,g,e,rise,sweep,m,alongX);
                case 1 -> {
                    curved(a,c,f,g,e,rise,sweep,m,alongX);
                    double ax=(X-x)*.21,az=(Z-z)*.23,h=e+rise*.69;
                    upperShell(x+ax,X-ax,z+az,Z-az,h-.9,h+1.68,m.dark);
                    for(double k:new double[]{x+ax-.03,X-ax+.03})ribbon(k,z+az,Z-az,h+.20,h+1.53,6,m,true);
                    curved(x+ax-.85,X-ax+.85,z+az-.93,Z-az+.93,h+1.65,rise*.57,sweep*.75,m,alongX);
                }
                case 2 -> {
                    curved(a,c,f,g,e,rise,sweep,m,alongX);
                    double dx=(X-x)*.24,dz=(Z-z)*.24;
                    curved(x+dx,X-dx,z+dz,Z-dz,e+rise*.59,rise*.63,sweep*.76,m,!alongX);
                }
                case 3 -> {
                    // Separated parallel upper spans over a common dry hall.
                    curved(a,c,f,g,e,rise*.78,sweep,m,alongX);
                    double dx=(X-x)*.14,dz=(Z-z)*.14,t=e+rise*.40,k=rise*.66;
                    if(alongX){
                        double h=(z+Z)*.5;
                        curved(x+dx,X-dx,z+dz,h-.27,t,k,sweep*.59,m,true);
                        curved(x+dx,X-dx,h+.29,Z-dz,t+.43,k*.85,sweep*.61,m,true);
                    }else{
                        double h=(x+X)*.5;
                        curved(x+dx,h-.27,z+dz,Z-dz,t,k,sweep*.59,m,false);
                        curved(h+.29,X-dx,z+dz,Z-dz,t+.43,k*.85,sweep*.61,m,false);
                    }
                }
                default -> {
                    // An offset taller folded ridge emerges toward the valley.
                    curved(a,c,f,g,e,rise*.86,sweep,m,alongX);
                    double dx=(X-x)*.19,dz=(Z-z)*.21,h=e+rise*.56;
                    double ax=x+dx,cx=X-dx,fz=z+dz,gz=Z-dz;
                    upperShell(ax,cx,fz,gz,h-.68,h+1.19,m.wood);
                    curved(ax-.52,cx+.53,fz-.56,gz+.57,h+1.20,rise*.61,sweep*.82,m,!alongX);
                }
            }
            return true;
        }

        void joinery(double x,double z,double top,double scale,Dress m){
            put(x-.43*scale,top-.43,z-1.23*scale,x+.43*scale,top-.19,z+1.23*scale,m.wood,true,Part.EAVE);
            put(x-1.04*scale,top-.25,z-.43*scale,x+1.04*scale,top-.03,z+.43*scale,m.wood,true,Part.EAVE);
            put(x-1.32*scale,top-.08,z-.66*scale,x+1.32*scale,top+.16,z+.66*scale,m.dark,true,Part.EAVE);
            for(double dz:new double[]{-.95,.95}){
                put(x-.53*scale,top-.28,z+(dz-.21)*scale,x+.53*scale,top+.12,z+(dz+.21)*scale,m.seam,true,Part.EAVE);
                put(x-.37*scale,top+.095,z+(dz-.13)*scale,x+.37*scale,top+.20,z+(dz+.13)*scale,m.color,true,Part.EAVE);
            }
        }
        void lacquerPost(double x,double z,double e,double k,Dress m){
            put(x-k*.81,1.11,z-k*.81,x+k*.81,1.63,z+k*.81,m.footing,true,Part.COLUMN);
            put(x-k*.66,1.63,z-k*.66,x+k*.66,1.83,z+k*.66,PLASTER,true,Part.COLUMN);
            put(x-k*.43,1.83,z-k*.43,x+k*.43,e-1.02,z+k*.43,m.wood,true,Part.COLUMN);
            put(x-k*.67,e-1.31,z-k*.67,x+k*.67,e-.94,z+k*.67,m.dark,true,Part.COLUMN);
            joinery(x,z,e-.72,k,m);
            joinery(x,z,e-.32,k*1.42,m);
        }
        void pendent(double x,double z,double e,double r,Dress m){
            put(x-.062,e-1.31,z-.062,x+.062,e-.61,z+.062,m.dark,true,Part.LIGHT);
            put(x-r*.80,e-2.6,z-r*.8,x+r*.8,e-1.39,z+r*.8,0xEEBA67,true,Part.LIGHT);
            put(x-r,e-2.28,z-r,x+r,e-1.67,z+r,0xFFD68B,true,Part.LIGHT);
            for(double y:new double[]{e-2.62,e-1.47})
                put(x-r*.94,y,z-r*.94,x+r*.94,y+.16,z+r*.94,m.wood,true,Part.LIGHT);
        }
        void ribbon(double x,double z,double Z,double low,double high,int n,Dress m,boolean glazed){
            put(x-.10,low,z,x+.10,low+.17,Z,m.dark,true,Part.WALL);
            put(x-.10,high-.17,z,x+.10,high,Z,m.dark,true,Part.WALL);
            if(glazed)put(x-.035,low+.16,z+.06,x+.035,high-.15,Z-.06,0x7C9695,true,Part.GLASS);
            double pitch=(Z-z)/n;
            for(int i=0;i<=n;i++){
                double t=z+pitch*i;
                put(x-.16,low,t-.076,x+.16,high,t+.076,m.wood,true,Part.WALL);
                if(i<n){
                    double q=t+pitch*.5,v=(high+low)*.5;
                    put(x-.14,low+.19,q-.045,x+.14,high-.19,q+.045,m.seam,true,Part.WALL);
                    put(x-.14,v-.047,t+.11,x+.14,v+.047,t+pitch-.11,m.color,true,Part.WALL);
                }
            }
        }

        void bent(double x,double z,double span,double e,Dress m){
            // A built-up transverse timber tie and two raised diagonal braces
            // make the clear span intelligible at pedestrian eye level.
            put(x-.43,e-.80,z-span-1,x+.43,e-.35,z+span+1,m.dark,true,Part.EAVE);
            put(x-.53,e-.40,z-span-1.2,x+.53,e-.16,z+span+1.2,m.wood,true,Part.EAVE);
            put(x-.28,e-.12,z-span-1.08,x+.28,e+.18,z+span+1.08,m.seam,true,Part.EAVE);
            double fall=Math.min(2.7,span*.34);
            for(int side:new int[]{-1,1})for(int i=0;i<7;i++){
                double t=i/7.0,t1=(i+1)/7.0;
                double u=z+side*span*(1-.72*t),v=z+side*span*(1-.72*t1);
                put(x-.22,e-1.14-fall*(1-t),Math.min(u,v)-.11,
                    x+.22,e-.79-fall*(1-t1),Math.max(u,v)+.11,m.wood,true,Part.EAVE);
            }
        }

        void portalHall(double x,double X,double z,double Z,double e,double r,double bay,double tier,
                        Dress m,boolean lit,boolean narrowDoors){
            deck(x-1.23,X+1.19,z-1.02,Z+1.02);
            piers(x+1.3,X-1.1,z+1.15,Z-1.15,10);
            double mid=(z+Z)*.5;
            double width=Z-z;
            double main=Math.min(width*.38,Math.max(bay,Math.min(9.2,width*.27)));
            double depth=X-x;
            boolean wing=width<22;
            double face0=x+1.14,face1=X-1.14;
            for(double p:new double[]{face0,face1}){
                // Two legible load-bearing piers on each gable, not lines
                // of little columns in the waiting or pedestrian space.
                for(double q:new double[]{mid-main,mid+main}){
                    double k=wing?.94:narrowDoors?1.58:1.19;
                    lacquerPost(p,q,e-.46,k,m);
                }
                bent(p,mid,main,e-.23,m);
                if(narrowDoors)for(int side:new int[]{-1,1}){
                    double z0=side<0?z+.5:mid+main+.96,z1=side<0?mid-main-.96:Z-.5;
                    double sill=Math.min(2.26,e-3.9);
                    put(p-.16,1.11,z0,p+.16,sill,z1,m.footing,true,Part.WALL);
                    if(z1-z0>.2)ribbon(p,z0,z1,sill,Math.min(e-2.93,6.94),2,m,true);
                }
            }
            for(double q:new double[]{z+.63,Z-.63}){
                // A pair of low masonry return walls anchors the side
                // elevations; a broad centre side portal is deliberately open.
                for(double[] wall:new double[][]{{x+.79,x+Math.min(4.30,depth*.22)},
                                                      {X-Math.min(4.30,depth*.22),X-.77}}){
                    double u=wall[0],v=wall[1];
                    put(u,1.11,q-.39,v,1.85,q+.39,m.footing,true,Part.WALL);
                    put(u,1.85,q-.30,v,e-1.64,q+.30,narrowDoors?0xC8B9A4:m.wood,true,Part.WALL);
                    put(u-.08,e-1.70,q-.36,v+.08,e-1.49,q+.36,m.seam,true,Part.EAVE);
                }
                put(x+.23,e-1.55,q-.29,X-.22,e-.91,q+.29,m.dark,true,Part.EAVE);
                if(lit)for(double j:new double[]{x+depth*.37,x+depth*.63})pendent(j,q+(q<mid?1:-1)*2.15,e,.51,m);
            }
            if(depth>14){
                // Express the parallel long-span side beams above the floor
                // rather than hiding interior supports inside opaque boxes.
                for(double q:new double[]{mid-main,mid+main}){
                    put(face0-.6,e-1.20,q-.32,face1+.6,e-.55,q+.32,m.dark,true,Part.EAVE);
                    put(face0-.56,e-.65,q-.27,face1+.56,e-.48,q+.27,m.seam,true,Part.EAVE);
                }
            }
            crest(x-.96,X+.96,z-1.05,Z+1.05,e,r,1.05,m);
            if(tier>0){
                double a=x+(X-x)*.23,c=X-(X-x)*.23,f=z+(Z-z)*.15,h=Z-(Z-z)*.15;
                double g=e+r*.60;
                upperShell(a,c,f,h,g-.74,g+.72,m.dark);
                for(double j:new double[]{a-.024,c+.024})ribbon(j,f+.05,h-.05,g+.65,g+tier-.28,8,m,true);
                for(double q:new double[]{f+.16,h-.16})
                    put(a+.13,g+.53,q-.12,c-.13,g+tier-.25,q+.12,m.wood,true,Part.WALL);
                crest(a-.73,c+.73,f-.87,h+.87,g+tier,r*.61,.88,m);
            }
            b.clear(x-1.24,z-1.04,X+1.24,Z+1.04,-.28,e+.15);
        }

        void galleryLamp(double x,double z,double h,Dress m){
            put(x-.49,1.11,z-.49,x+.49,1.51,z+.49,m.footing,true,Part.LIGHT);
            put(x-.105,1.51,z-.105,x+.105,h-.12,z+.105,m.dark,true,Part.LIGHT);
            put(x-.42,h-.17,z-.42,x+.42,h+.39,z+.42,0xFFD68B,true,Part.LIGHT);
            put(x-.52,h+.35,z-.52,x+.52,h+.51,z+.52,m.seam,true,Part.LIGHT);
        }

        boolean ornateFront(int ord,double x){
            switch(ord){
                case 5 -> {
                    // Like a wide boat shelter: narrow service approach gives way
                    // to a low broad water pavilion with transom and lit seat ends.
                    portalHall(x-9.1,x+4.7,-20,20,9.66,4.67,5.3,2.0,WATER_DRESS,true,false);
                    for(int s:new int[]{-1,1}){
                        double q=s*23.3; deck(x-9.7,x+3.38,q-3.3,q+3.3);
                        stoneSeat(x-4.8,x-.7,q); galleryLamp(x+1.47,q,3.10,WATER_DRESS);
                    }
                }
                case 6 -> {
                    // Long lower roof points back towards the mountain outlook;
                    // only the north wing rises into the two-tiered landmark.
                    portalHall(x-10,x+4.82,-14.9,15.0,12.8,5.44,5.55,0,MOUNTAIN_DRESS,true,false);
                    portalHall(x-10.1,x+2.95,-28.2,-15.30,17.4,5.72,4.15,3.58,MOUNTAIN_DRESS,true,false);
                    portalHall(x-11.6,x+1.93,16.34,30.3,7.47,3.46,4.21,0,MOUNTAIN_DRESS,false,false);
                    galleryLamp(x+.32,22.6,3.16,MOUNTAIN_DRESS);
                }
                case 13 -> {
                    // Main open ceremonial hall spans four deep column rows.
                    // Independent flanking halls have stone thresholds and
                    // private landings, not gratuitous roof boxes.
                    portalHall(x-18.65,x+4.76,-20,20,19.5,6.65,6.75,3.8,CEREMONY_DRESS,true,true);
                    for(int s:new int[]{-1,1}){
                        double q=s*32;
                        deck(x-20.4,x+5.13,Math.min(s*17,s*43),Math.max(s*17,s*43));
                        portalHall(x-11.85,x+1.82,q-9.4,q+9.4,13.9,5,4,2.6,CEREMONY_DRESS,true,false);
                        stoneSeat(x-7.2,x-2.14,s*42.2);
                        galleryLamp(x-10.9,s*43.9,3.4,CEREMONY_DRESS);
                    }
                }
                case 16 -> {
                    // White stone gate body, lower wings east and west; the
                    // off-axis civic room enters from the inner forecourt.
                    portalHall(x-12.86,x+4.68,-16.2,16.2,15.75,4.98,5.4,3.12,CITY_DRESS,true,true);
                    for(int sign:new int[]{-1,1}){
                        double p=sign*18.1,q=sign*33.5,a=Math.min(q,p),c=Math.max(q,p);
                        double f=sign<0?x-16.4:x-11.5;
                        deck(f-2.46,x+1.45,a-2.48,c+2.56);
                        double in=(f+x)*.5;
                        double side=sign<0?c:a;
                        for(double z:new double[]{a,c}){
                            if(z==side){
                                for(double[] ends:new double[][]{{f-.17,in-1.30},{in+1.30,x+.96}}){
                                    put(ends[0],1.11,z-.31,ends[1],9.02,z+.31,PLASTER,true,Part.WALL);
                                    put(ends[0],1.11,z-.40,ends[1],2.13,z+.40,CITY_DRESS.footing,true,Part.WALL);
                                }
                                put(in-1.3,4.85,z-.31,in+1.30,9.02,z+.31,PLASTER,true,Part.WALL);
                            }else{
                                put(f-.17,1.11,z-.31,x+.96,9.02,z+.31,PLASTER,true,Part.WALL);
                                put(f-.25,1.11,z-.40,x+1.05,2.13,z+.40,CITY_DRESS.footing,true,Part.WALL);
                            }
                            put(f-.24,8.91,z-.35,x+1.03,9.36,z+.35,CITY_DRESS.seam,true,Part.EAVE);
                        }
                        double t=(a+c)*.5;
                        for(double u:new double[]{f+.65,x+.58}){
                            put(u-.31,1.11,a,u+.31,2.39,c,PLASTER,true,Part.WALL);
                            put(u-.31,5.84,a,u+.31,9.03,c,PLASTER,true,Part.WALL);
                            for(double v:new double[]{a+1.9,c-1.9}){
                                double low=Math.min(v,t),high=Math.max(v,t);
                                if(high-low>1.2)ribbon(u,low,high,2.38,5.82,4,CITY_DRESS,true);
                            }
                            put(u-.33,2.30,a,u+.33,5.83,a+2.09,PLASTER,true,Part.WALL);
                            put(u-.33,2.30,c-2.09,u+.33,5.83,c,PLASTER,true,Part.WALL);
                        }
                        deck(in-2.35,in+2.35,Math.min(sign*4,side),Math.max(sign*4,side));
                        b.rooms.add(new Room("城阙内室",b.ground(in,side),b.ground(in,side+sign*1.6)));
                        crest(f-.72,x+1.59,a-.86,c+.86,9.07,4.62,.69,CITY_DRESS);
                        b.clear(f-.84,a-.92,x+1.83,c+.93,-.28,9.19);
                        pendent(in,t,8.25,.55,CITY_DRESS);
                    }
                }
                default -> {return false;}
            }
            return true;
        }

        void gate(double x,double width,double height,double rise,Roof roofType,boolean main){
            int first=b.boxes.size();
            if(main && ornateFront(plan(b.index),x)){
                double e=switch(plan(b.index)){case 5->9.66;case 6->12.8;case 13->19.5;default->15.75;};
                nameBoard(first,x+4.55,e-1.76,b.trim);
                return;
            }
            double w=width*.5,xx=x-2.1,XX=x+2.1;
            deck(xx-.72,XX+.72,-w-.39,w+.39);
            piers(x,x,-w+.8,w-.8,12);
            for(double z:new double[]{-w+.77,-w+2.0,w-2.0,w-.77}){
                if(Math.abs(z)>3.40)pillar(x,z,height,.72);
            }
            for(double z:new double[]{-w+.80,w-.80}){
                if(Math.abs(z)>5.70)pillar(xx+.38,z,height,.56);
                if(Math.abs(z)>5.70)pillar(XX-.38,z,height,.56);
            }
            put(xx,height-1.04,-w,XX,height-.59,w,WALNUT,true,Part.EAVE);
            put(xx-.31,height-.62,-w-.12,XX+.31,height-.18,w+.12,ka,true,Part.EAVE);
            for(double z=-w+.74;z<w;z+=1.85)
                put(xx-.08,height-1.11,z-.18,XX+.10,height-.39,z+.18,JASPER,true,Part.EAVE);
            if(main)entrySkyline(x,w,height,rise,roofType);
            else modeRoof(xx-.64,XX+.64,-w-.42,w+.42,height,rise,roofType,false);
            b.clear(xx-.66,-w-.36,XX+.66,w+.36,-.29,height+.4);
            if(main){
                int family=plan(b.index)%4;
                if(family==0){
                    for(double d:new double[]{-1,1}){
                        double p=d*(w-1.16);
                        put(xx-.46,1.11,p-.92,XX+.51,2.17,p+.92,brick,true,Part.WALL);
                        put(xx-.57,2.17,p-.96,XX+.58,2.41,p+.96,PILASTER,true,Part.EAVE);
                        put(xx+.79,1.11,p-.38,XX+1.53,1.69,p+.38,brick,true,Part.LANDSCAPE);
                    }
                }else if(family==1){
                    for(double d:new double[]{-1,1}){
                        double p=d*(w-1.00);
                        put(xx-.12,1.11,p-.51,XX+.24,height-1.7,p+.51,PLASTER,true,Part.WALL);
                        put(xx-.23,height-1.75,p-.62,XX+.42,height-1.47,p+.62,ka,true,Part.EAVE);
                    }
                }else if(family==2){
                    for(double d:new double[]{-1,1}){
                        double p=d*(w-1.16);
                        for(double t:new double[]{xx+.14,XX-.14}){
                            put(t-.058,height-1.50,p-.12,t+.06,height-.51,p+.12,WALNUT,true,Part.LIGHT);
                            put(t-.28,height-2.24,p-.31,t+.29,height-1.50,p+.31,FAIR,true,Part.LIGHT);
                            put(t-.34,height-2.36,p-.36,t+.35,height-2.22,p+.36,ka,true,Part.LIGHT);
                        }
                    }
                }else{
                    for(double d:new double[]{-1,1}){
                        double p=d*(w-1.16);
                        put(xx-1.03,1.11,p-.52,xx+1.58,3.66,p+.52,PLASTER,true,Part.WALL);
                        put(xx-1.19,3.60,p-.65,xx+1.70,3.85,p+.65,roof,true,Part.EAVE);
                    }
                }
                nameBoard(first,XX, height-1.71,ka);
            }
        }
        void nameBoard(int first,double beam,double plaque,int paint){
            double face=beam+.43;
            for(var box:b.boxes.subList(first,b.boxes.size()))
                if(box.y0()<plaque+.731&&box.y1()>plaque-.731&&box.z0()<4.33&&box.z1()>-4.33)
                    face=Math.max(face,box.x1()+.15);
            for(double p:new double[]{-4.25,4.25})
                put(beam-.19,plaque+.38,p-.09,face-.036,plaque+.52,p+.09,WALNUT,true,Part.EAVE);
            put(face-.38,plaque-.94,-4.42,face-.10,plaque+.93,4.42,paint,true,Part.SIGN);
            for(double h:new double[]{plaque-.95,plaque+.94})
                put(face-.16,h-.033,-4.48,face+.10,h+.036,4.48,GOLD,true,Part.EAVE);
            b.sign(Spot.NAME_SIGN,face,plaque,0,1,0,8.62,1.45,"");
        }

        void entrySkyline(double x,double w,double h,double r,Roof type){
            int s=plan(b.index);
            // Classify the silhouette of the actual gate, not its color. Reference signs
            // and the unbroken central 6.8-m approach remain independent of the roof.
            switch(s){
                case 0 -> { // 青石: paired market sheds and a central covered threshold
                    modeRoof(x-4.4,x+3.1,-w-1.15,-2.10,h-.84,r*.82,Roof.GABLE,true);
                    modeRoof(x-3.2,x+3.35,2.06,w+1.15,h-.49,r*.91,Roof.HIP,true);
                    modeRoof(x-2.40,x+2.82,-3.04,3.04,h+.80,r*.88,Roof.GABLE,false);
                }
                case 1 -> { // 晓岭: descending off-axis ridge triplet
                    modeRoof(x-3.06,x+3.04,-w-.73,w+.74,h,r*.98,Roof.WING,false);
                    tower(x-2.91,-w+.96,4.25,4.40,h+1.91,r*.62,Roof.HIGH,true);
                    modeRoof(x-4.8,x+.66,w-3.2,w+3.7,h-1.22,r*.67,Roof.GABLE,true);
                }
                case 2 -> { // 桃溪: separate side pavilions across a short doorway span
                    twinRoof(x,w,h,r,Roof.HIP,Roof.FAN,true,false);
                }
                case 3 -> { // 白马: two upright masonry gatehouses and heavy central gable
                    twinRoof(x,w,h,r,Roof.GABLE,Roof.GABLE,false,true);
                    crownWall(x+2.41,-w-2.3,-4.36,h-1.31,2.45,false);
                    crownWall(x+2.41,4.36,w+2.3,h-1.31,2.45,true);
                }
                case 4 -> { // 石桥: stone moon with a short cloudy-tile crown
                    moon(x,w,h,r,brick,Roof.GABLE);
                }
                case 5 -> { // 清川: water roofs sweep out toward the two canal walks
                    modeRoof(x-7.44,x+2.49,-w-.92,-4.8,h-.91,r*.70,Roof.WING,true);
                    modeRoof(x-5.36,x+3.31,4.7,w+.84,h-.55,r*.81,Roof.FAN,true);
                    modeRoof(x-2.27,x+2.75,-5.4,5.4,h+1.22,r*.90,Roof.WING,false);
                }
                case 6 -> { // 龙眠: vertical north watchtower, low transparent south roof
                    modeRoof(x-4.21,x+2.73,-w-.82,w+.79,h,r*.92,Roof.HIP,false);
                    tower(x-1.41,w-1.05,4.94,4.03,h+3.16,r*.66,Roof.STACK,false);
                    modeRoof(x-5.48,x+.99,-w-3.2,-w+2.96,h-1.28,r*.61,Roof.WING,true);
                }
                case 7 -> { // 疏林: an open isolated timber canopy, no plaster frieze tower
                    modeRoof(x-5.49,x+2.81,-w-.75,w+.75,h-1.02,r*.96,Roof.GABLE,false);
                    for(double q:new double[]{-w-.19,w+.19}){
                        roofScreen(x-4.7,x+2.5,q-.21,q+.21,h-.97,18);
                        put(x-.37,h-.78,q-.43,x+.38,h-.26,q+.43,ka,true,Part.EAVE);
                    }
                }
                case 8 -> { // 文华: a closed gateway with a sky slot between two axial roofs.
                    modeRoof(x-5.04,x-.52,-w-.58,w+.58,h,r*.81,type,false);
                    modeRoof(x+.38,x+3.36,-w-.84,w+.84,h+1.09,r*.86,Roof.HIP,false);
                    roofScreen(x-.48,x+.37,-w+.2,w-.2,h+.83,15);
                }
                case 9 -> { // 孔城: narrow peaked Anhui gables on the entrance flanks
                    modeRoof(x-3.31,x+2.83,-w-.72,w+.72,h,r,Roof.GABLE,false);
                    for(double q:new double[]{-w+.64,w-.64})
                        crownWall(x+2.79,q-2.11,q+2.11,h-1.11,3.73,q>0);
                }
                case 10 -> { // 双港: two twin towers, broad roofless gap above the beam
                    twinRoof(x,w,h,r,Roof.STACK,Roof.STACK,false,false);
                }
                case 11 -> { // 练潭: jade-ring moon court, broader than the stone arch
                    moon(x,w,h,r,BLUESTONE,Roof.FAN);
                    modeRoof(x-5.11,x+2.55,-w-2.1,-w+2.82,h-1.19,r*.66,Roof.WING,true);
                    modeRoof(x-5.11,x+2.55,w-2.82,w+2.1,h-1.19,r*.66,Roof.WING,true);
                }
                case 12 -> { // 桐荫: two thin parallel timber roofs, clerestory in between
                    modeRoof(x-5.4,x-.14,-w-.87,w+.87,h,r*.76,Roof.GABLE,false);
                    modeRoof(x+.13,x+2.97,-w-.62,w+.62,h+.23,r*.78,Roof.WING,false);
                    roofScreen(x-1.31,x+.31,-w+.25,w-.25,h+1.1,20);
                }
                case 13 -> { // 朱阙: monumental gate set into two occupied-looking wings.
                    modeRoof(x-4.51,x+3.90,-w-.88,w+.88,h+.27,r*.87,Roof.HIGH,false);
                    tower(x-1.90,-w+3.38,7.18,6.66,h+3.24,r*.53,Roof.STACK,true);
                    tower(x-1.90,w-3.38,7.18,6.66,h+3.24,r*.53,Roof.STACK,true);
                    crownWall(x+3.20,-w+1.18,-5.65,h-1.03,2.54,false);
                    crownWall(x+3.20,5.65,w-1.18,h-1.03,2.54,true);
                }
                case 14 -> { // 宜台: three joined roof bays progressively fan away
                    modeRoof(x-5.36,x+2.79,-w-.99,-2.31,h-.74,r*.73,Roof.FAN,true);
                    modeRoof(x-3.41,x+3.41,-3.14,3.14,h+.82,r*.86,Roof.HIP,false);
                    modeRoof(x-2.13,x+3.71,2.32,w+1.08,h-1.12,r*.78,Roof.GABLE,true);
                }
                case 15 -> { // 红岩: large white stair wall ends, low left terrace
                    modeRoof(x-5.34,x+2.95,-w-.83,w+.74,h,r*.91,Roof.GABLE,false);
                    tower(x-.41,-w+2.36,4.78,4.34,h+1.65,r*.62,Roof.HIGH,false);
                    crownWall(x+2.87,w-6.87,w+.73,h-1.53,2.95,true);
                }
                case 16 -> { // 新城: upper city balcony shields the axial hall
                    modeRoof(x-4.1,x+3.46,-w-.99,w+.95,h,r*.88,Roof.STACK,false);
                    put(x+1.9,h-3.20,-w+.6,x+3.55,h-2.74,w-.60,brick,true,Part.WALL);
                    roofScreen(x+3.17,x+3.53,-w+.69,w-.62,h-1.67,25);
                    crownWall(x+3.11,-w+.94,-7.20,h-1.9,4.54,false);
                    crownWall(x+3.11,7.20,w-.94,h-1.9,4.54,true);
                }
                case 17 -> { // 临水: one very light high square pavilion; long edge facing the pond
                    modeRoof(x-6.07,x+2.48,-w-.73,w+.72,h-1.18,r*.81,Roof.WING,false);
                    tower(x-1.2,w-1.89,4.6,5.03,h+1.62,r*.81,Roof.FAN,false);
                }
                case 18 -> { // 长原: alternating low/raised roof cells read as a checker
                    for(int j=-2;j<=2;j++){
                        double c=w*j/2.65;
                        modeRoof(x-3.48-(j%2==0?1.07:0),x+2.71,c-2.74,c+2.74,
                                 h+(j%2==0?.44:-.57),r*(j%2==0?.78:.60),j%2==0?Roof.HIP:Roof.GABLE,j%2!=0);
                    }
                }
                default -> { // 大观: crossing ridge and glazed lantern, two folding side returns
                    modeRoof(x-4.75,x+3.42,-w-.97,w+.94,h,r*.84,Roof.WING,false);
                    modeRoof(x-5.32,x+3.59,-5.61,5.61,h+2.45,r*.63,Roof.HIGH,true);
                    for(int side:new int[]{-1,1})
                        modeRoof(x-7.30,x+1.80,Math.min(side*(w-2.2),side*(w+2.3)),
                            Math.max(side*(w-2.2),side*(w+2.3)),h-1.08,r*.65,Roof.GABLE,true);
                }
            }
        }
        void tower(double x,double z,double width,double half,double h,double rise,Roof r,boolean pale){
            double X=x+width,lo=z-half,hi=z+half,base=h-4.37;
            // High masses are above the visitor. Open ground-level timber
            // porticoes are connected to the forecourt, not false enclosed rooms.
            deck(x-.42,X+.43,lo-.44,hi+.43);
            for(double p:new double[]{x+.32,X-.31})for(double q:new double[]{lo+.41,hi-.41})
                if(Math.abs(q)>3.24)pillar(p,q,base,.55);
            put(x,base-.09,lo,X,base+.26,hi,brick,true,Part.WALL);
            upperShell(x+.16,X-.16,lo+.20,hi-.20,base+.26,h-.12,pale?PLASTER:ka);
            for(double q:new double[]{lo+.14,hi-.14})
                roofScreen(x+.29,X-.33,q-.083,q+.084,base+1.60,6);
            modeRoof(x-.63,X+.66,lo-.63,hi+.63,h,Math.min(rise,(39.25-h)*.63),r,false);
            b.clear(x-.54,lo-.54,X+.54,hi+.54,-.27,h+.32);
        }
        void twinRoof(double x,double w,double h,double r,Roof left,Roof right,boolean asym,boolean centralHigh){
            double trim=Math.min(4.21,w*.35);
            double p=w-1.4;
            tower(x-2.89,-p,5.78,trim,h+(asym?1.49:2.24),r*.70,left,true);
            tower(x-2.88,p,5.72,trim,h+(asym?.65:2.24),r*.67,right,!asym);
            if(centralHigh||asym)
                modeRoof(x-3.1,x+2.92,-4.49,4.49,h+(centralHigh?1.20:.06),r*.96,Roof.GABLE,false);
            else put(x-2.93,h-.14,-4.52,x+2.94,h+.43,4.52,WALNUT,true,Part.EAVE);
        }
        void moon(double x,double w,double h,double r,int color,Roof cap){
            final double R=Math.min(5.35,w-1.18),center=1.18+R;
            for(int j=0;j<17;j++){
                double a=1.11+j*.39,b=a+.39;
                double target=Math.max(Math.abs(a-center),Math.abs(b-center));
                double cut=Math.max(3.28,Math.sqrt(Math.max(0,R*R-target*target)));
                double shade=cut+.19;
                for(int side:new int[]{-1,1}){
                    double lo=Math.min(side*shade,side*w),hi=Math.max(side*shade,side*w);
                    put(x-1.36,a,lo,x+.66,b,hi,color,true,Part.WALL);
                    double z0=Math.min(side*cut,side*shade),z1=Math.max(side*cut,side*shade);
                    put(x+.41,a,z0,x+.85,b,z1,PLASTER,true,Part.WALL);
                }
            }
            put(x-1.36,7.74,-w,x+.66,h-.2,w,color,true,Part.WALL);
            modeRoof(x-1.83,x+1.27,-w-.69,w+.69,h,r*.81,cap,false);
        }
        void roofScreen(double x,double X,double z,double Z,double y,int bars){
            double dx=X-x,dz=Z-z;
            for(int i=0;i<bars;i++){
                double t=(i+.5)/bars;
                if(dx>dz){double p=x+t*dx;put(p-.065,y-.12,z,p+.065,y+.37,Z,ka,true,Part.EAVE);}
                else {double q=z+t*dz;put(x,y-.12,q-.065,X,y+.37,q+.065,ka,true,Part.EAVE);}
            }
        }
        void crownWall(double x,double z,double Z,double h,double rise,boolean highAtRight){
            for(int i=0;i<4;i++){
                double u=i/4.0, v=(i+1)/4.0;
                double a=highAtRight?z+u*(Z-z):Z-v*(Z-z),b=highAtRight?z+v*(Z-z):Z-u*(Z-z);
                double y=h+rise*(.19+i*.27);
                put(x-.31,h-1.13,a,x+.21,y,b,PLASTER,true,Part.WALL);
                put(x-.49,y-.05,a-.12,x+.39,y+.18,b+.12,roof,true,Part.EAVE);
            }
        }
        void forecourtFurniture(int ord){
            // Alternating pockets on the long public walk: shade, seats and
            // weatherproof light, with a six-metre clear central lane.
            double span=edge-56;
            int count=span>=105?4:span>=76?3:2;
            for(int i=0;i<count;i++){
                double u=(i+1.0)/(count+1),x=56+u*span;
                int side=((i+ord)&1)==0?1:-1;
                double z=side*(5.3+(i&1)*.64);
                double base=x;
                boolean reserved=true;
                for(double shift:new double[]{0,-3.25,3.25,-6.5,6.5,-9.25,9.25}){
                    x=base+shift;
                    if(x<61.35||x>edge-12.4)continue;
                    reserved=false;
                    for(int j=1;j<tour.size();j++){
                        Point a=tour.get(j-1),k=tour.get(j);
                        if(Math.abs(a.x()-k.x())<.01&&Math.abs(a.x()-x)<2.78&&
                            Math.min(a.z(),k.z())<z+1.46&&Math.max(a.z(),k.z())>z-1.46)reserved=true;
                    }
                    for(Room room:b.rooms){
                        var p=room.threshold();
                        if(Math.signum(p.z())==Math.signum(z)&&Math.abs(p.x()-x)<2.79)reserved=true;
                    }
                    if(!reserved)break;
                }
                if(reserved)continue;
                if(ord==4||ord==5||ord==11||ord==17){
                    // Water sites use benches against lit miniature quay walls
                    // with a widened place to wait rather than more peaked roofs.
                    stoneSeat(x-1.85,x+1.9,z);
                    put(x-2.25,1.11,z-.62,x-2.0,2.92,z+.63,brick,true,Part.LIGHT);
                    put(x-2.32,2.66,z-.35,x-1.91,2.94,z+.35,FAIR,true,Part.LIGHT);
                }else if(ord==1||ord==6||ord==13||ord==15||ord==16||ord==19){
                    shade(x,z,ord%2==0);
                }else{
                    stoneSeat(x-1.7,x+1.7,z);
                    double q=z+side*.68;
                    put(x+1.72,1.11,q-.13,x+1.96,3.11,q+.12,WALNUT,true,Part.LIGHT);
                    put(x+1.52,2.77,q-.32,x+2.14,3.16,q+.32,FAIR,true,Part.LIGHT);
                    put(x+1.50,3.16,q-.35,x+2.16,3.29,q+.35,ka,true,Part.LIGHT);
                }
            }
        }
        void shade(double x,double z,boolean open){
            deck(x-2.18,x+2.22,z-1.35,z+1.37);
            for(double p:new double[]{x-1.87,x+1.88})for(double q:new double[]{z-.98,z+1.02})
                pillar(p,q,4.84,.26);
            stoneSeat(x-1.62,x+1.61,z);
            if(open){
                for(double q:new double[]{z-1.12,z+1.12})
                    put(x-2.10,4.51,q-.13,x+2.12,4.77,q+.13,ka,true,Part.EAVE);
                roofScreen(x-2.05,x+2.05,z-1.24,z+1.26,4.77,9);
            }else modeRoof(x-2.18,x+2.21,z-1.33,z+1.36,4.83,1.15,Roof.GABLE,true);
            put(x-.23,4.36,z-.17,x+.24,4.53,z+.17,FAIR,true,Part.LIGHT);
            b.clear(x-2.24,z-1.39,x+2.27,z+1.41,-.26,6.18);
        }

        void flags(double x,double x1,double z,double z1){
            if(z==z1){
                for(double a=x+1;a<x1;a+=6){
                    put(a-.07,1.11,z-.09,a+.07,1.86,z+.09,WALNUT,true,Part.RAILING);
                    put(a-.16,1.83,z-.15,a+.16,1.97,z+.15,GOLD,true,Part.RAILING);
                }
                put(x,1.25,z-.065,x1,1.83,z+.065,brick,true,Part.RAILING);
            }else if(x==x1){
                for(double a=z+1;a<z1;a+=6){
                    put(x-.09,1.11,a-.07,x+.09,1.86,a+.07,WALNUT,true,Part.RAILING);
                    put(x-.15,1.83,a-.16,x+.15,1.97,a+.16,GOLD,true,Part.RAILING);
                }
                put(x-.065,1.25,z,x+.065,1.83,z1,brick,true,Part.RAILING);
            }
        }
        /** A court has a walkable margin around the crafted planting or water,
         * and doesn't create a boilerplate solid deck across adjacent untouched ground. */
        void court(double x,double X,int side,double inner,double outer,boolean water){
            double z=Math.min(side*inner,side*outer),Z=Math.max(side*inner,side*outer);
            deck(x,X,z,Z);
            connector((x+X)*.5,side*inner);
            flags(x,X,side*outer,side*outer);
            double a=x+2.3,c=X-2.3,v=z+2.35,V=Z-2.35;
            if(water){
                put(a,1.11,v,c,1.32,V,BLUESTONE,true,Part.LANDSCAPE);
                put(a+.20,1.321,v+.23,c-.21,1.346,V-.24,0x477C8C,false,Part.LANDSCAPE);
                double m=(v+V)*.5;
                for(double t=a+1.6;t<c-1.2;t+=3.35){
                    put(t-.47,1.34,m-.22,t+.45,1.376,m+.21,green,false,Part.LANDSCAPE);
                    if(((int)t&3)==0)put(t-.065,1.374,m-.075,t+.076,1.476,m+.065,0xDFABA7,false,Part.LANDSCAPE);
                }
                for(double q:new double[]{v,V})put(a,1.32,q-.12,c,1.57,q+.12,brick,true,Part.RAILING);
                // Each reflecting court keeps an accessible straight boardwalk at the head.
                put(a+.73,1.33,v-.53,a+2.61,1.60,V+.51,JASPER,true,Part.WALKABLE);
                put(a+.65,1.11,v-.62,a+2.69,1.30,v-.35,brick,true,Part.STAIR);
                put(a+.65,1.11,V+.35,a+2.69,1.30,V+.62,brick,true,Part.STAIR);
                b.clear(a+.61,v-.64,a+2.72,V+.64,1.10,3.80);
                for(double p:new double[]{a+.73,a+2.61})
                    put(p-.07,1.60,v-.18,p+.08,2.45,V+.18,ka,true,Part.RAILING);
            }else{
                put(a,1.11,v,c,1.37,V,brick,true,Part.LANDSCAPE);
                put(a+.36,1.37,v+.37,c-.32,1.49,V-.35,green,true,Part.LANDSCAPE);
                int trees=Math.max(2,(int)((c-a)/7));
                for(int i=0;i<trees;i++){
                    double q=v+(V-v)*(.27+(i%3)*.24),p=a+2.1+(i+.36)*(c-a-3.7)/trees;
                    plant(p,q,1.47,i);
                }
            }
        }
        void plant(double x,double z,double y,int i){
            int n=switch(b.terrain){case FOREST->4;case WATER->4;case HILLS->2;case PLAIN->3;};
            if(b.terrain==Terrain.HILLS){
                for(int j=0;j<n;j++){
                    double h=.74+.55*((i+j)%3);
                    put(x+j*.52-.54,y,z-.55-j*.07,x+j*.52+.54,y+h,z+.54+j*.14,
                        j%2==0?PILASTER:BLUESTONE,true,Part.LANDSCAPE);
                }
                return;
            }
            double h=(b.terrain==Terrain.FOREST?4.2:3.4)+(i%3)*.35,base=b.terrain==Terrain.WATER?.15:.35;
            put(x-.068,y,z-.072,x+.071,y+h,z+.072,b.terrain==Terrain.WATER?GREEN:WALNUT,true,Part.LANDSCAPE);
            for(int j=0;j<n;j++){
                double d=1.2-.2*j,m=z+((j%2==0)?.32:-.27);
                put(x-d,y+h-1.14+j*.26,m-d*.66,x+d,y+h-.53+j*.22,m+d*.72,green+j*0x040403,true,Part.LANDSCAPE);
            }
        }
        void stoneSeat(double x,double X,double z){
            put(x,1.11,z-.41,X,1.41,z+.41,brick,true,Part.FURNITURE);
            put(x-.09,1.41,z-.45,X+.08,1.64,z+.45,JASPER,true,Part.FURNITURE);
        }
        void terminalPaving(double x,double X,double z,double Z){
            deck(x,X,z,Z);
            for(double a=x+.9;a<X-.3;a+=6.1)
                put(a,1.11,z+.14,a+.039,1.123,Z-.14,PLASTER,false,Part.MARKING);
            for(double a=z+.88;a<Z-.3;a+=6.1)
                put(x+.16,1.11,a,X-.16,1.124,a+.039,PLASTER,false,Part.MARKING);
        }
        /** Visit the upper gallery without changing floor or player speed assumptions.
         * Width 4.80 m, fifteen .40 m risers, open entry and rails at the outlook. */
        void belvedere(double x,int side,double z,boolean route,Roof r){
            z*=side;
            double high=7.11;
            connector(x-1.62,z);
            deck(x-4.50,x+17.0,z-2.48,z+2.48);
            deck(x+14.25,x+33.2,z-7.55,z+7.55);
            double line=z;
            for(int i=0;i<15;i++){
                double t=x+i*.98,h=1.11+.40*(i+1);
                put(t,h-.46,line-2.20,t+.9801,h,line+2.20,paving,true,Part.STAIR);
                put(t+.06,h,line-2.17,t+.14,h+.012,line+2.17,GOLD,false,Part.MARKING);
                b.clear(t,line-2.42,t+.98,line+2.42,h-.43,h+2.20);
                for(double d:new double[]{-2.28,2.28})
                    put(t,h-.54,line+d-.09,t+.981,h+1.01,line+d+.09,ka,true,Part.RAILING);
            }
            for(double q:new double[]{line-2.62,line+2.62})for(int j=0;j<2;j++){
                double t=x+5.89+j*7.22;
                put(t-.185,1.11,q-.172,t+.185,1.11+.4*(6+j*7),q+.172,ka,true,Part.COLUMN);
                put(t-.27,1.11,q-.26,t+.27,1.61,q+.26,brick,true,Part.COLUMN);
            }
            put(x+14.69,high-.44,line-7.35,x+33.0,high,line+7.35,brick,true,Part.WALKABLE);
            b.clear(x+14.69,line-7.35,x+33.1,line+7.35,high-.42,high+7.8);
            for(double q:new double[]{line-6.61,line+6.61}){
                put(x+14.85,high,q-.1,x+32.8,high+1.17,q+.10,ka,true,Part.RAILING);
                for(double u:new double[]{x+15.45,x+23.7,x+31.88}){
                    put(u-.31,1.11,q-.33,u+.31,high+6.7,q+.33,ka,true,Part.COLUMN);
                    put(u-.47,high-.52,q-.39,u+.47,high+.08,q+.39,PILASTER,true,Part.COLUMN);
                    put(u-.65,high+6.34,q-.49,u+.65,high+6.62,q+.49,WALNUT,true,Part.EAVE);
                }
            }
            for(double u:new double[]{x+14.80,x+32.75}){
                if(u<x+16){
                    put(u,high,line-7.29,u+.17,high+1.20,line-2.34,ka,true,Part.RAILING);
                    put(u,high,line+2.34,u+.17,high+1.20,line+7.29,ka,true,Part.RAILING);
                }else put(u,high,line-7.29,u+.17,high+1.20,line+7.29,ka,true,Part.RAILING);
            }
            modeRoof(x+14.18,x+33.73,line-7.77,line+7.77,high+6.64,3.28,r,false);
            if(route){
                add(x-1.62,0);add(x-1.62,line);
                for(int i=0;i<15;i++)tour.add(new Point(x+i*.98+.48,1.11+.40*(i+1),line));
                tour.add(new Point(x+28.78,high,line));
            }
        }
        void biomeEdge(){
            // Threshold furniture evolves with the actual biome, independently of the architecture selected.
            double x=edge-3.65;
            for(int side:new int[]{-1,1}){
                double z=side*9.9;
                deck(x-1.8,edge,z-1.65,z+1.65);
                if(b.terrain==Terrain.WATER){
                    put(x-1.41,1.11,z-1.22,edge-.20,1.36,z+1.22,brick,true,Part.LANDSCAPE);
                    put(x-1.16,1.363,z-.98,edge-.38,1.384,z+.98,0x447C8B,false,Part.LANDSCAPE);
                    put(x-.19,1.38,z-.17,x+.36,1.42,z+.26,green,false,Part.LANDSCAPE);
                }else if(b.terrain==Terrain.PLAIN){
                    stoneSeat(x-1.35,edge-.53,z);
                }else {
                    put(x-1.43,1.11,z-1.22,edge-.22,1.47,z+1.22,brick,true,Part.LANDSCAPE);
                    plant(x+.76,z,1.47,side+2);
                }
            }
        }
        void build(){
            axis(55.94,edge,8.05);
            biomeEdge();
            add(edge-2.4,0);
            // The visitors' published path is a representative accessible
            // interior/courtyard destination, from the actual entry axis.
            int ord=plan(b.index);
            double a;
            switch(Math.floorMod(ord,20)){
                case 0 -> {
                    terminalPaving(58,94,-22,22);
                    a=hall(61,89,1,12,29,5.8,2.5,Roof.GABLE,Shell.OPEN);
                    hall(68,87,-1,13,28,5.4,2.1,Roof.HIP,Shell.TIMBER);
                    gate(edge-6,15,6.8,2.35,Roof.GABLE,true);
                    tour(a,22);
                }
                case 1 -> {
                    court(61,104,1,10,25,false);
                    hall(72,100,-1,23,45,8.3,3.7,Roof.HIGH,Shell.BRICK);
                    hall(111,132,1,16,37,7.2,3.1,Roof.GABLE,Shell.TIMBER);
                    belvedere(73,-1,14,true,Roof.HIGH);
                    gate(106,15,9.8,2.95,Roof.WING,false);
                    gate(edge-6,19,8.25,3.35,Roof.HIP,true);
                }
                case 2 -> {
                    hall(61,90,1,16,38,6.0,2.65,Roof.WING,Shell.TIMBER);
                    hall(84,115,-1,22,43,8.0,2.85,Roof.GABLE,Shell.GLAZED);
                    court(62,82,-1,10,24,false);
                    court(94,114,1,9,28,b.terrain==Terrain.WATER);
                    gate(edge-6,17,7.7,2.8,Roof.FAN,true);
                    tour(99.5,-30);
                }
                case 3 -> {
                    a=hall(63,110,1,17,41,9.4,4.9,Roof.GABLE,Shell.BRICK);
                    hall(76,119,-1,20,53,7.7,3.9,Roof.HIP,Shell.TIMBER);
                    terminalPaving(91,128,-17,19);
                    gate(73,17,8.2,3.75,Roof.HIGH,false);
                    gate(edge-6,26,12.6,5.65,Roof.GABLE,true);
                    tour(a,30);
                }
                case 4 -> {
                    hall(62,81,-1,11,29,6.1,2.85,Roof.GABLE,Shell.BRICK);
                    hall(76,97,1,18,43,6.4,2.37,Roof.HIP,Shell.BRICK);
                    hall(92,110,-1,23,47,7.05,2.50,Roof.WING,Shell.GLAZED);
                    court(83,101,-1,9,19,false);
                    gate(edge-6,15,7.7,2.4,Roof.GABLE,true);
                    tour(102.4,-33);
                }
                case 5 -> {
                    court(65,103,1,12,35,true);
                    court(116,140,-1,15,41,true);
                    hall(63,114,-1,22,48,7.95,3.38,Roof.WING,Shell.GLAZED);
                    a=hall(107,141,1,24,45,7.2,3.24,Roof.FAN,Shell.OPEN);
                    gate(88,18,7.8,2.50,Roof.HIP,false);
                    gate(edge-6,24,9.9,3.2,Roof.FAN,true);
                    // The signature tour actually crosses onto the pond deck.
                    // It is not a camera path over a decorative water plane.
                    connector(69.05,13.46);
                    add(69.05,0);
                    tour.add(new Point(69.05,1.60,20.0));
                }
                case 6 -> {
                    a=hall(62,134,1,18,61,12.6,5.7,Roof.STACK,Shell.TIMBER);
                    hall(116,156,-1,24,66,13.7,6.2,Roof.HIGH,Shell.GLAZED);
                    belvedere(67,-1,25,true,Roof.STACK);
                    terminalPaving(120,159,-20,17);
                    gate(105,26,11.2,4.5,Roof.WING,false);
                    gate(edge-6,31,15.3,4.95,Roof.STACK,true);
                }
                case 7 -> {
                    for(int i=0;i<3;i++){
                        double x=60+13*i;
                        hall(x,x+11,1,11,24+4*i,5.5+i*.36,2.14,Roof.GABLE,Shell.OPEN);
                    }
                    hall(65,89,-1,16,32,6.8,3.17,Roof.WING,Shell.TIMBER);
                    court(90,105,-1,10,24,false);
                    gate(edge-6,16,7.5,3.04,Roof.HIP,true);
                    tour(77,-25);
                }
                case 8 -> {
                    terminalPaving(61,142,-28,28);
                    court(74,114,1,11,30,false);
                    court(73,113,-1,11,34,b.terrain==Terrain.WATER);
                    hall(67,94,1,33,59,8.1,3.6,Roof.GABLE,Shell.TIMBER);
                    deck(68,73.6,21,34);
                    a=hall(119,147,1,17,58,11.5,5.25,Roof.HIGH,Shell.GLAZED);
                    gate(70,27,12.5,4.0,Roof.HIP,false);
                    gate(115,22,10.3,3.9,Roof.WING,false);
                    gate(edge-6,28,10.95,3.98,Roof.STACK,true);
                    tour(a,40);
                }
                case 9 -> {
                    a=hall(62,110,-1,17,51,10.2,4.3,Roof.HIGH,Shell.BRICK);
                    hall(76,118,1,21,51,8.45,3.55,Roof.GABLE,Shell.TIMBER);
                    court(110,126,-1,11,27,false);
                    gate(91,20,9.25,3.66,Roof.HIP,false);
                    gate(edge-6,24,11.1,4.85,Roof.WING,true);
                    tour(a,-35);
                }
                case 10 -> {
                    terminalPaving(58,154,-49,49);
                    a=hall(76,145,1,20,71,14.78,7.95,Roof.HIGH,Shell.TIMBER);
                    hall(73,143,-1,21,68,12.7,6.7,Roof.STACK,Shell.GLAZED);
                    hall(61,75,1,14,34,6.65,2.3,Roof.HIP,Shell.OPEN);
                    hall(144,158,-1,14,35,7.46,2.81,Roof.HIP,Shell.OPEN);
                    gate(108,25,12.04,3.66,Roof.GABLE,false);
                    gate(edge-6,35,15.1,4.8,Roof.HIGH,true);
                    tour(a,48);
                }
                case 11 -> {
                    hall(65,99,1,25,48,8.2,3.9,Roof.FAN,Shell.OPEN);
                    a=hall(93,126,-1,21,53,9.3,4.6,Roof.WING,Shell.GLAZED);
                    court(64,92,-1,10,24,true);
                    court(98,128,1,11,31,true);
                    gate(edge-6,21,9.2,3.6,Roof.FAN,true);
                    tour(a,-32);
                }
                case 12 -> {
                    a=hall(63,109,1,17,42,7.9,3.6,Roof.GABLE,Shell.TIMBER);
                    hall(69,102,-1,23,47,8.6,3.64,Roof.WING,Shell.GLAZED);
                    court(63,82,-1,10,21,false);
                    court(90,110,-1,10,21,false);
                    gate(87,19,8.1,3.25,Roof.GABLE,false);
                    gate(edge-6,23,10.1,4.5,Roof.HIP,true);
                    tour(a,26);
                }
                case 13 -> {
                    terminalPaving(57,186,-74,74);
                    court(74,117,1,11,31,false);
                    court(75,115,-1,11,31,true);
                    hall(72,122,1,34,69,14.8,6.4,Roof.STACK,Shell.TIMBER);
                    hall(69,119,-1,34,70,12.1,5.5,Roof.HIGH,Shell.GLAZED);
                    hall(72,119,1,72,111,13.9,5.1,Roof.GABLE,Shell.BRICK);
                    hall(69,117,-1,73,102,11.2,5.48,Roof.WING,Shell.TIMBER);
                    a=hall(126,175,1,19,68,17.4,7.2,Roof.HIGH,Shell.GLAZED);
                    hall(121,176,-1,21,63,15.6,6.6,Roof.STACK,Shell.TIMBER);
                    hall(145,179,1,72,108,11.2,4.75,Roof.HIP,Shell.OPEN);
                    hall(144,176,-1,69,96,10.7,4.2,Roof.GABLE,Shell.OPEN);
                    gate(117,31,15.25,5.95,Roof.WING,false);
                    gate(edge-6,48,23.7,7.6,Roof.HIGH,true);
                    tour(a,47);
                }
                case 14 -> {
                    hall(62,78,1,17,46,7.55,3.15,Roof.GABLE,Shell.TIMBER);
                    hall(82,108,1,12,37,6.95,2.63,Roof.FAN,Shell.OPEN);
                    a=hall(70,111,-1,20,62,8.8,3.8,Roof.HIP,Shell.BRICK);
                    court(91,113,1,40,61,false);
                    gate(edge-6,23,9.2,3.85,Roof.WING,true);
                    tour(a,-46);
                }
                case 15 -> {
                    terminalPaving(69,147,-16,16);
                    hall(79,146,1,22,62,13.8,5.4,Roof.WING,Shell.BRICK);
                    hall(111,146,-1,25,69,12.17,5.35,Roof.GABLE,Shell.GLAZED);
                    belvedere(66,-1,31,true,Roof.HIGH);
                    gate(110,22,13.27,3.8,Roof.GABLE,false);
                    gate(edge-6,26,13.84,4.7,Roof.STACK,true);
                }
                case 16 -> {
                    terminalPaving(57,186,-64,64);
                    court(66,105,-1,11,26,false);
                    court(113,153,1,11,29,true);
                    hall(63,101,1,24,79,13.61,6.45,Roof.HIGH,Shell.BRICK);
                    hall(69,107,-1,30,79,14.2,5.3,Roof.WING,Shell.TIMBER);
                    // Also used as the compact fallback in old Y=286
                    // worlds. Reserve enough height for both roof tiers
                    // and their ridge tips, not just the occupied hall.
                    a=hall(109,159,-1,23,81,13.28,6.3,Roof.STACK,Shell.GLAZED);
                    hall(145,181,1,32,97,13.97,6.19,Roof.GABLE,Shell.BRICK);
                    hall(109,139,1,37,71,11.79,4.82,Roof.HIP,Shell.OPEN);
                    hall(148,182,-1,85,112,13.5,4.4,Roof.HIP,Shell.TIMBER);
                    for(int i=0;i<4;i++)gate(67+29*i,20+2.3*i,9.82+2.05*i,4.25+i*.65,i%2==0?Roof.HIP:Roof.GABLE,false);
                    gate(edge-6,38,20.70,7.04,Roof.STACK,true);
                    tour(a,-49);
                }
                case 17 -> {
                    court(61,78.3,1,10,28,true);
                    hall(65,110,-1,19,42,8.83,3.62,Roof.WING,Shell.GLAZED);
                    hall(95,118,1,29,51,7.6,2.91,Roof.GABLE,Shell.GLAZED);
                    belvedere(83,1,16,true,Roof.FAN);
                    gate(edge-6,20,8.07,3.83,Roof.HIP,true);
                }
                case 18 -> {
                    terminalPaving(62,151,-45,45);
                    court(82,116,-1,11,29,false);
                    hall(63,96,1,14,57,9.8,4.02,Roof.GABLE,Shell.BRICK);
                    hall(99,148,1,22,60,12.2,5.25,Roof.HIP,Shell.GLAZED);
                    a=hall(115,150,-1,20,66,11.7,5.45,Roof.FAN,Shell.TIMBER);
                    hall(63,82,-1,29,57,8.9,3.57,Roof.WING,Shell.OPEN);
                    gate(80,22,9.9,3.7,Roof.GABLE,false);
                    gate(edge-6,26,13.25,5.26,Roof.STACK,true);
                    tour(a,-42);
                }
                default -> {
                    terminalPaving(60,179,-71,71);
                    court(74,124,1,12,33,true);
                    court(75,127,-1,12,39,false);
                    hall(68,120,1,37,86,13.9,6.62,Roof.WING,Shell.GLAZED);
                    hall(69,126,-1,42,91,13.4,5.79,Roof.HIGH,Shell.TIMBER);
                    hall(126,171,-1,18,46,12.2,5.45,Roof.WING,Shell.TIMBER);
                    a=hall(127,177,1,19,89,15.2,7.28,Roof.HIGH,Shell.GLAZED);
                    hall(124,174,-1,52,96,13.2,6.28,Roof.STACK,Shell.BRICK);
                    gate(121,33,15.2,5.79,Roof.GABLE,false);
                    gate(edge-6,40,20.43,7.49,Roof.STACK,true);
                    tour(a,54);
                }
            }
            forecourtFurniture(ord);
            b.walks.put(Walk.PUBLIC_GALLERY,List.copyOf(tour));
        }
    }
}
