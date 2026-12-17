package rail380.app;

import java.util.List;
import java.util.HashSet;
import static rail380.app.LocalStation.*;

/** Two real, walk-up station fixtures per branch, in the station collision frame.
 * The library holds original scene notes, not claims about the real places.
 */
public final class StationInteriors {
    private StationInteriors(){}
    public enum Kind { ROUTE, DISPLAY, CARDS, MODEL, CONSOLA, LANTERN, BOARD, GARDEN, WORKBENCH, SCORE }
    public record Service(String label,Kind kind,String note,int color){}
    public record Pair(Service waiting,Service arrival){}
    public record Device(Service service,Point center,int side,Point approach,int wing){}
    public record Hit(Device device){}
    private static final int BRASS=0xc29755, PORCELAIN=0xf1e0b7, WALNUT=0x77523c, INK=0x233d3d;
    private static Service s(String title,Kind kind,String note,int color){return new Service(title,kind,note,color);}
    public static Pair services(int i){
        return switch(i+1){
            case 2 -> new Pair(s("晓岭星图台",Kind.CARDS,"合上星图前认准金色横标。候车区在安检后，二站台须经天桥。",0x547b96),s("夜航刻度盘",Kind.DISPLAY,"先看站台，不要只看一个车次。两侧是同一环线，下一站不同。",0x566393));
            case 3 -> new Pair(s("桃坞茶席图",Kind.BOARD,"茶桌两端留给拉箱的旅客。中央直道不摆座，往站台沿金线。",0xb66e67),s("桃核种子柜",Kind.GARDEN,"靠门三格是扁核、圆核、长核的模型。种子柜外是到达通道。",0x879651));
            case 4 -> new Pair(s("重门城防沙盘",Kind.MODEL,"沙盘中错开的两道门对应白马重门的前院与后场，轴线不相通。",0xa35d38),s("石驿铺路样台",Kind.WORKBENCH,"从左往右是石基层、碎石带、压平的路面，都是工坊样件。",0x946f50));
            case 5 -> new Pair(s("船肋剖样台",Kind.WORKBENCH,"本台把龙骨和弧形肋材分列；出站后可走石桥侧廊看河埠。",0x5d827e),s("河埠散客图",Kind.ROUTE,"地面青线过出站闸机；河埠茶座在到达侧，入口不走茶桌之间。",0x43878a));
            case 6 -> new Pair(s("地宫水位尺",Kind.CONSOLA,"水位尺显示三段模型水位，不是实测。本站安检在地下，地面同一位置不是楼下检票口。",0x368795),s("水镜换乘图",Kind.ROUTE,"地下厅分别上行到两个站台；回街面找上行长阶，勿跟站台上行标识走。",0x5895a4));
            case 7 -> new Pair(s("承云观车时刻",Kind.DISPLAY,"东塔观车廊要从站前自东侧拾阶，站台天桥不是观车廊。",0x689d9d),s("云廊层高剖图",Kind.MODEL,"模型上檐下的一条青线是观车廊；两座楼下是列车通道，不是上楼入口。",0x52878c));
            case 8 -> new Pair(s("疏林兰蕙牌",Kind.GARDEN,"叶形分宽、窄、舒展三格，出站侧另有压花样件。",0x749c65),s("压花封存台",Kind.WORKBENCH,"棕木压板之间有衬纸样，先平压、再晾透、最后封在册页。",0x799a66));
            case 9 -> new Pair(s("八面书堂索引",Kind.CARDS,"浅色是游记，深色是地方故事。书桌外的金线一直通向检票。",0x915c7d),s("讲习排座图",Kind.BOARD,"前排靠讲台，后排留过路；去站外请认青色出站线。",0x9666a0));
            case 10 -> new Pair(s("会馆戏目牌",Kind.SCORE,"节目板标出开场、过门和收场的位置；这是布景示意，不是正在售演出票。",0xb95a43),s("票友茶座席卡",Kind.CARDS,"靠内侧为票友围桌，尾端留走道。出站不需要穿过戏台。",0xc87351));
            case 11 -> new Pair(s("青石碾米剖件",Kind.CONSOLA,"粗格是稻壳，正中为碾辊模型，右边是米粒筛选示意。",0xb58137),s("稻种分栏盒",Kind.GARDEN,"长粒与圆粒模型分列，纸签不是商店价格。",0xa59151));
            case 13 -> new Pair(s("双港散客图",Kind.ROUTE,"候船长桌设在候车侧。到车站出口先走青线，再选水边步道。",0x4a8da0),s("双港潮位尺",Kind.CONSOLA,"台上蓝格为示意刻度，不代表实时水位。岸边两廊从广场分流。",0x4496aa));
            case 14 -> new Pair(s("月园灯位图",Kind.LANTERN,"小方灯按外疏内密排列。下水边看灯需从站前步道绕行。",0x6b7fa6),s("月廊夜读册",Kind.CARDS,"两页之间是借阅样签，靠墙读书，下车的旅客走青线。",0x666c9f));
            case 15 -> new Pair(s("桐荫阅览索引",Kind.CARDS,"上格为地方游记，下格为站苑小记。正中阅读道可双向过人。",0xaa8050),s("桐荫活字版",Kind.WORKBENCH,"木版上从右向左读；纸样和印杵是本地布景，不需要消耗物品。",0x956140));
            case 16 -> new Pair(s("朱阙莲灯盘",Kind.LANTERN,"由外圈沿莲瓣灯位往里看，但到朱阙台要从站前绕莲池拾阶。",0xc36849),s("礼乐小谱",Kind.SCORE,"金色竖线标出换节，从左往右依次是引、和、尾。",0xb55655));
            case 17 -> new Pair(s("梯田水路图",Kind.MODEL,"浅格是进水口，青格沿田埂下行。真正的观田台要沿站前外廊登高。",0x6a9862),s("围炉沏茶台",Kind.WORKBENCH,"低格为茶杯，高格为煮水样壶。出站动线留在家具前方。",0x81905c));
            case 18 -> new Pair(s("红岩层序样匣",Kind.CONSOLA,"从红层到浅层是本站岩台的配色演示，不是真实地质层序。",0xbb7755),s("岩生花谷牌",Kind.GARDEN,"小簇紧靠台边，留出岩谷中央步行线。站外岩台的步道另走。",0x839063));
            case 19 -> new Pair(s("青花制坯样轮",Kind.WORKBENCH,"依次查看坯、施青、烧后样片。窑市在街下，跨街瓷廊在上层。",0x638bb3),s("窑市三层图",Kind.MODEL,"票务在本层；往拱窑看下行灯，往跨街瓷廊看上行梯，不共一条楼梯。",0x5277a0));
            case 20 -> new Pair(s("湖亭连廊图",Kind.ROUTE,"临水茶亭是站苑支路，出站后循水边折桥，不踏方形水面。",0x599ca3),s("水鸟剪影匣",Kind.CARDS,"并排图样按浮水、踱岸、振翅排列。离站请转回青色动线。",0x5d9aa5));
            case 21 -> new Pair(s("长原对弈残局",Kind.BOARD,"棋盘目前东边三颗、西边四颗是摆样；等待时可循桌边观棋，不堵中央道。",0x73916b),s("棋庭复盘谱",Kind.SCORE,"排成三格的谱例是开局、转折、收束。靠站外方向可去庭院看大盘。",0xb18b55));
            case 22 -> new Pair(s("光影小节目",Kind.SCORE,"三幅浮屏是同一庭院的晨、中、暮。去真正的高廊请从广场先找上阶。",0x9878aa),s("高廊照面灯",Kind.LANTERN,"从下街仰看楼身，灯带指向空中步道；到达侧继续朝青线出站。",0xa582a1));
            default -> throw new IllegalArgumentException("not a branch");
        };
    }

