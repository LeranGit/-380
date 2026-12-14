package rail380.app;

import rail380.app.LocalStation.Layout;
import rail380.app.LocalStation.Point;
import rail380.app.LocalStation.Walk;

/**
 * A voluntary, player-local souvenir. Nothing from this class is serialized,
 * sent to the server, entered in the inventory or used as proof of fare.
 * The quiet point is the actual end of the built side path, not the start of
 * a stair or a region along the path to the train.
 */
public final class StationPrint {
    private static final int REST=20, HOLD=10, READ=110;
    private static final double SQUARE=.10*.10;
    public record Card(int number,String station,String title,String line,int plate){}
    private Circuit circuit;
    private int plate=-1,rest,hold;
    private boolean armed;
    private double x,y,z;
    private Card card;

    public void clear(){
        circuit=null;plate=-1;rest=hold=0;card=null;armed=false;
    }
    public Card card(){return card;}
    public boolean glint(){return armed&&rest>=REST&&rest<REST+46&&card==null&&hold<HOLD;}

    private static boolean near(Passenger.Place at,Point p){
        return Math.abs(at.y()-p.y())<.15 && Math.hypot(at.x()-p.x(),at.z()-p.z())<1.18;
    }

    public static int number(int index){
        if(Circuit.main(index)||index<0||index>=Circuit.STOPS)throw new IllegalArgumentException("no local print");
        return index<Circuit.MID?index-1:index-2;
    }
    static int location(Layout l,Passenger.Place at){
        return near(at,l.walk(Walk.PUBLIC_GALLERY).getLast())?number(l.index()):-1;
    }
    /**
     * Called at the client tick rate. Holding still matters more than frame rate.
     * Sightseeing is opt-in: release crouch, enter any UI or leave to dismiss.
     * Timeout stays latched until released or the player leaves the point.
     */
    public void tick(Circuit loop,double wx,double wy,double wz,boolean available,boolean crouching){
        if(!available||loop==null||!Double.isFinite(wx)||!Double.isFinite(wy)||!Double.isFinite(wz)){
            clear();return;
        }
        int i=loop.nearest(wx,wz);
        if(Circuit.main(i)){clear();return;}
        var p=Passenger.local(loop.site(i),wx,wy,wz);
        // Broad phase first: never instantiate a district while passing on the line.
        if(!StationAccess.vicinity(p.x(),p.z(),0)||p.x()<32){clear();return;}
        var l=loop.layout(i);
        int which=location(l,p);
        if(which<0){clear();return;}
        if(loop!=circuit||which!=plate||(wx-x)*(wx-x)+(wy-y)*(wy-y)+(wz-z)*(wz-z)>SQUARE){
            clear();plate=which;circuit=loop;x=wx;y=wy;z=wz;
        }
        if(rest<REST+46)rest++;
        if(!crouching){hold=0;card=null;armed=rest>=REST;return;}
        if(!armed)return;
        if(hold<HOLD+READ)hold++;
        if(hold==HOLD)card=new Card(i+1,loop.name(i),l.design().title(),line(which),which);
        if(hold>=HOLD+READ)card=null;
    }

    /** Original captions echo the individual building and its line of sight. */
    private static String line(int p){
        return switch(p){
            case 0 -> "星图合上了，早班车刚好到。";
            case 1 -> "一弯红墙，盛了半院春天。";
            case 2 -> "重门一开，白马过隙。";
            case 3 -> "楼上挂一盏，水底也亮一盏。";
            case 4 -> "水里那班车，开向倒悬的月。";
            case 5 -> "云在廊外，列车从脚下过。";
            case 6 -> "花落在树下，香留在阁上。";
            case 7 -> "一庭天光，裁成八面。";
            case 8 -> "戏散了，台上还有一轮月。";
            case 9 -> "一穗灯火，照着半街秋收。";
            case 10 -> "两岸隔水，共用一声笛。";
            case 11 -> "月落潭中，还有半轮在门。";
            case 12 -> "书翻过一页，树影移一格。";
            case 13 -> "一池莲影，藏在街下。";
            case 14 -> "层台拾级，落日也跟着升起。";
            case 15 -> "山裂开一线，天光落入千龛。";
            case 16 -> "青花绕过窑门，又落回市声。";
            case 17 -> "从亭边看，车像水上飞。";
            case 18 -> "等一手棋，也等一班车。";
            case 19 -> "走过一条街，脚下还有一条。";
            default -> throw new IllegalArgumentException("unknown plate");
        };
    }
}
