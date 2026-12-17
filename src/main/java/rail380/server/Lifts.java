package rail380.server;

import java.util.*;
import net.minecraft.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import rail380.app.LiftCycle;
import rail380.app.LiftMotion;
import rail380.app.LiftMotion.Frame;
import rail380.app.Passenger;
import rail380.app.Stations;
import rail380.geometry.Route;
import rail380.wire.Link;

import static rail380.app.LiftMotion.*;

/** Visible doors, physical cabin, and vanilla player movement on each landing.
 * During travel the stationary compartment carries its occupants vertically;
 * no mount, forced horizontal entry or normal-trip teleport. */
final class Lifts {
    private static final System.Logger LOG=System.getLogger("Harmony380/Lift");
    private static final String CABIN_TAG="h380.lift.cabin.";
    private final Car[] cars=new Car[CAR_COUNT];
    private final Map<class_3222,Car> transported=new IdentityHashMap<>();
    // Sending the last moving floor position is not proof the client used
    // it. It may receive that packet and an open-door frame in one tick.
    private record Landing(Car car,int mm){}
    private final Map<class_3222,Landing> settling=new IdentityHashMap<>();
    private final Set<class_3222> aligned=Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<class_3222> known=Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<class_3222,Integer> recovery=new IdentityHashMap<>();
    private Route axis;
    private boolean serve;
    private long clock;
    Lifts(){for(int i=0;i<cars.length;i++)cars[i]=new Car(i);}

    private record Site(Route.Pose p,double c,double s){
        Site(Route.Pose p){this(p,Math.rint(Math.cos(Math.toRadians(p.yaw()))),Math.rint(Math.sin(Math.toRadians(p.yaw()))));}
        double x(double u,double v){return p.x()+c*u-s*v;}
        double z(double u,double v){return p.z()+s*u+c*v;}
        double y(double h){return p.y()+h;}
        boolean near(class_3222 a){return Math.abs(a.method_23317()-p.x())<130&&Math.abs(a.method_23321()-p.z())<130&&Math.abs(a.method_23318()-p.y())<20;}
        Passenger.Place place(class_1297 a){return Passenger.local(p,a.method_23317(),a.method_23318(),a.method_23321());}
        class_238 box(double u,double h,double v,double U,double H,double V){
            return new class_238(x(u,v),y(h),z(u,v),x(U,V),y(H),z(U,V));
        }
        boolean loaded(class_3218 w,class_238 box){
            if(box.field_1322<w.method_31607()||box.field_1325>=w.method_31600())return false;
            for(int i=((int)Math.floor(box.field_1323))>>4;i<=((int)Math.floor(box.field_1320))>>4;i++)
                for(int j=((int)Math.floor(box.field_1321))>>4;j<=((int)Math.floor(box.field_1324))>>4;j++)
                    if(!w.method_37116(class_1923.method_8331(i,j)))return false;
            return true;
        }
        static boolean blocksClear(class_3218 w,class_238 b){
            for(var shape:w.method_20812(null,b))if(!shape.method_1110())return false;
            return true;
        }
        static boolean fluidFree(class_3218 w,class_238 b){
            for(int x=(int)Math.floor(b.field_1323);x<b.field_1320;x++)
                for(int z=(int)Math.floor(b.field_1321);z<b.field_1324;z++)
                    for(int y=(int)Math.floor(b.field_1322);y<b.field_1325;y++)
                        if(!w.method_8320(new class_2338(x,y,z)).method_26227().method_15769())return false;
            return true;
        }
    }
    private static final class Car {
        LiftCycle cycle;
        Site site;
        final int id;
        Car(int id){this.id=id;cycle=new LiftCycle(id);}
        Frame frame(){return cycle.frame();}
        double side(){return LiftMotion.side(id);}
    }
    private void install(Route route){
        if(axis==route)return;
        if(axis!=null)reset(null);
        axis=route;serve=route!=null&&Stations.valid(route);
        if(serve)for(int i=0;i<CAR_COUNT;i++)if(atRoute(route,i))
            cars[i].site=new Site(room(Stations.site(route,station(i)),i));
    }
    private static boolean bodyInSensor(class_1297 e){
        return e.method_5805()&&!e.method_7325()&&(e instanceof class_1309||class_1301.field_35589.test(e));
    }
    private static boolean real(class_3222 p,class_3218 w){
        return p.method_51469()==w&&p.method_5805()&&!p.method_7325();
    }
    private static boolean feet(Passenger.Place p,Frame f){
        return inCabin(p.x(),p.z()-f.z())&&Math.abs(p.y()-f.floorTop())<.52;
    }
    private Car carried(class_3222 p){
        Car c=transported.get(p);
        return c!=null&&c.site!=null&&feet(c.site.place(p),c.frame())?c:null;
    }
    boolean riding(class_3222 p){return carried(p)!=null;}
    double playerY(class_3222 p,double vanilla,boolean positional){
        Car c=carried(p);
        if(c==null)return vanilla;
        var landing=settling.get(p);
        if(positional&&landing!=null&&landing.car()==c&&Math.abs(vanilla-c.site.y(c.frame().floorTop()))<.0006)
            aligned.add(p);
        return p.method_23318();
    }
    void moved(class_3222 p){
        transported.remove(p);settling.remove(p);aligned.remove(p);
    }

