package rail380.server;

import java.util.*;
import net.minecraft.*;
import rail380.app.*;
import rail380.geometry.Route;
import rail380.wire.Link;
import static rail380.app.Passenger.*;

/**
 * A passenger-owned fare, its security permission and progress live in player data.
 * Only an observed outgoing gate crossing can settle it. Mounts track occupancy only.
 */
final class Booking {
    @FunctionalInterface interface Staff {
        void event(class_3222 p,int station,FareGates.Lane lane,DutyRoster.Signal state);
    }
    private Staff staff=(p,s,l,e)->{};
    void staff(Staff next){staff=Objects.requireNonNull(next);}
    private static final String PAID="h380.fare",CHECKED="h380.validated",ARRIVED="h380.arrived";
    private static final String VALIDATED="h380.boardchecked";
    private static final String RETURN="h380.home";
    private static final String FLOW="h380.ride.";
    private static final String CANCEL="h380.confirm.";
    private static final String EXITED_AT="h380.landing.";
    private static final String RECOVERY="h380.recovery.";
    private final Map<UUID,DoorCall> alighted=new HashMap<>();
    private record DoorCall(Service train,int call,int clock){}
    private record GateStep(int station,long tick,Place point){}
    private final Map<UUID,GateStep> egress=new HashMap<>();
    private String routeId(){
        if(circle!=null)return "r"+Long.toUnsignedString(circle.seed,36);
        var l=route.at(0);var r=route.at(route.length());
        long h=Objects.hash(Math.round(l.x()),Math.round(l.y()),Math.round(l.z()),Math.round(r.x()),Math.round(r.y()),Math.round(r.z()),Math.round(route.length()));
        return "s"+Long.toUnsignedString(h,36);
    }
    private void remove(class_3222 p,String prefix){
        for(var a:List.copyOf(p.method_5752()))if(a.startsWith(prefix))p.method_5738(a);
    }
    private String encode(FareRide ride){
        return FLOW+routeId()+"."+ride.station()+"."+ride.call()+"."+ride.remaining();
    }
    private boolean progress(class_3222 p,FareRide next){
        String key=encode(next);
        if(!p.method_5752().contains(key)&&!p.method_5780(key))return false;
        for(var a:List.copyOf(p.method_5752()))if(a.startsWith(FLOW)&&!a.equals(key))p.method_5738(a);
        return true;
    }
    private FareRide fare(class_3222 p){
        if(!paid(p)||route==null)return null;
        boolean any=false;
        String key=FLOW+routeId()+".";
        for(var a:p.method_5752())if(a.startsWith(FLOW)){
            any=true;
            if(!a.startsWith(key))continue;
            var x=a.substring(key.length()).split("[.]");
            if(x.length!=3)continue;
            try {
                int st=Integer.parseInt(x[0]),call=Integer.parseInt(x[1]),n=Integer.parseInt(x[2]);
                if(st>=0&&st<size()&&n>=0&&n<=Circuit.CALLS&&
                    (circle==null?call==-1:call>=0&&call<Circuit.CALLS&&Circuit.station(call)==st))return new FareRide(st,call,n);
            }catch(NumberFormatException ignored){}
        }
        if(any)return null;
        int code=itinerary(p),from=code<0?station(p):code/size(),to=code<0?target(p):code%size();
        if(route.shuttle&&code<0)return null;
        var next=FareRide.issue(from,to,circle!=null);
        return progress(p,next)?next:null;
    }
    private void clearTicket(class_3222 p){
        p.method_5738(PAID);p.method_5738(CHECKED);p.method_5738(VALIDATED);p.method_5738(ARRIVED);
        resetTrip(p);remove(p,FLOW);remove(p,CANCEL);remove(p,RECOVERY);remove(p,EXITED_AT);
        riding.remove(p.method_5667());alighted.remove(p.method_5667());
    }
    private String landingTag(int st){return EXITED_AT+routeId()+"."+st;}
    private String cancelTag(int st){return CANCEL+routeId()+"."+st;}
    String prepareEnd(class_3222 p,boolean confirm){return prepareEnd(p,confirm,()->{});}
    String prepareEnd(class_3222 p,boolean confirm,Runnable offered){
        if(!available())return "本站暂无客运闸机";
        var fare=fare(p);
        if(!paid(p))return "没有在途车票；可经绿色出站口离开";
        if(fare!=null&&fare.station()==station(p)&&fare.arrived()&&target(p)==fare.station())
            return "已到目的站；请步行通过绿色出站闸，闸机会核销车票";
        int st=station(p);
        if(fare!=null&&(!passed(p)||fare.station()!=st&&!p.method_5752().contains(landingTag(st))))
            return "请在实际下车或票面候车站的付费区办理提前出站";
        if(!confirm){
            offered.run();
            return "提前结束不退费、不能继续用这张车票。若确定，输入 /h380 abandon confirm，随后步行通过绿色出站闸。";
        }
        String key=cancelTag(station(p));
        if(!p.method_5752().contains(key)&&!p.method_5780(key))return "无法登记确认，车票未变";
        return "已确认提前结束（不退费）；仍未销票，步行通过本站绿色出站闸才会核销";
    }
    int ticketStation(class_3222 p){
        var f=fare(p);return f==null?-1:f.station();
    }
    int returnStop(class_3222 p){
        return route!=null&&paid(p)&&p.method_5752().contains(RETURN)?ticketStation(p):-1;
    }
    void returned(class_3222 p){p.method_5738(RETURN);remove(p,RECOVERY);}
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
        if(circle!=null){var f=fare(p);return f!=null&&f.station()==station(p)?f.lane():target(p)<=station(p)?0:1;}
        return !route.shuttle?0:Stations.platform(station(p),target(p),t.reverse(),t.second(),t.dwell());
    }
    private String guide(class_3222 p,Service t){
        return !route.shuttle?"1 站台":name(target(p))+"方向 · 本班 "+(advice(p,t)+1)+" 站台";
    }
    private final Map<UUID,Notice> notices=new HashMap<>();
    private record Notice(int code,long next){}
    void map(Route r){
        Platform.clearFare();notices.clear();riding.clear();footsteps.clear();strides.clear();egress.clear();alighted.clear();circle=null;route=r;
        east=r!=null&&Stations.valid(r)?r.at(102):null;
        west=east==null?null:r.at(r.length()-102);
    }
    boolean available(){return east!=null&&route.shuttle;}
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
    static boolean checkedIn(class_3222 p){return passed(p)&&p.method_5752().contains(VALIDATED);}
    boolean liftUp(class_3222 p,int car){
        if(!available())return true; // Legacy no-ticket line.
        if(!checkedIn(p)||flagged(p))return false;
        var f=fare(p);
        if(f==null||f.station()!=station(p))return false;
        return circle==null||f.lane()==(car&1);
    }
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
    private int status(class_3222 p,boolean onboard){
        if(onboard)return 3;
        var f=fare(p);
        if(f!=null&&f.arrived())return 4;
        return checkedIn(p)?2:passed(p)?5:paid(p)?1:0;
    }
    boolean show(class_3222 p,Service train,boolean onboard,boolean refresh){
        int state=status(p,onboard);
        if(circle!=null){
            int trip=onboard?riding.getOrDefault(p.method_5667(),origin(p)*size()+target(p)):origin(p)*size()+target(p);
            var f=fare(p);
            var b=java.nio.ByteBuffer.allocate(11).put(Passenger.CIRCUIT_PANEL).putInt(count(p))
                .put((byte)state).put((byte)(trip/size())).put((byte)(trip%size())).put((byte)(refresh?1:0))
                .put((byte)(f==null?station(p):f.station())).put((byte)(f==null?-1:f.lane()));
            return Link.send(p,b.array());
        }
        if(route.shuttle){
            int trip=onboard?riding.getOrDefault(p.method_5667(),5):origin(p)*size()+target(p);
            byte[] data=panel(count(p),state,false,train.line.variant(),refresh);
            data[6]=(byte)(16+trip);
            return Link.send(p,data);
        }
        return Link.send(p,panel(count(p),state,
                onboard?(train.dwell()>0?!train.reverse():train.reverse()):atWest(p),train.line.variant(),refresh));
    }
    String ticket(class_3222 p,boolean onboard){
        var f=fare(p);
        String state=onboard?"乘车中":f!=null&&f.arrived()?"已到站 · 待出闸核销":checkedIn(p)?"已检票 · 可登车":passed(p)?"已安检 · 待检票":paid(p)?"已购票 · 待安检":"未购票 · /h380 12306";
        if(f!=null&&f.station()!=origin(p)&&!f.arrived())state+=" · 可在 "+name(f.station())+" 继续乘车";
        if(route!=null&&route.shuttle&&(onboard||paid(p))){
            int trip=onboard?riding.getOrDefault(p.method_5667(),5):origin(p)*size()+target(p);
            state+=" · "+name(trip/size())+" → "+name(trip%size())+(circle!=null&&trip%size()==trip/size()?(trip/size()==0||trip/size()==Circuit.STOPS-1?" · 端站回弯":" · 环游一周"):"");
        }
        return "12306  |  "+state+"  ·  余额 "+count(p)+" 绿宝石";
    }
    String buy(class_3222 p,int dest){
        int start=station(p);
        if(route.shuttle&&(circle==null&&start==dest||dest<0||dest>=size()))return "请选择另一个目的站";
        if(paid(p))return "仍有电子客票，出闸核销之后才能再买，未重复扣款";
        var bag=p.method_31548();
        for(int i=0;i<bag.method_5439();i++){
            var it=bag.method_5438(i);
            if(it.method_7960()||!it.method_31574(class_1802.field_8687))continue;
            if(!p.method_5780(PAID))return "无法写入车票，未扣费";
            resetTrip(p);
            if(route.shuttle&&!p.method_5780(prefix()+(size()*start+dest))){
                p.method_5738(PAID);return "无法写入行程，未扣费";
            }
            if(!progress(p,FareRide.issue(start,route.shuttle?dest:(start==0?2:0),circle!=null))){
                clearTicket(p);return "无法保存行程，未扣费";
            }
            p.method_5738(CHECKED);p.method_5738(VALIDATED);
            it.method_7934(1);bag.method_5431();p.field_7512.method_7623();
            flash(p,ISSUED);
            return "12306 · 出票成功，已支付 1 绿宝石 · "+(route.shuttle?name(start)+" → "+name(dest)+" · 请走进安检门":atWest(p)?"在站台验票":"请走进安检门");
        }
        return "购票需要 1 绿宝石，请放在背包或副手";
    }
    private void allow(class_3222 p,long seq){
        p.method_5738(ARRIVED);
        if(!passed(p)&&p.method_5780(CHECKED))notify(p,seq,PASS,"§a安检通过  §f·  请按车票方向穿过检票闸");
    }
    private void refuse(class_3222 p,long seq,byte code){
        notify(p,seq,code,code==ALARM?"§c安检报警  §f·  请先收存武器再进站":"§6请先购票  §f·  /h380 12306  ·  票价 1 绿宝石");
    }
    private record Step(int station,int lane,long tick,Place point){}
    private final Map<UUID,Step> footsteps=new HashMap<>(),strides=new HashMap<>();
    boolean approaching(class_3222 p,int lane,long seq){
        var stride=strides.get(p.method_5667());
        return stride!=null&&stride.tick()==seq&&stride.lane()==lane;
    }
    private void stride(class_3222 p,long seq,int st,Place now){
        var id=p.method_5667();var last=strides.get(id);
        if(p.method_31549().field_7479||Math.abs(now.y()-1.11)>1||Math.abs(now.z())>107||now.x()>11||now.x()<-28){
            strides.remove(id);return;
        }
        int lane=-1;
        if(last!=null&&last.tick()==seq-1&&last.station()==st){
            int side=now.x()>0?0:1;
            if(Service.towardDock(side,last.point(),now))lane=side;
        }
        strides.put(id,new Step(st,lane,seq,now));
    }
    private void showGate(class_3222 p,FareGates.View view){
        if(Platform.setFare(p.method_5667(),view))Link.send(p,view.packet());
    }
    /** A packet never grants a fare. Authority remains here, after observing two
     * consecutive on-foot samples at the same reader in the right direction. */
    private boolean inspect(class_3222 p,long seq,int st,Place v,LocalStation.Layout plan,Service train){
        var id=p.method_5667();int code=circle==null?st*Circuit.MID:st;
        var gates=plan==null?FareGates.main(code/Circuit.MID):FareGates.branch(plan);
        int index=p.method_31549().field_7479?-1:FareGates.closest(gates,v);
        if(index<0){
            footsteps.remove(id);
            var last=Platform.fare(id);
            // Retract the light and swing the leaves back, rather than jumping
            // from fully open to closed as soon as the sensor clears.
            if(last.station()==code&&last.phase()>0)
                showGate(p,new FareGates.View(code,last.lane(),last.phase()-1,IDLE));
            else showGate(p,FareGates.IDLE_VIEW);
            return false;
        }
        var g=gates.get(index);
        var old=footsteps.put(id,new Step(code,index,seq,v));
        var previous=Platform.fare(id);
        boolean continuous=old!=null&&old.station()==code&&old.lane()==index&&old.tick()==seq-1;
        boolean through=continuous&&g.crossed(old.point(),v);
        boolean exit=g.kind()==FareGates.Kind.EXIT;
        boolean scan=g.kind()==FareGates.Kind.VALIDATE;
        var f=fare(p);
        boolean ticket=f!=null&&f.station()==st&&!f.arrived();
        boolean correct=g.platform()<0||ticket&&g.platform()==advice(p,train);
        boolean returnSide=v.x()<g.x();
        var body=p.method_5829();
        double halfDepth=.5*Math.max(body.field_1320-body.field_1323,body.field_1324-body.field_1321);
        boolean publicSide=exit&&g.outsideExit(v.x(),halfDepth);
        byte light=exit?(publicSide?NO_TICKET:PASS):decision(ticket&&(!scan||passed(p)&&correct),flagged(p));
        int phase=previous.at(code,index)?previous.phase():0;
        // Outward egress is always free. A returning visitor sees the leaves
        // closing only after the full body has cleared; use the main entrance.
        boolean clear=exit?!publicSide:returnSide||light==PASS;
        boolean occupied=Math.abs(v.x()-g.x())<.43;
        if(clear){
            if(exit&&Math.abs(v.x()-g.x())<.40)phase=FareGates.TRAVEL;
            else phase=Math.min(phase+1,FareGates.TRAVEL);
        }else if(exit||!occupied)phase=Math.max(0,phase-1);
        showGate(p,new FareGates.View(code,index,phase,clear?PASS:light));
        if(exit){
            // Warn on actual inward approach without replacing the
            // passenger's receipt while they are still walking out.
            if(publicSide&&v.x()-g.x()<2.9&&continuous&&v.x()+.008<old.point().x())
                notify(p,seq,IDLE,"仅供出站 · 请走正门购票、安检后进站");
            return true;
        }
        // These events only follow the existing authority's decision. No
        // NPC, gesture, or container session can change gate permission.
        if(!clear && v.x()-g.x()<2.85 && (!continuous||old.point().x()-g.x()>=2.85||previous.status()!=light))
            staff.event(p,st,g,light==ALARM?DutyRoster.Signal.ALARM:DutyRoster.Signal.HOLD);
        if(through&&light==PASS){
            notices.remove(id);
            if(!scan){
                if(!passed(p))allow(p,seq);
                else notify(p,seq,PASS,"§a安检通过 · 已核对车票");
                returned(p);remove(p,CANCEL);
                if(passed(p)) staff.event(p,st,g,DutyRoster.Signal.SCREENED);
            }else if(checkedIn(p)||p.method_5780(VALIDATED)){
                staff.event(p,st,g,DutyRoster.Signal.TICKET_OK);
                notify(p,seq,PASS,"§a检票放行 · "+guide(p,train)+" · 车门绿灯时步行登车");
            }else hint(p,"未能写入检票记录，请退回重试");
            return true;
        }
        if(returnSide||v.x()-g.x()>2.85)return true;
        if(light==ALARM)refuse(p,seq,ALARM);
        else if(f!=null&&f.arrived())notify(p,seq,NO_TICKET,"本程已到站 · 沿绿色标识从出站闸核销");
        else if(paid(p)&&!ticket)notify(p,seq,NO_TICKET,"车票只能在 "+name(f==null?origin(p):f.station())+" 继续乘车");
        else if(!ticket)refuse(p,seq,NO_TICKET);
        else if(scan&&!passed(p))notify(p,seq,NO_TICKET,"§6请先通过本站安检，再到检票口");
        else if(scan&&!correct)notify(p,seq,NO_TICKET,"§6另一个检票层 · "+guide(p,train));
        else notify(p,seq,IDLE,scan?"§b电子客票 · 直走通过检票闸":"§b12306 已购票 · 直走通过安检门");
        return true;
    }
    private void exit(class_3222 p,long seq,int st,Place here,ExitGate.Sill sill){
        UUID id=p.method_5667();
        if(!sill.near(here)||p.method_31549().field_7479){egress.remove(id);return;}
        var prior=egress.put(id,new GateStep(st,seq,here));
        var fare=fare(p);
        boolean finalStep=prior!=null&&prior.station()==st&&prior.tick()==seq-1&&sill.exit(prior.point(),here);
        double distance=here.x()-sill.x();
        if(!finalStep&&(distance>0||distance< -2))return;
        if(!paid(p)){
            if(finalStep)hint(p,"绿色出站口 · 无票应急通行");
            return;
        }
        boolean end=fare!=null&&fare.arrived()&&st==target(p)&&fare.station()==st;
        boolean confirmed=p.method_5752().contains(cancelTag(st))&&(fare==null||fare.station()==st||p.method_5752().contains(landingTag(st)));
        if(finalStep&&(end||confirmed)){
            clearTicket(p);
            notify(p,seq,PASS,end?"§a出站核销成功 · 本程结束":"§a已提前出站核销 · 本程结束，不退费");
            staff.event(p,st,new FareGates.Lane(FareGates.Kind.EXIT,-1,sill.x(),sill.y(),sill.z(),sill.width(),false),DutyRoster.Signal.EXITED);
        }else if(finalStep){
            release(p);
            hint(p,"已离开付费区，未销票。可经本站安检后继续，或在站内用 /h380 abandon 确认提前结束，再走出站闸。");
        }else notify(p,seq,IDLE,end?"§a出站闸机 · 向前走，核销本程客票":confirmed?"§a出站闸机 · 向前走，提前结束本程":
               "§6尚未到票面终点 · 出站暂保留原票，/h380 abandon 确认提前结束");
    }
    void tick(class_3222 p,class_3218 world,long seq,Service train){
        if(!available()||p.method_5854()!=null||p.method_7325()||!p.method_5805())return;
        // Migrate a previously interrupted 0.9.4 journey. Already settled
        // old fares have no itinerary tag, so cannot be resurrected.
        if(route.shuttle&&!paid(p)&&itinerary(p)>=0&&p.method_5780(PAID)){
            p.method_5738(CHECKED);p.method_5738(VALIDATED);p.method_5738(ARRIVED);
            p.method_5780(RETURN);fare(p);
            p.method_7353(class_2561.method_43470("已恢复旧版中断客票；/h380 hall 回车站安检前。"),false);
        }
        if(p.method_5752().contains(RECOVERY+routeId())){
            p.method_5738(RECOVERY+routeId());p.method_5738(CHECKED);p.method_5738(VALIDATED);p.method_5780(RETURN);
            p.method_7353(class_2561.method_43470("原客票仍有效，行程已保存在最近停靠站。/h380 hall 返回该站安检前继续。"),false);
        }
        int st=station(p);
        var spot=where(p,false);
        stride(p,seq,st,spot);
        var layout=circle!=null&&!Circuit.main(st)?circle.layout(st):null;
        var sill=layout==null?ExitGate.MAIN:ExitGate.small(layout);
        exit(p,seq,st,spot,sill);
        if(inspect(p,seq,st,spot,layout,train)||sill.near(spot))return;
        if(layout!=null){localGate(p,world,seq,train,spot);return;}
        if(spot.portal())return;
        if(spot.secureSide()){
            if(spot.lift())notify(p,seq,IDLE,"升降电梯  ·  空手对准呼梯键，门开后走进；厢内选层");
            else if(spot.kiosk())notify(p,seq,IDLE,"12306  ·  空手右键查看车票");
            else if(passed(p)&&route.shuttle)notify(p,seq,IDLE,guide(p,train)+(checkedIn(p)?" · 绿灯亮时走入车门":advice(p,train)==1?" · 上楼过检票闸，再走天桥":" · 从本层检票闸直行"));
            else if(spot.platform()&&passed(p))notify(p,seq,IDLE,"1 站台 · 绿灯时上车");
            return;
        }
        if(atWest(p)&&where(p,true).platform()){
            if(!paid(p))return;
            if(flagged(p)){p.method_5738(CHECKED);p.method_5738(VALIDATED);refuse(p,seq,ALARM);}
            else allow(p,seq);
            return;
        }
        if(spot.x()>=72.6&&spot.x()<=83&&Math.abs(spot.z())<12&&Math.abs(spot.y()-1.11)<1.8){
            notify(p,seq,IDLE,paid(p)?"§a已购票  §f·  从中间通过安检":"§b12306  §f·  空手右键两旁售票机，或输入 /h380 12306");
        }else{
            notices.remove(p.method_5667());
        }
    }
    private void localGate(class_3222 p,class_3218 world,long seq,Service t,Place v){
        int station=station(p);double x=v.x(),z=v.z();
        if(!StationAccess.vicinity(x,z,0))return;
        var layout=circle.layout(station);var gate=layout.anchor(LocalStation.Spot.SECURITY);
        boolean level=StationAccess.level(v,gate);
        if(level&&x>gate.x()+3.2){
            if(level&&Math.abs(z-gate.z())<12&&x<=layout.anchor(LocalStation.Spot.ENTRY).x()+3.2)
                notify(p,seq,IDLE,paid(p)?"请从安检门入站":"右键售票机或 /h380 12306 选站");
            else notices.remove(p.method_5667());
            return;
        }
        if(passed(p)&&!StationAccess.gate(v,gate)
                &&(level||StationAccess.level(v,layout.anchor(LocalStation.Spot.PLATFORM_0))))
            notify(p,seq,IDLE,guide(p,t)+(checkedIn(p)?" · "+StationAccess.shortWay(layout,advice(p,t)):" · 先通过检票口"));
    }
    boolean admit(class_3222 p,Service t,int lane,long seq){
        if(available()&&!checkedIn(p))return false;
        if(p.method_7325()||p.method_31549().field_7479)return false;
        if(circle!=null){
            int st=station(p);
            var f=fare(p);
            if(f==null||!passed(p)||f.station()!=st||lane(p)!=lane||t.motion().lane()!=lane||
                t.motion().station()!=st||!Stations.boarding(t.dwell()))return false;
            if(f.arrived()){
                var seen=alighted.get(p.method_5667());
                if(seen==null||seen.train()!=t||seen.call()!=t.motion().to()||t.motion().phase()<seen.clock())return false;
            }else if(f.lane()!=lane){notify(p,seq,IDLE,"方向不符 · "+guide(p,t));return false;}
            if(flagged(p)){refuse(p,seq,ALARM);return false;}
            return true;
        }
        if(route.shuttle){
            int here=station(p);
            var f=fare(p);
            if(f==null||f.arrived()||!passed(p)||f.station()!=here||lane(p)!=lane||here!=t.station(lane)||!Stations.boarding(Stations.doors(t.dwell(),true)))return false;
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
        returned(p);remove(p,CANCEL);remove(p,EXITED_AT);alighted.remove(p.method_5667());notices.remove(p.method_5667());egress.remove(p.method_5667());
        if(paid(p))p.method_5780(RECOVERY+routeId());
        if(route.shuttle)riding.put(p.method_5667(),origin(p)*size()+target(p));
    }
    boolean reached(class_3222 p,int st,int call){
        var fare=fare(p);
        if(fare==null)return false;
        var next=fare.reach(st,call,st==target(p));
        if(!next.equals(fare)&&!progress(p,next))return false;
        return next.arrived()&&!fare.arrived();
    }
    void disembark(class_3222 p,boolean interrupted){
        riding.remove(p.method_5667());
        remove(p,RECOVERY);
        if(interrupted&&paid(p)){release(p);p.method_5780(RETURN);}
    }
    void alighted(class_3222 p,Service t){
        var f=fare(p);
        if(f!=null){
            remove(p,EXITED_AT);
            if(t.motion()!=null)p.method_5780(landingTag(t.motion().station()));
        }
        if(f!=null&&f.arrived()&&t.motion()!=null&&f.station()==t.motion().station()){
            var m=t.motion();alighted.put(p.method_5667(),new DoorCall(t,m.to(),m.phase()));
            hint(p,"到站未销票 · 请穿过绿色出站闸；在同班门仍绿时可返回取物。");
        }else if(f!=null&&f.arrived())hint(p,"已过票面终点，不能搭新班；/h380 abandon 确认后到绿闸结束本程。");
        else if(f!=null)hint(p,"仍持原票 · 请在正确站台等车，或从绿色出口离开。");
    }
    void movedByServer(class_3222 p){
        UUID id=p.method_5667();footsteps.remove(id);strides.remove(id);egress.remove(id);showGate(p,FareGates.IDLE_VIEW);
    }
    void release(class_3222 p){
        movedByServer(p);alighted.remove(p.method_5667());p.method_5738(ARRIVED);p.method_5738(CHECKED);p.method_5738(VALIDATED);
    }
    void trim(List<class_3222> live){
        var ids=new HashSet<UUID>();
        for(var p:live)ids.add(p.method_5667());
        Platform.trimFare(ids);footsteps.keySet().retainAll(ids);strides.keySet().retainAll(ids);egress.keySet().retainAll(ids);notices.keySet().retainAll(ids);
        alighted.keySet().retainAll(ids);
    }
    void tickCalls(){
        alighted.entrySet().removeIf(e->{
            var d=e.getValue();var m=d.train().motion();
            return m.to()!=d.call()||m.phase()<d.clock()||!Stations.boarding(d.train().dwell());
        });
    }
}