    private static Device device(List<Room> rooms,int index,int wing){
        var r=rooms.get(wing);var a=r.inside();int d=wing==0?1:-1;
        Pair pair=services(index);
        return new Device(wing==0?pair.waiting():pair.arrival(),
                new Point(a.x(),a.y()+1.33,a.z()+d*2.04),d,a,wing);
    }
    public static List<Device> devices(Layout l){
        return !Circuit.main(l.index())&&l.rooms().size()>=2?List.of(device(l.rooms(),l.index(),0),device(l.rooms(),l.index(),1)):List.of();
    }
    /** The worker stands beside the doorway, never on the player's
     * aiming point or between the centre aisle and the interactive fixture. */
    public static Point staff(Layout l,int wing){
        if(wing<0||wing>=2||devices(l).size()!=2)return l.anchor(Spot.SERVICE_DESK);
        Point at=l.rooms().get(wing).threshold();
        int side=wing==0?1:-1,preferred=wing==0?-1:1;
        for(double dz:new double[]{.89,1.28,1.72,.70,2.07}){
            for(int lateral:new int[]{preferred,-preferred})for(double dx:new double[]{1.23,1.49,1.74,2.00}){
                double x=at.x()+lateral*dx,z=at.z()+side*dz,y=at.y();
                boolean free=true,floor=false;
                for(Box p:l.boxes()){
                    if(!p.solid())continue;
                    if(p.intersects(x-.302,y+.002,z-.302,x+.302,y+1.98,z+.302)){free=false;break;}
                    if(Math.abs(p.y1()-y)<.004&&p.x0()<=x-.29&&p.x1()>=x+.29&&p.z0()<=z-.29&&p.z1()>=z+.29)floor=true;
                }
                if(free&&floor)return new Point(x,y,z);
            }
        }
        // All supported branch layouts have a side mark; do not put a
        // fallback worker in the exhibit's viewing aisle.
        return l.anchor(Spot.SERVICE_DESK);
    }