    private static void tell(class_3222 p,String text){
        p.method_7353(class_2561.method_43470("无障碍电梯 · "+text),true);
    }
    private static String called(Frame f,int floor){
        if(f.landing()==floor&&f.stroke()==OPEN_STEPS)return "本层门已开，请步行入内";
        return f.moving()?"已登记本层，请等轿厢停靠":"呼叫已登记，请等灯转绿";
    }
    private static boolean occluded(class_3222 player,class_3218 world,class_243 aim,double t){
        var eye=new class_243(player.method_23317(),player.method_23320(),player.method_23321());
        var stop=new class_243(eye.field_1352+aim.field_1352*t,eye.field_1351+aim.field_1351*t,eye.field_1350+aim.field_1350*t);
        return world.method_17742(new class_3959(eye,stop,class_3959.class_3960.field_17558,class_3959.class_242.field_1348,player))
                .method_17783()!=class_239.class_240.field_1333;
    }
    String request(class_3222 p,class_3218 w,Route route,String verb,Booking booking){
        install(route);
        if(!serve)throw new IllegalArgumentException("当前线路没有可用站房电梯");
        if(!real(p,w)||p.method_5854()!=null||p.method_31549().field_7479)
            throw new IllegalArgumentException("请先落地并结束当前乘坐");
        if(!LiftLink.compatible(p))throw new IllegalArgumentException("乘梯需使用同版客户端模组");
        var aim=p.method_5828(1);
        for(Car car:cars){
            var s=car.site;
            if(s==null||!s.near(p))continue;
            var b=s.place(p);var f=car.frame();
            if(verb.equals("press")){
                Button hit=button(b,p.method_23320()-s.p.y(),f,s.c*aim.field_1352+s.s*aim.field_1350,
                        aim.field_1351,-s.s*aim.field_1352+s.c*aim.field_1350);
                if(hit==null||occluded(p,w,aim,hit.distance()))continue;
                if(platform(car.id)&&hit.inside()&&hit.floor()==1&&f.landing()!=1&&!booking.liftUp(p,car.id))
                    return "上站台须持本站、本方向有效已检票车票且通过安检；出站下行不受限制";
                if(!car.cycle.request(hit.floor(),hit.inside()))return "正运行，请等到站";
                publish(w,car,f,false);
                return hit.inside()?hit.floor()==f.landing()?"本层开门":"已选 "+levelNumber(car.id,hit.floor())+" 层 · 退入轿厢，门关闭后发车":called(car.frame(),hit.floor());
            }
            if(feet(b,f)){
                if(verb.isEmpty())return platform(car.id)?"空手右键轿厢后壁 1 层出站 / 2 层站台":"空手右键轿厢后壁 2 / 3 层按钮";
                int floor=Integer.parseInt(verb)-levelNumber(car.id,0);
                if(floor<0||floor>1)return platform(car.id)?"本站台电梯连接 1 / 2 层":"本站厅电梯连接 2 / 3 层";
                if(platform(car.id)&&floor==1&&f.landing()!=1&&!booking.liftUp(p,car.id))
                    return "上站台要先完成检票；出站下行不受限制";
                if(!car.cycle.request(floor,true))return "正在行驶，请等到站";
                publish(w,car,f,false);
                return floor==f.landing()?"本层开门":"已选 "+levelNumber(car.id,floor)+" 层，请留在轿厢内";
            }
            if(!verb.isEmpty())continue;
            if(Math.hypot(b.x()-46,b.z()-f.z())>1.95)continue;
            for(int floor=0;floor<2;floor++)if(Math.abs(b.y()-storey(car.id,floor))<.48){
                car.cycle.request(floor,false);
                publish(w,car,f,false);
                return called(car.frame(),floor);
            }
        }
        throw new IllegalArgumentException("请在候车厅或站台电梯门口空手对准呼梯键，步行入内再右键楼层键");
    }
    /** Swept exterior, with world shapes. Interior furniture in the lift
     * is virtual, while any actual block or water is respected. */
    private static boolean advance(class_3218 w,Car car,Frame f,int next,List<class_3222> occupants,Set<class_3222> carriage){
        var site=car.site;double y=next*.001,z=f.z(),old=f.height();
        var path=site.box(41.49,Math.min(old,y)-.133,z-1.52,
                          44.535,Math.max(old,y)+2.818,z+1.52);
        if(!site.loaded(w,path)||!Site.blocksClear(w,path)||!Site.fluidFree(w,path))return false;
        for(var p:occupants)if(!DeckMotion.clear(p,p.method_23317(),site.y(y+FINISH),p.method_23321()))return false;
        for(var p:occupants){
            if(!DeckMotion.move(p,p.method_23317(),site.y(y+FINISH),p.method_23321()))
                LOG.log(System.Logger.Level.WARNING,"Lift move differed from its same-tick sweep");
            carriage.add(p);
        }
        return true;
    }
    private void publish(class_3218 w,Car car,Frame previous,boolean force){
        Frame f=car.frame();Platform.lift(f);
        // while moving or frozen, maintain the local rider's Y reference
        if(!force&&f.equals(previous)&&!f.moving())return;
        for(var p:w.method_18456())if(car.site.near(p)&&LiftLink.compatible(p))
            Link.send(p,f.forRider(transported.get(p)==car).packet());
    }
    private static boolean shaft(Passenger.Place b,Car car){
        return b.x()>=41.82&&b.x()<=44.19&&Math.abs(b.z()-car.side())<1.24
            &&b.y()>=storey(car.id,0)-.4&&b.y()<=storey(car.id,1)+.6;
    }
    // Save/reconnect guard only. If a world was closed mid-ride its car state
    // is not persisted; a tagged player still physically in that shaft can
    // leave it only for a verified landing. Nothing here runs on ordinary arrival.
    private static boolean recover(class_3218 w,class_3222 p,Car c,boolean emergencyExit){
        var s=c.site;var b=s.place(p);var f=c.frame();
        if(!shaft(b,c)||!emergencyExit&&feet(b,f))return false;
        int nearest=Math.abs(b.y()-storey(c.id,0))<Math.abs(b.y()-storey(c.id,1))?0:1;
        for(int k:new int[]{nearest,1-nearest})for(double x:new double[]{46,46.6,47.3}){
            double y=s.y(storey(c.id,k)+.002),z=c.side();
            if(!Platform.passable(w,s.x(x,z),y,s.z(x,z)))continue;
            p.field_6017=0;
            p.method_14251(w,s.x(x,z),y,s.z(x,z),p.method_36454(),p.method_36455());
            tell(p,"重新载入后已从井道返回 "+levelNumber(c.id,k)+" 层候梯区");
            return true;
        }
        return false;
    }
    void tick(class_3218 w,Route route,Booking booking){
        install(route);if(!serve)return;
        clock++;
        var riders=new IdentityHashMap<class_3222,Car>();
        var previous=new Frame[CAR_COUNT];
        var remembered=new IdentityHashMap<class_3222,Integer>();
        var people=w.method_18456();
        known.retainAll(people);recovery.keySet().retainAll(people);
        for(var p:people)if(known.add(p)){
            for(int i=0;i<CAR_COUNT;i++)if(p.method_5752().contains(CABIN_TAG+i)){
                recovery.put(p,i);break;
            }
        }
        for(Car c:cars)if(c.site!=null){
            Frame old=c.frame();previous[c.id]=old;
            var s=c.site;double z=c.side();
            var nearby=new ArrayList<class_3222>();
            boolean sensor=false;
            int at=old.landing();
            boolean observed=people.stream().anyMatch(p->real(p,w)&&s.near(p));
            if(!observed&&!old.busy())continue;
            double y=old.height();
            for(var p:people){
                if(!real(p,w)||!s.near(p))continue;
                var b=s.place(p);
                if(Objects.equals(recovery.get(p),c.id)){
                    if(!shaft(b,c)||feet(b,old))recovery.remove(p);
                    else if(recover(w,p,c,false)){b=s.place(p);recovery.remove(p);}
                    else remembered.put(p,c.id);
                }
                if(p.method_5854()==null&&!p.method_31549().field_7479&&inCabin(b.x(),b.z()-z)){
                    double room=b.y()-old.floorTop();
                    if(room>=-.14&&room<=.91)remembered.put(p,c.id);
                    if(feet(b,old))nearby.add(p);
                }
            }
            // A full body footprint at the edge or another occupied entity
            // prevents closure. The door moves only while the gap stays clear.
            var lane=s.box(43.881,y-.10,z-.94,44.835,y+2.51,z+.94);
            if(at>=0&&!old.moving()&&s.loaded(w,lane)){
                sensor=!w.method_8333(null,lane,Lifts::bodyInSensor).isEmpty();
                if(old.busy())sensor|=!Site.blocksClear(w,s.box(44.50,y+.02,z-.92,44.716,y+2.51,z+.92));
            }
            var cabin=s.box(41.49,y-.01,z-1.475,44.475,y+2.57,z+1.475);
            boolean strangers=s.loaded(w,cabin)&&!w.method_8333(null,cabin,e->bodyInSensor(e)&&!nearby.contains(e)).isEmpty();
            boolean unsupported=nearby.stream().anyMatch(p->!LiftLink.compatible(p));
            boolean lockedUp=platform(c.id)&&!old.moving()&&at==0&&c.cycle.destination()==1
                &&nearby.stream().anyMatch(p->!booking.liftUp(p,c.id));
            boolean stop=sensor||strangers||unsupported||lockedUp;
            if(old.moving())for(var p:nearby)riders.put(p,c);
            var followed=Collections.newSetFromMap(new IdentityHashMap<class_3222,Boolean>());
            c.cycle.tick(!nearby.isEmpty(),stop,n->advance(w,c,old,n,nearby,followed));
            for(var p:followed)riders.put(p,c);
            Frame next=c.frame();
            if(old.moving()&&!next.moving()&&next.landing()>=0)
                for(var p:followed)settling.put(p,new Landing(c,next.mm()));
            if(clock%20==1)for(var p:nearby){
                Frame f=c.frame();
                tell(p,lockedUp?"有乘客不符合该站台乘车凭证或安检要求；本层仍可离开":f.blocked()?"井道暂不能通过，停止并等待恢复":f.ascending()?"上行 · "+levelNumber(c.id,1)+" 层":f.moving()?"下行 · "+levelNumber(c.id,0)+" 层":
                    f.stroke()==OPEN_STEPS?"门已开，步行离开或空手右键楼层键":stop?"请让开门边安全区":c.cycle.destination()>=0?"请等门关闭":"空手右键楼层键");
            }
            // Written immediately for collision; networking sees the new carriage map below.
            Platform.lift(c.frame());
        }
        var before=Map.copyOf(transported);
        // Only after a position-bearing vanilla packet on the arrived
        // floor can gravity take over. Horizontal movement stays vanilla.
        settling.entrySet().removeIf(e->{
            var p=e.getKey();var a=e.getValue();Car c=a.car();Frame f=c.frame();
            if(aligned.contains(p)||!people.contains(p)||!real(p,w)||p.method_5854()!=null||
                    c.site==null||a.mm()!=f.mm()||!feet(c.site.place(p),f))return true;
            riders.put(p,c);
            return false;
        });
        aligned.clear();
        transported.clear();transported.putAll(riders);
        for(Car c:cars)if(c.site!=null){
            Frame f=c.frame();
            publish(w,c,previous[c.id],clock%40==1||before.containsValue(c)||riders.containsValue(c));
        }
        for(var p:people){
            Integer id=remembered.get(p);
            for(String t:List.copyOf(p.method_5752()))if(t.startsWith(CABIN_TAG)&&!t.equals(CABIN_TAG+id))p.method_5738(t);
            if(id!=null)p.method_5780(CABIN_TAG+id);
        }
    }
    void reset(class_3218 w){
        for(var c:cars){
            if(w!=null&&c.site!=null)for(var p:w.method_18456())if(real(p,w)&&p.method_5752().contains(CABIN_TAG+c.id)){
                if(recover(w,p,c,true))p.method_5738(CABIN_TAG+c.id);
            }
            c.cycle=new LiftCycle(c.id);c.site=null;Platform.lift(c.frame());
        }
        transported.clear();settling.clear();aligned.clear();known.clear();recovery.clear();axis=null;serve=false;clock=0;
    }
}

