package rail380.server;

import java.util.*;
import net.minecraft.*;
import rail380.app.*;
import rail380.geometry.Route;
import rail380.wire.Link;
import static rail380.app.Passenger.*;

/**
 * Tickets live in vanilla player data, next to the inventory. A ticket is consumed
 * only once a Seat has successfully mounted this player. No loose paper can be copied.
 */
final class Booking {
    private static final String PAID="h380.fare",CHECKED="h380.validated",ARRIVED="h380.arrived";
    private static final String RETURN="h380.home";
    int returnStop(class_3222 p){
        return route!=null&&route.shuttle&&paid(p)&&itinerary(p)>=0&&p.method_5752().contains(RETURN)?origin(p):-1;
    }
    void returned(class_3222 p){p.method_5738(RETURN);}
    private Route route;
    private Circuit circle;
    private int size(){return circle==null?3:Circuit.STOPS;}
    private String name(int i){return circle==null?Stations.name(i):circle.name(i);}
    private String prefix(){return circle==null?"h380.od":"h380.loop.";}
    void mapCircuit(Circuit c){map(c.axis);circle=c;}
    private Route.Pose east, west;
    private final Map<UUID,Integer> riding=new HashMap<>();
    int station(class_3222 p){return circle!=null?circle.nearest(p.method_23317(),p.method_23321()):route.shuttle?Stations.nearest(route,p.method_23317(),p.method_23321()):atWest(p)?2:0;}
    private Route.Pose site(class_3222 p){return circle!=null?circle.site(station(p)):route.shuttle?Stations.site(route,station(p)):east;}
    private int itinerary(class_3222 p){
        String prefix=prefix();
        for(String tag:p.method_5752())if(tag.startsWith(prefix)){
            try{int code=Integer.parseInt(tag.substring(prefix.length()));
                if(code>=0&&code<size()*size())return code;
            }catch(NumberFormatException ignored){}
        }
        return -1;
    }
    private void resetTrip(class_3222 p){
        returned(p);
        for(var tag:List.copyOf(p.method_5752()))
            if(tag.matches("h380[.](od|loop[.])[0-9]{1,3}"))p.method_5738(tag);
    }
    private int origin(class_3222 p){
        int code=itinerary(p);
        return paid(p)&&code>=0?code/size():station(p);
    }
    int target(class_3222 p){
        int code=itinerary(p);
        return paid(p)&&code>=0?code%size():circle==null?(station(p)==1?2:1):station(p)==Circuit.MID?Circuit.STOPS-1:Circuit.MID;
    }
    int lane(class_3222 p){return available()&&route.shuttle?where(p,false).lane():0;}
    int advice(class_3222 p,Service t){
        if(circle!=null)return target(p)<=station(p)?0:1;
        return !route.shuttle?0:Stations.platform(station(p),target(p),t.reverse(),t.second(),t.dwell());
    }
    private String guide(class_3222 p,Service t){
        return !route.shuttle?"1 站台":name(target(p))+"方向 · 本班 "+(advice(p,t)+1)+" 站台";
    }
    private final Map<UUID,Notice> notices=new HashMap<>();
    private record Notice(int code,long next){}
    void map(Route r){
        notices.clear();riding.clear();circle=null;route=r;
        east=r!=null&&Stations.valid(r)?r.at(102):null;
        west=east==null?null:r.at(r.length()-102);
    }
    boolean available(){return east!=null;}
    private Place where(class_3222 p,boolean b){
        return local(b?west:site(p),p.method_23317(),p.method_23318(),p.method_23321());
    }
    boolean atWest(class_3222 p){
        if(west==null||route.shuttle)return false;
        var v=where(p,true);
        return Math.abs(v.x())<=64 && Math.abs(v.y())<48 && Math.abs(v.z())<150;
    }
    static boolean paid(class_3222 p){return p.method_5752().contains(PAID);}
    static boolean passed(class_3222 p){return paid(p)&&p.method_5752().contains(CHECKED);}
    private static int count(class_3222 p){
        var bag=p.method_31548();int n=0;
        for(int i=0;i<bag.method_5439();i++){
            var it=bag.method_5438(i);
            if(it.method_31574(class_1802.field_8687))n+=it.method_7947();
        }
        return n;
    }
    private static boolean gameItem(class_1799 s,int depth) {
        if(s.method_7960())return false;
        if(s.method_31573(class_3489.field_42611)||s.method_31573(class_3489.field_42612)
                ||s.method_31574(class_1802.field_8102)||s.method_31574(class_1802.field_8399)
                ||s.method_31574(class_1802.field_8547)||s.method_31574(class_1802.field_49814))return true;
        var contents=s.method_57824(class_9334.field_49622);
        var bundle=s.method_57824(class_9334.field_49650);
        if(depth>=8)return contents!=null||bundle!=null;
        if(contents!=null)for(var child:contents.method_59714())if(gameItem(child,depth+1))return true;
        if(bundle!=null)for(var child:bundle.method_57421())if(gameItem(child,depth+1))return true;
        return false;
    }
    private static boolean flagged(class_3222 p) {
        var bag=p.method_31548();
        for(int i=0;i<bag.method_5439();i++)if(gameItem(bag.method_5438(i),0))return true;
        return gameItem(p.field_7512.method_34255(),0);
    }
    private static void flash(class_3222 p,byte code){Link.send(p,new byte[]{FLASH,code});}
    private static void hint(class_3222 p,String message){p.method_7353(class_2561.method_43470(message),true);}
    private void notify(class_3222 p,long t,byte code,String message){
        var old=notices.get(p.method_5667());
        if(old!=null&&old.code==code&&t<old.next)return;
        if(code!=IDLE)flash(p,code);
        hint(p,message);
        notices.put(p.method_5667(),new Notice(code,t+(code==ALARM?INTERVAL:27)));
    }
    boolean show(class_3222 p,Service train,boolean onboard,boolean refresh){
        if(circle!=null){
            int trip=onboard?riding.getOrDefault(p.method_5667(),0):origin(p)*size()+target(p);
            var b=java.nio.ByteBuffer.allocate(9).put(Passenger.CIRCUIT_PANEL).putInt(count(p))
                .put((byte)(onboard?3:passed(p)?2:paid(p)?1:0)).put((byte)(trip/size())).put((byte)(trip%size())).put((byte)(refresh?1:0));
            return Link.send(p,b.array());
        }
        if(route.shuttle){
            int trip=onboard?riding.getOrDefault(p.method_5667(),5):origin(p)*size()+target(p);
            byte[] data=panel(count(p),onboard?3:passed(p)?2:paid(p)?1:0,false,train.line.variant(),refresh);
            data[6]=(byte)(16+trip);
            return Link.send(p,data);
        }
        return Link.send(p,panel(count(p),onboard?3:passed(p)?2:paid(p)?1:0,
                onboard?(train.dwell()>0?!train.reverse():train.reverse()):atWest(p),train.line.variant(),refresh));
    }
    String ticket(class_3222 p,boolean onboard){
        String state=onboard?"已上车":passed(p)?"已验票":paid(p)?"已购票 · 待安检":"未购票 · /h380 12306";
        if(route!=null&&route.shuttle&&(onboard||paid(p))){
            int trip=onboard?riding.getOrDefault(p.method_5667(),5):origin(p)*size()+target(p);
            state+=" · "+name(trip/size())+" → "+name(trip%size())+(circle!=null&&trip%size()==trip/size()?" · 环游一周":"");
        }
        return "12306  |  "+state+"  ·  余额 "+count(p)+" 绿宝石";
    }
    String buy(class_3222 p,int dest){
        int start=station(p);
        if(route.shuttle&&(circle==null&&start==dest||dest<0||dest>=size()))return "请选择另一个目的站";
        if(paid(p))return "已有未使用的电子客票，未重复扣款";
        var bag=p.method_31548();
        for(int i=0;i<bag.method_5439();i++){
            var it=bag.method_5438(i);
            if(it.method_7960()||!it.method_31574(class_1802.field_8687))continue;
            if(!p.method_5780(PAID))return "无法写入车票，未扣费";
            resetTrip(p);
            if(route.shuttle&&!p.method_5780(prefix()+(size()*start+dest))){
                p.method_5738(PAID);return "无法写入行程，未扣费";
            }
            p.method_5738(CHECKED);
            it.method_7934(1);bag.method_5431();p.field_7512.method_7623();
            flash(p,ISSUED);
            return "12306 · 出票成功，已支付 1 绿宝石 · "+(route.shuttle?name(start)+" → "+name(dest)+" · 请走进安检门":atWest(p)?"在站台验票":"请走进安检门");
        }
        return "购票需要 1 绿宝石，请放在背包或副手";
    }
    private void allow(class_3222 p,long seq){
        p.method_5738(ARRIVED);
        if(!passed(p)&&p.method_5780(CHECKED))notify(p,seq,PASS,"§a安检通过  §f·  请按电子票和站台屏指引候车");
    }
    private void refuse(class_3222 p,long seq,byte code){
        notify(p,seq,code,code==ALARM?"§c安检报警  §f·  请先收存武器再进站":"§6请先购票  §f·  /h380 12306  ·  票价 1 绿宝石");
    }
    private void hold(class_3222 p,class_3218 world){
        var east=site(p);double a=Math.toRadians(east.yaw());
        double x=east.x()+HOLD*Math.cos(a), z=east.z()+HOLD*Math.sin(a);
        int X=(int)Math.floor(x),Y=(int)Math.floor(east.y()+1.112),Z=(int)Math.floor(z);
        if(!world.method_37116(class_1923.method_8331(X>>4,Z>>4))){
            Platform.exit(p,world);return;
        }
        for(int i=0;i<3;i++)if(!world.method_8320(new class_2338(X,Y+i,Z)).method_26215()){
            Platform.exit(p,world);return;
        }
        p.field_6017=0;
        p.method_14251(world,x,east.y()+1.112,z,p.method_36454(),0);
    }
    void tick(class_3222 p,class_3218 world,long seq,Service train){
        if(east==null||p.method_5854()!=null||p.method_7325()||!p.method_5805())return;
        // A saved itinerary without fare or a live mount is an interrupted ride.
        // It lives in player data even when a disconnect saves the player before world shutdown.
        if(route.shuttle && !paid(p) && !riding.containsKey(p.method_5667()) && itinerary(p)>=0
                && p.method_5780(PAID)){
            p.method_5738(CHECKED);
            p.method_5738(ARRIVED);
            p.method_5780(RETURN);
            p.method_7353(class_2561.method_43470("乘车中断，原票已退回。输入 /h380 hall 可返回 "+name(origin(p))+" 重新进站。"),false);
        }
        var spot=where(p,false);
        boolean arrived=p.method_5752().contains(ARRIVED);
        if(circle!=null&&!Circuit.main(station(p))){
            localGate(p,world,seq,train,spot,arrived);return;
        }
        if(spot.portal()){
            // A traveller returning to the public side is not entering again.
            if(arrived&&spot.x()<72.6)return;
            if(passed(p)&&spot.x()<FRONT)return;
            if(route.shuttle&&paid(p)&&origin(p)!=station(p)){
                p.method_5738(CHECKED);notify(p,seq,NO_TICKET,"请到 "+name(origin(p))+" 乘车");
                if(spot.x()<71.13)hold(p,world);
                return;
            }
            byte code=decision(paid(p),flagged(p));
            if(code!=PASS){
                p.method_5738(CHECKED);
                refuse(p,seq,code);
                if(spot.x()<71.13)hold(p,world);
            }else if(spot.x()<=FRONT+.08)allow(p,seq);
            else if(!passed(p))notify(p,seq,IDLE,"§b12306 已购票  §f·  直走通过安检");
            return;
        }
        if(spot.secureSide()){
            if(!passed(p)&&!arrived&&Platform.standing(p)){
                refuse(p,seq,flagged(p)?ALARM:NO_TICKET);hold(p,world);
            }else if(spot.lift())notify(p,seq,IDLE,"升降电梯  ·  空手右键或 /h380 lift");
            else if(spot.kiosk())notify(p,seq,IDLE,"12306  ·  空手右键查看车票");
            else if(passed(p)&&route.shuttle)notify(p,seq,IDLE,guide(p,train)+(advice(p,train)==1?" · 走天桥":" · 从大厅直行"));
            else if(spot.platform()&&passed(p))notify(p,seq,IDLE,"1 站台 · 绿灯时上车");
            return;
        }
        if(atWest(p)&&where(p,true).platform()){
            if(!paid(p))return;
            if(flagged(p)){p.method_5738(CHECKED);refuse(p,seq,ALARM);}
            else allow(p,seq);
            return;
        }
        if(spot.x()>=72.6&&spot.x()<=83&&Math.abs(spot.z())<12&&Math.abs(spot.y()-1.11)<1.8){
            p.method_5738(CHECKED);p.method_5738(ARRIVED);
            notify(p,seq,IDLE,paid(p)?"§a已购票  §f·  从中间通过安检":"§b12306  §f·  空手右键两旁售票机，或输入 /h380 12306");
        }else{
            notices.remove(p.method_5667());
            if(spot.y()<-3.7&&spot.x()>87&&Math.abs(spot.z()-20)<6){
                p.method_5738(CHECKED);p.method_5738(ARRIVED);
            }
        }
    }
    private void localGate(class_3222 p,class_3218 world,long seq,Service t,Place v,boolean arrived){
        int station=station(p);double x=v.x(),z=v.z();
        if(Math.abs(z)>160||v.y()< -8||v.y()>48||x< -25||x>224)return;
        // Public approaches, tower galleries and ticket halls are outside
        // the secured area. Do not re-run station prompts across the plaza.
        if(x>62){
            p.method_5738(CHECKED);p.method_5738(ARRIVED);
            notices.remove(p.method_5667());return;
        }
        if(Math.abs(z)>104||v.y()<.92||v.y()>11)return;
        var layout=circle.layout(station);var gate=layout.anchor(LocalStation.Spot.SECURITY);
        if(x>gate.x()+3.2&&v.y()<3.5){
            p.method_5738(CHECKED);p.method_5738(ARRIVED);
            if(Math.abs(z)<12)notify(p,seq,IDLE,paid(p)?"请从中央安检门入站":"右键售票机或 /h380 12306 选站");
            return;
        }
        if(arrived)return;
        boolean atGate=Math.abs(z)<2.2&&Math.abs(x-gate.x())<1.9&&v.y()<3.3;
        if(atGate){
            byte decision=decision(paid(p)&&origin(p)==station,flagged(p));
            if(decision==PASS){
                if(x<=gate.x()+.15)allow(p,seq);
            }else{
                p.method_5738(CHECKED);
                if(paid(p)&&origin(p)!=station)notify(p,seq,NO_TICKET,"请到 "+name(origin(p))+" 乘车");
                else refuse(p,seq,decision);
                if(x<gate.x()-.28)Platform.localEntry(p,world,station);
            }
        }else if(passed(p)){
            notify(p,seq,IDLE,guide(p,t)+(advice(p,t)==0?" · 沿检票口直行":" · 经天桥到对侧"));
        }else if((x<9||x<gate.x()-2.1&&Math.abs(z)<2.2)&&Platform.standing(p)){
            refuse(p,seq,flagged(p)?ALARM:NO_TICKET);Platform.localEntry(p,world,station);
        }
    }
    boolean admit(class_3222 p,Service t,int lane,long seq){
        if(circle!=null){
            int st=station(p);
            if(!passed(p)||origin(p)!=st||lane(p)!=lane||t.motion().lane()!=lane||
                t.motion().station()!=st||!Stations.boarding(t.dwell()))return false;
            if(flagged(p)){refuse(p,seq,ALARM);return false;}
            // Both platforms are on the same one-way loop. The recommended
            // one reaches this ticket's destination without the long detour.
            return true;
        }
        if(route.shuttle){
            int here=station(p);
            if(!passed(p)||origin(p)!=here||lane(p)!=lane||here!=t.station(lane)||!Stations.boarding(Stations.doors(t.dwell(),true)))return false;
            if((target(p)<here)!=(t.leavingReverse()^(lane==1))){
                notify(p,seq,IDLE,"方向不符 · "+guide(p,t));return false;
            }
            if(flagged(p)){refuse(p,seq,ALARM);return false;}
            return true;
        }
        boolean b=!t.reverse();
        if(east==null)return false;
        var q=where(p,b);
        if(!q.platform())return false;
        if(flagged(p)){refuse(p,seq,ALARM);return false;}
        if(b&&paid(p))allow(p,seq);
        return passed(p);
    }
    void boarded(class_3222 p){
        returned(p);
        if(route.shuttle)riding.put(p.method_5667(),origin(p)*size()+target(p));
        else resetTrip(p);
        p.method_5738(PAID);p.method_5738(CHECKED);p.method_5738(ARRIVED);notices.remove(p.method_5667());
    }
    void disembark(class_3222 p,boolean interrupted){
        riding.remove(p.method_5667());
        if(interrupted&&route.shuttle)return;
        resetTrip(p);p.method_5780(ARRIVED);
    }
    void release(class_3222 p){p.method_5738(ARRIVED);p.method_5738(CHECKED);}
    void trim(List<class_3222> live){
        notices.keySet().removeIf(id->live.stream().noneMatch(p->p.method_5667().equals(id)));
    }
}