    static void fit(Builder b){
        for(int i=0;i<2;i++){
            Device d=device(b.rooms,b.index,i);
            furnish(b,d);
        }
        routeSigns(b);
        exitBooth(b);
    }
    private static void part(Builder b,Device d,double u,double y,double z,double U,double Y,double Z,int rgb,Part p,boolean solid){
        if(!(u<U&&y<Y&&z<Z))throw new IllegalArgumentException("invalid fixture box "+d.service().label());
        var t=d.center();
        double a=t.z()+d.side()*z,c=t.z()+d.side()*Z;
        b.box(t.x()+u,t.y()+y,Math.min(a,c),t.x()+U,t.y()+Y,Math.max(a,c),rgb,solid,p);
    }
    private static void furnish(Builder b,Device d){
        int tint=d.service().color();
        // Top lip protrudes by 8 mm beyond the interactable face. The solid
        // furniture is the exact target, not an invisible interaction sphere.
        part(b,d,-.43,-1.33,-.11,.43,-.42,.39,WALNUT,Part.FURNITURE,true);
        part(b,d,-.58,-.43,-.18,.58,-.32,.43,BRASS,Part.FURNITURE,true);
        part(b,d,-.47,-.32,-.092,.47,.35,.092,INK,Part.FURNITURE,true);
        part(b,d,-.45,-.27,-.094,.45,.30,-.092,tint,Part.MARKING,false);
        switch(d.service().kind()){
            case ROUTE -> {
                for(int j=-3;j<=3;j++){
                    double x=j*.112,y=Math.sin(j*.81)*.073;
                    part(b,d,x-.037,y-.035,-.113,x+.037,y+.035,-.096,j%3==0?PORCELAIN:BRASS,Part.LIGHT,false);
                    if(j<3)part(b,d,x+.037,y-.019,-.106,x+.092,y+.019,-.096,BRASS,Part.MARKING,false);
                }
            }
            case DISPLAY -> {
                part(b,d,-.38,.075,-.102,.38,.16,-.094,PORCELAIN,Part.LIGHT,false);
                part(b,d,-.38,-.071,-.102,.38,.006,-.094,BRASS,Part.LIGHT,false);
                for(int j=-3;j<=3;j++)part(b,d,j*.11-.018,-.18,-.105,j*.11+.018,.22,-.103,INK,Part.MARKING,false);
            }
            case CARDS -> {
                for(int j=0;j<5;j++){
                    double u=(j-2)*.147;
                    part(b,d,u-.051,-.173+j*.026,-.163,u+.051,.144+j*.028,-.099,j%2==0?PORCELAIN:BRASS,Part.MARKING,false);
                }
            }
            case MODEL -> {
                for(int j=0;j<7;j++){
                    double x=(j-3)*.112;
                    part(b,d,x-.056,-.203,-.133,x+.056,.13-.019*(j-3)*(j-3),-.099,j%2==0?BRASS:PORCELAIN,Part.MARKING,false);
                    part(b,d,x-.023,-.201,-.133,x+.023,-.053,-.132,INK,Part.MARKING,false);
                }
            }
            case CONSOLA -> {
                for(int j=0;j<9;j++){
                    double y=-.216+j*.057;
                    part(b,d,-.105,y,-.139,.129+(j%3==0?.18:.07),y+.021,-.101,j%2==0?PORCELAIN:BRASS,Part.MARKING,false);
                }
                part(b,d,-.335,-.22,-.112,-.245,.223,-.101,PORCELAIN,Part.LIGHT,false);
            }
            case LANTERN -> {
                for(int j=0;j<8;j++){
                    double a=j*Math.PI/4,x=.265*Math.cos(a),y=.17*Math.sin(a);
                    part(b,d,x-.044,y-.043,-.142,x+.044,y+.043,-.095,PORCELAIN,Part.LIGHT,false);
                }
                part(b,d,-.065,-.065,-.138,.065,.065,-.098,BRASS,Part.LIGHT,false);
            }
            case BOARD -> {
                for(int j=-3;j<=3;j++){
                    part(b,d,-.36,j*.056-.008,-.125,.36,j*.056+.008,-.108,BRASS,Part.MARKING,false);
                    part(b,d,j*.102-.009,-.177,-.115,j*.102+.009,.177,-.108,BRASS,Part.MARKING,false);
                    double k=Math.sin(j*1.44);
                    part(b,d,j*.101-.036,k*.12-.023,-.145,j*.101+.036,k*.12+.023,-.126,j%2==0?PORCELAIN:INK,Part.MARKING,false);
                }
            }
            case GARDEN -> {
                for(int i=-2;i<=2;i++){
                    double x=i*.17,h=.15+.05*(i*i%3);
                    part(b,d,x-.042,-.218,-.142,x+.042,h,-.096,BRASS,Part.MARKING,false);
                    part(b,d,x-.064,h-.07,-.151,x+.062,h+.03,-.106,PORCELAIN,Part.MARKING,false);
                }
            }
            case WORKBENCH -> {
                for(int i=-2;i<=2;i++){
                    double x=i*.153,y=.09-.047*Math.abs(i);
                    part(b,d,x-.048,-.218,-.134,x+.048,y,-.108,BRASS,Part.MARKING,false);
                    part(b,d,x-.061,y,-.151,x+.061,y+.047,-.111,PORCELAIN,Part.MARKING,false);
                }
            }
            case SCORE -> {
                for(int i=-3;i<=3;i++){
                    double x=i*.107,y=.15*Math.sin(i*.8);
                    part(b,d,x-.026,-.156,-.131,x+.026,y+.033,-.107,BRASS,Part.MARKING,false);
                    part(b,d,x-.041,y+.033,-.143,x+.045,y+.071,-.108,PORCELAIN,Part.MARKING,false);
                }
            }
        }
        var p=d.center();
        // Elevated caption along the working face; no floating collision
        // or additional anchor in the gate/guide records.
        b.signs.add(new Sign(Spot.WAITING,new Point(p.x(),p.y()+.74,p.z()-d.side()*.153),0,-d.side(),3.65,.50,d.service().label()));
        b.signs.add(new Sign(Spot.WAITING,new Point(p.x(),p.y()-.59,p.z()-d.side()*.157),0,-d.side(),2.10,.23,"空手右键使用"));
    }

    private static void ribbon(Builder b,double a,double z,double x,double Z,double y,int color){
        b.box(a,y+.025,z,x,y+.033,Z,color,false,Part.MARKING);
    }
    private static void sign(Builder b,Point p,int normal,int rgb,String text,double width){
        double z=p.z(),x=p.x(),y=p.y();
        b.box(x-.05,y-.34,z-width/2,x+.05,y+.34,z+width/2,rgb,false,Part.SIGN);
        b.signs.add(new Sign(Spot.WAITING,new Point(x+.014*normal,y,z),normal,0,width,.63,text));
    }
    private static void exitDirection(Builder b,Point p,Point q){
        double dx=q.x()-p.x(),dz=q.z()-p.z();
        double distance=Math.hypot(dx,dz);
        if(distance<1)return;
        int nx=Math.abs(dx)>=Math.abs(dz)?(dx<0?1:-1):0;
        int nz=nx==0?(dz<0?1:-1):0;
        double x=p.x()+dx/distance*Math.min(2.38,distance*.7);
        double z=p.z()+dz/distance*Math.min(2.38,distance*.7);
        double y=p.y()+2.785,we=3.55;
        // Back away from the track even for a purely visual hanging sign.
        if(nx==0&&p.x()<OTHER_EDGE)x=Math.min(x,OTHER_EDGE-we*.5-.075);
        double X=nx==0?we*.5:.056,Z=nz==0?we*.5:.056;
        b.box(x-X,y-.255,z-Z,x+X,y+.265,z+Z,0x226360,false,Part.SIGN);
        b.signs.add(new Sign(Spot.EXIT,new Point(x,y,z),nx,nz,we,.49,"出站 走青线"));
    }
    private record Mark(long x,long y,long z,boolean gold){}
    private static void routeSigns(Builder b){
        var g=b.anchors.get(Spot.SECURITY);
        var e=b.anchors.get(Spot.ENTRY);
        var a=b.anchors.get(Spot.WAITING);
        if(g==null||e==null||a==null)return;
        double y=g.y();
        sign(b,new Point(g.x()+1.24,y+2.78,0),1,0x274b4b,"购票向右  安检直行",7.8);
        sign(b,new Point(a.x()+3.35,y+2.40,8.1),1,0x665229,y<0?"一站台上行":"一站台直行",4.7);
        // Each platform has its own first direction; both approaches share
        // only the actually connected common tail, including the exit reader.
        for(var id:List.of(Walk.EAST_TO_EXIT,Walk.WEST_TO_EXIT)){
            var path=b.walks.get(id);
            if(path!=null&&path.size()>1)exitDirection(b,path.getFirst(),path.get(1));
        }
        var marked=new HashSet<Mark>();
        var floors=b.boxes.stream().filter(v->v.solid()&&
                (v.part()==Part.WALKABLE||v.part()==Part.STAIR)).toList();
        for(Walk walk:List.of(Walk.HALL_TO_EAST,Walk.EAST_TO_EXIT,Walk.WEST_TO_EXIT)){
            var route=b.walks.get(walk);if(route==null)continue;
            boolean gold=walk==Walk.HALL_TO_EAST;
            int rgb=gold?0xe0b743:0x389584;
            for(int i=1;i<route.size();i++){
                Point p=route.get(i-1),q=route.get(i);
                if(Math.abs(p.y()-q.y())>.002||Math.min(p.x(),q.x())<(gold?8.8:-32)||Math.max(p.x(),q.x())>e.x()+2.8)continue;
                double dx=q.x()-p.x(),dz=q.z()-p.z(),length=Math.hypot(dx,dz);
                if(length<.7)continue;
                int n=Math.max(1,(int)(length/1.45));
                for(int j=0;j<n;j++){
                    double h=(j+.5)/n,x=p.x()+dx*h,z=p.z()+dz*h;
                    // Same-height routes only. Each guide tile has its own
                    // real footing and is added once when the two routes join.
                    boolean floor=floors.stream().anyMatch(v->Math.abs(v.y1()-p.y())<.005&&
                            v.x0()<=x-.21&&v.x1()>=x+.21&&v.z0()<=z-.21&&v.z1()>=z+.21);
                    var key=new Mark(Math.round(x*200),Math.round(p.y()*1000),Math.round(z*200),gold);
                    if(!floor||!marked.add(key))continue;
                    // Shift the golden guidance slightly from the physical
                    // join's turquoise line so surface colors do not coincide.
                    double at=p.y()+(gold?0:.013);
                    if(Math.abs(dx)>=Math.abs(dz))ribbon(b,x-.217,z-.115,x+.217,z+.115,at,rgb);
                    else ribbon(b,x-.115,z-.217,x+.115,z+.217,at,rgb);
                }
            }
        }
    }

    private static void exitBooth(Builder b){
        var sill=ExitGate.small(b.index,b.anchors.get(Spot.SECURITY));
        double x=sill.x(),y=sill.y(),z=sill.z(),w=sill.width();
        for(int dir:new int[]{-1,1}){
            double c=z+dir*(w+.19);
            b.box(x-.59,y,c-.18,x+.59,y+1.04,c+.18,b.stone,true,Part.CHECKPOINT);
            b.box(x-.61,y+1.04,c-.188,x+.61,y+1.14,c+.188,INK,true,Part.CHECKPOINT);
            // The light identifies the exit apparatus; it does not announce
            // fare approval before an actual outbound crossing.
            b.box(x-.49,y+1.14,c-.083,x-.39,y+1.182,c+.083,0x6bdfb4,false,Part.LIGHT);
            for(double a:new double[]{-.41,.41})
                b.box(x+a-.038,y+1.14,c-.05,x+a+.038,y+2.47,c+.05,b.tile,true,Part.COLUMN);
            b.box(x-.43,y+1.30,c-.031,x+.43,y+2.42,c+.031,0x507971,true,Part.GLASS);
        }
        // Both brass nosings sit on the true gate plane, never under stairs.
        ribbon(b,x-.045,z-w,x+.045,z+w,y,0x5ad4ae);
        ribbon(b,x-.24,z-w+.04,x-.195,z+w-.04,y,BRASS);
        sign(b,new Point(x-.10,y+2.82,z),-1,0x226360,"出站闸机",3.26);
        sign(b,new Point(x+.10,y+2.82,z),1,0x425652,"出站专用",3.26);
        if(y<0){
            // Glass separates the z=-10 exit lane from the rest of the
            // lower concourse. Stop before the arrival room threshold at
            // x=54.10, preserving its original transverse accessibility.
            for(int dir:new int[]{-1,1}){
                double q=z+dir*(w+.09);
                b.box(x-3.26,y,q-.075,x+.61,y+.66,q+.075,b.stone,true,Part.WALL);
                b.box(x-3.26,y+.66,q-.054,x+.61,y+2.55,q+.054,0x558479,true,Part.GLASS);
                b.box(x-3.28,y+2.55,q-.075,x+.67,y+2.64,q+.075,INK,true,Part.EAVE);
                double end=dir<0?-19.13:-5.20,lo=Math.min(q,end),hi=Math.max(q,end);
                b.box(x-.075,y,lo,x+.075,y+.65,hi,b.stone,true,Part.WALL);
                b.box(x-.044,y+.65,lo,x+.044,y+2.60,hi,0x558479,true,Part.GLASS);
            }
            sign(b,new Point(17.65,y+2.64,1.63),1,0x665229,"二站台 走地下通道",5.8);
        }else{
            b.signs.add(new Sign(Spot.WAITING,new Point(19.15,y+2.66,-20.83),0,1,4.62,.61,"二站台 经天桥"));
        }
    }

    private static double intersection(double x,double y,double z,double dx,double dy,double dz,
            double a,double b,double c,double A,double B,double C){
        double min=0,max=2.85;
        double[] p={x,y,z},v={dx,dy,dz},lo={a,b,c},hi={A,B,C};
        for(int i=0;i<3;i++){
            if(Math.abs(v[i])<1e-9){if(p[i]<lo[i]||p[i]>hi[i])return Double.POSITIVE_INFINITY;continue;}
            double s=(lo[i]-p[i])/v[i],t=(hi[i]-p[i])/v[i];
            min=Math.max(min,Math.min(s,t));max=Math.min(max,Math.max(s,t));
            if(max<min)return Double.POSITIVE_INFINITY;
        }
        return min;
    }
    public static Hit pick(Layout l,Passenger.Place feet,double eyeY,double dx,double dy,double dz){
        double span=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(!Double.isFinite(eyeY)||!Double.isFinite(span)||span<1e-7||eyeY<feet.y()+.6||eyeY>feet.y()+1.86)return null;
        dx/=span;dy/=span;dz/=span;
        for(Device d:devices(l)){
            var p=d.center();var a=d.approach();
            if(feet.y()<a.y()-.14||feet.y()>a.y()+.64||Math.hypot(feet.x()-p.x(),feet.z()-p.z())>3.15||
                    (p.z()-feet.z())*d.side()<.13)continue;
            var x=feet.x();var z=feet.z();
            double hit=intersection(x,eyeY,z,dx,dy,dz,p.x()-.47,p.y()-.32,p.z()-.092,p.x()+.47,p.y()+.35,p.z()+.092);
            if(!Double.isFinite(hit))continue;
            if(!obstructed(l,x,eyeY,z,dx,dy,dz,hit))return new Hit(d);
        }
        return null;
    }
    static boolean obstructed(Layout l,double x,double eyeY,double z,double dx,double dy,double dz,double hit){
        double X=x+dx*hit,Y=eyeY+dy*hit,Z=z+dz*hit;
        for(Box q:l.boxes())if(q.solid()&&q.intersects(Math.min(x,X)-.001,
                Math.min(eyeY,Y)-.001,Math.min(z,Z)-.001,Math.max(x,X)+.001,
                Math.max(eyeY,Y)+.001,Math.max(z,Z)+.001) &&
                intersection(x,eyeY,z,dx,dy,dz,q.x0(),q.y0(),q.z0(),q.x1(),q.y1(),q.z1())<hit-1e-6)return true;
        return false;
    }
    public static String response(Hit hit,Fleet f,int station){
        var s=hit.device().service();
        var layout=f==null?null:f.route.layout(station);
        boolean compact=layout!=null&&layout.design().equals(StationDistrict.design(station));
        String notice=s.label()+" · "+(compact
            ?"当前高度使用紧凑站房。廊架和楼层以现场路标为准，主题器材是站苑展品。"
            :s.note());
        if(s.kind()==Kind.DISPLAY&&f!=null){
            for(int lane=0;lane<2;lane++){
                int train=f.next(station,lane);
                String state=!f.running()?"暂停":f.held(train)?"暂缓":((f.eta(station,lane)+19)/20)+" 秒";
                notice+="\n"+(lane+1)+" 站台  "+Circuit.number(train)+"  "+state;
            }
        }
        if(s.kind()==Kind.ROUTE&&f!=null){
            notice+="\n"+StationAccess.instructions(layout);
        }
        return notice;
    }
}
