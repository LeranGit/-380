package rail380.server;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.*;
import net.minecraft.server.MinecraftServer;
import rail380.app.*;
import rail380.geometry.Route.Point;
import rail380.wire.Link;

/** One server-authoritative demonstration line in the Overworld, operated by level-2 players. */
public final class Harmony implements ModInitializer {
    private static final System.Logger LOG=System.getLogger("Harmony380");
    private static final class_3230<Integer> TICKET=class_3230.method_14291("harmony380",Integer::compare);
    private final Set<class_3222> synced=Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<Point> draft=new ArrayList<>();
    private class_3218 world;
    private Service train;
    private Service mate;
    private final Seat[] seats=new Seat[2];
    private final int[] destination={-1,-1};
    private final Corridor[] corridors=new Corridor[2];
    private int count(){return mate==null?1:2;}
    private Service vehicle(int lane){return lane==0?train:mate;}
    private int rider(class_3222 p){
        for(int i=0;i<count();i++)if(seats[i]!=null&&seats[i].rider==p)return i;
        return -1;
    }
    private void run(boolean value){train.run(value);if(mate!=null)mate.run(value);dirty=true;}
    private void sync(){
        Platform.sync(false,train.route,mate==null?null:mate.route,train.reverse(),Stations.doors(train.dwell(),train.route.shuttle),train.second());
        TrainCollision.server(train,mate);
    }
    private final Booking booking=new Booking();
    private final Lifts lifts=new Lifts();
    private static final Set<String> PUBLIC=Set.of("hall","plaza","platform","exit","coach","board","sit","tray","water","leave","status","help","12306","buy","ticket","lift");
    private Construction site;
    private String holdReason="等待前方区块";
    private String terrainStatus(){return site==null?"地形施工未启用":"地形施工已启用 · "+site.works.status();}
    private Preparation prep;
    private void cancelPrep(){if(prep!=null){prep.cancel();prep=null;}}
    private int revision;
    private long sequence;
    private Path file;
    private byte[] routeData;
    private boolean dirty;

    @Override public void onInitialize(){
        Link.install();
        ServerLifecycleEvents.SERVER_STARTED.register(this::start);
        ServerLifecycleEvents.BEFORE_SAVE.register((server,flush,force)->save());
        ServerLifecycleEvents.SERVER_STOPPING.register(server->{cancelPrep();lifts.reset(world);for(int i=0;i<2;i++)unseat(i,true);save();booking.map(null);synced.clear();Platform.sync(false,null,false,0);TrainCollision.server(null,null);world=null;train=null;site=null;});
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        CommandRegistrationCallback.EVENT.register((dispatcher,access,environment)->{
            var base=LiteralArgumentBuilder.<class_2168>literal("h380")
                .executes(ctx->command(ctx.getSource(),"help"));
            for(String verb:List.of("terrain","demo","curve","real","point","undo","reset","build","hall","plaza","platform","exit","coach","board","sit","tray","water","leave","go","pause","status","clear","prepare","cancel","help","12306","buy","ticket","lift")){
                var sub=LiteralArgumentBuilder.<class_2168>literal(verb).executes(ctx->command(ctx.getSource(),verb));
                if(!PUBLIC.contains(verb))sub.requires(source->source.method_9259(2));
                if(List.of("terrain","demo","curve","real","build","point","coach","buy","platform").contains(verb)){
                    sub.then(RequiredArgumentBuilder.<class_2168,String>argument("options",StringArgumentType.greedyString())
                        .executes(ctx->command(ctx.getSource(),verb+" "+ctx.getArgument("options",String.class))));
                }
                base.then(sub);
            }
            dispatcher.register(base);
        });
    }
    private void start(MinecraftServer server){
        site=null;synced.clear();draft.clear();dirty=false;train=mate=null;Arrays.fill(seats,null);sequence=0;
        world=server.method_30002();
        file=server.method_27050(class_5218.field_24188).resolve("data").resolve("harmony380.bin");
        corridors[0]=new Corridor(manager(1,0));corridors[1]=new Corridor(manager(1,2));load();
    }
    private Corridor.Chunks manager(int radius,int key){
        return new Corridor.Chunks(){
            public boolean ready(int x,int z){return world.method_37116(class_1923.method_8331(x,z));}
            public void acquire(int x,int z){world.method_14178().method_17297(TICKET,new class_1923(x,z),radius,key);}
            public void release(int x,int z){world.method_14178().method_17300(TICKET,new class_1923(x,z),radius,key);}
        };
    }
    private void load(){
        if(Files.isRegularFile(file))try{
            if(Files.size(file)>4096)throw new IOException("Oversized line save");
            var bytes=Files.readAllBytes(file);
            train=Protocol.load(bytes);
            if(train.line.shuttle()&&Protocol.earthworks(bytes))site=new Construction(world,train.line);
            // An older unstarted save may still have closed doors at tick zero.
            if(!train.route.shuttle&&train.state()==Service.State.READY&&train.dwell()==0&&Stations.valid(train.route)){
                if(train.reverse())train.restore(false,train.line.plan(train.route,false).durationTicks(),65,false);
                else train.initialStop();
                dirty=true;
            }
            map();
        }catch(RuntimeException|IOException e){LOG.log(System.Logger.Level.ERROR,"Unable to read "+file,e);}
    }
    private void save(){
        if(file==null || !dirty)return;
        try{
            if(train==null)Files.deleteIfExists(file);
            else {
                Files.createDirectories(file.getParent());
                Path tmp=file.resolveSibling("harmony380.bin.tmp");
                Files.write(tmp,Protocol.save(train,site!=null));
                try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
                catch(AtomicMoveNotSupportedException noAtomic){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
            }
            dirty=false;
        }catch(IOException e){LOG.log(System.Logger.Level.ERROR,"Cannot save Harmony380",e);}
    }
    private void map(){
        mate=train.line.shuttle()?new Service(train.line.opposite()):null;
        if(mate!=null)mate.restore(train.reverse(),train.pilot().ticks(),train.dwell(),train.enabled(),train.second());
        sync();
        booking.map(train.route);
        revision++;
        routeData=Protocol.route(train.line,revision);
        synced.clear();
    }
    private void unseat(){for(int i=0;i<2;i++)unseat(i);}
    private void unseat(int lane){unseat(lane,false);}
    private void unseat(int lane,boolean interrupted){
        Seat seat=seats[lane];Service t=vehicle(lane);
        if(seat!=null){
            booking.disembark(seat.rider,interrupted);
            seat.close(world,t.atStop(),t,lane);seats[lane]=null;t.coach(0);
        }
        if(corridors[lane]!=null)corridors[lane].clear();
    }
    private String travel(int lane){
        if(mate==null)return Stations.display(train.dwell(),train.reverse());
        int stop=train.station(lane);
        boolean back=train.leavingReverse()^(lane==1);
        return "C38"+(lane==0?"01":"02")+" · "+(train.dwell()>0?Stations.name(stop)+"站":"下一站 "+Stations.name(stop))
            +" · 开往"+Stations.name(back?0:2);
    }
    private void tick(MinecraftServer server){
        if(train==null||world==null)return;
        sequence++;
        if(site!=null)site.works.beginTick();
        if(prep!=null && prep.active())prep.step(site==null?null:site.works);
        var players=server.method_3760().method_14571();
        boolean changed=false;
        for(int i=0;i<count();i++){
            Seat seat=seats[i];
            if(seat!=null && (!seat.valid(world)||!players.contains(seat.rider))){unseat(i,true);changed=true;}
        }
        lifts.tick(world,train.route);
        if(sequence%400==0)booking.trim(players);
        for(class_3222 p:players)if(p.method_51469()==world && !lifts.riding(p) && p.method_5854()==null){
            booking.tick(p,world,sequence,train);
            Escalators.tick(p,world,train.route);
        }
        // Use vanilla mounted input, so a walk never changes ticket ownership or detaches the rider.
        for(int i=0;i<count();i++){
            var t=vehicle(i);
            if(seats[i]!=null){
                var p=seats[i].rider;
                changed|=t.walk(p.field_6250,p.method_36454(),pos->world.method_37116(class_1923.method_8331(
                        ((int)Math.floor(pos.x()))>>4,((int)Math.floor(pos.z()))>>4)));
            }
            int beams=0;
            for(var p:players)if(p.method_51469()==world && !p.method_7325() && p.method_5854()==null)
                beams|=TrainCollision.sensors(i,p.method_23317(),p.method_23318(),p.method_23321());
            changed|=t.passage().tick(t.along(),beams);
            changed|=t.tickTable();
        }
        var before=train.state();
        // Both reservations advance even if one is currently waiting.
        boolean ready=true;
        for(int i=0;i<count();i++)if(seats[i]!=null)ready&=corridors[i].update(vehicle(i),seats[i].highEnd);
        holdReason="等待前方区块";
        if(site!=null){
            boolean clear=true;
            for(int i=0;i<count();i++)if(seats[i]!=null)
                clear&=site.clearAhead(i,vehicle(i),seats[i].highEnd);
            if(!clear && ready)holdReason="等待线路净空";
            ready&=clear;
            for(var p:players)if(p.method_51469()==world){
                int lane=rider(p);
                int dir=lane<0?0:(vehicle(lane).reverse()^(lane==1)?-1:1);
                site.around(p,dir);
                if(lane>=0 && !ready && sequence%60==1 && !site.works.warning().isEmpty())
                    p.method_7353(class_2561.method_43470("列车等待净空"+site.works.warning()),false);
            }
        }
        if(ready&&train.enabled()&&train.dwell()==0)for(var p:players){
            if(p.method_51469()!=world||p.method_7325()||p.method_5854()!=null||lifts.riding(p))continue;
            if(TrainCollision.blocked(p.method_5829(),train,mate)){
                ready=false;
                holdReason="等待玩家离开线路";
                if(sequence%40==1)p.method_7353(class_2561.method_43470("列车正在等待，请离开列车通行范围"),false);
            }
        }
        train.tick(ready);
        if(mate!=null)mate.tick(ready);
        sync();
        if(train.enabled() && train.dwell()==51){
            for(var p:players)if(p.method_51469()==world){
                for(int i=0;i<count();i++){
                    var station=mate==null?train.route.at(train.reverse()?102:train.route.length()-102):Stations.site(train.route,train.station(i));
                    if(Math.hypot(p.method_23317()-station.x(),p.method_23321()-station.z())<113&&Math.abs(p.method_23318()-station.y())<7){
                        Link.send(p,new byte[]{Passenger.FLASH,Passenger.CLOSING});break;
                    }
                }
            }
        }
        for(int i=0;i<count();i++){
            int here=mate==null?(train.reverse()?0:2):train.station(i);
            if(seats[i]!=null && train.dwell()==train.stopTime()-54 && destination[i]==here){
                var p=seats[i].rider;unseat(i);changed=true;
                p.method_7353(class_2561.method_43470("已到 "+(mate==null?Stations.name(here==2):Stations.name(here))+" · 本次行程结束，返程请重新购票"),false);
            }
        }
        if(Stations.boarding(Stations.doors(train.dwell(),train.route.shuttle)) && (prep==null||!prep.active()) && sequence%3==0)
            for(class_3222 p:players)if(p.method_51469()==world){
                int n=Platform.entrance(p),lane=booking.lane(p);
                if(n>0 && lane>=0 && seats[lane]==null && Booking.passed(p)
                    && booking.admit(p,train,lane,sequence) && command(p.method_5671(),"coach "+n)==1)changed=true;
            }
        if(train.enabled())dirty=true;
        for(int i=0;i<count();i++)if(seats[i]!=null) {
            var t=vehicle(i);
            seats[i].moveTo(t);
            String hint=seats[i].water.hint(sequence,t.walking()?t.along():-1);
            if(hint!=null){
                if(sequence%4==0)seats[i].rider.method_7353(class_2561.method_43470(hint),true);
            }else if(sequence%10==0)seats[i].rider.method_7353(class_2561.method_43470(
                    (t.coach()==0?"驾驶室":t.coach()+(t.walking()?" 车 · 过道":" 车"))+" · "+travel(i)+(t.state()==Service.State.BUFFERING?" · "+holdReason:"")+
                    (t.dwell()>0?"  "+((t.dwell()+19)/20)+"s":String.format(Locale.ROOT,"  %.1f km/h  余 %.0f m",t.speed(),t.remaining()))),true);
        }
        boolean doors=train.enabled() && train.dwell()>0 && (train.dwell()>=train.stopTime()-42||train.dwell()<=62);
        if(sequence%4!=0 && !doors && !changed && before==train.state())return;
        synced.removeIf(p->!players.contains(p));
        for(class_3222 p:players){
            if(p.method_51469()!=world){
                if(synced.remove(p))Link.send(p,new byte[]{Protocol.CLEAR});
                continue;
            }
            if(!synced.contains(p)){
                if(!Link.send(p,routeData))continue;
                synced.add(p);
            }
            int lane=rider(p);
            Seat seat=lane>=0?seats[lane]:null;
            int index=Math.max(lane,0);
            var frame=vehicle(index).sample(revision,sequence,seat==null?0:seat.method_5628(),seat!=null&&seat.highEnd).atLane(index);
            if(!Link.send(p,Protocol.state(frame,train.passage(),mate==null?null:mate.passage(),
                    train.tableCode(),mate==null?0:mate.tableCode())))synced.remove(p);
        }
    }
    private String preparation(){
        return prep==null?"":prep.failed()?"  ·  预生成超时":"  ·  线路准备 "+prep.percent()+"%";
    }
    private String status(){
        var label=switch(train.state()){
            case READY->"待发";case RUNNING->"运行";case DWELLING->"停站 "+((train.dwell()+19)/20)+"s";
            case PAUSED->"暂停";case BUFFERING->holdReason;
        };
        if(mate!=null)return travel(0)+"  /  "+travel(1)+"  ·  "+label+String.format(Locale.ROOT,"  %.1f km/h · 余 %.0f m",train.speed(),train.remaining());
        return Stations.display(train.dwell(),train.reverse())+"  "+String.format(Locale.ROOT,"CRH380%s  %s  %s  %.1f km/h  余 %.0f m  ×%d",
            train.line.variant(),train.reverse()?"B→A":"A→B",label,train.speed(),
            train.route.length()-Line.LENGTH-train.pilot().s(),train.line.compression());
    }
    private static void say(class_2168 src,String msg){src.method_9226(()->class_2561.method_43470(msg),false);}
    private static void check(boolean ok,String msg){if(!ok)throw new IllegalArgumentException(msg);}
    private int command(class_2168 src,String text){
        try{
            String[] a=text.strip().split("\\s+");
            String op=a[0];
            if(op.equals("help")){
                say(src,"/h380 demo A 三站双线 140 km · plaza 广场 · hall 安检前 · 12306 选到站 · ticket 查票 · lift 电梯 · platform 1/2 · coach 4 · W/S 沿过道走 · 空格或 sit 就座 · 玻璃瓶右键或 water 接水 · board · leave\n舒城东 — 桐城东 — 安庆西 · 自动对开，站台随班次变更 · 管理员 pause / go / prepare / cancel / clear / terrain on|off|status（新三站线自动开挖地形，清线不回填） · 单线 curve / real / point / undo / reset / build");return 1;
            }
            check(world!=null,"主世界尚未就绪");
            class_3222 player=src.method_44023();
            check(player!=null && player.method_51469()==world && !player.method_7325(),"请在主世界以非旁观玩家身份操作");
            if(!PUBLIC.contains(op))
                check(src.method_9259(2) && player.method_7337(),"调度需要主世界创造管理员");
            double x=player.method_23317(), y=player.method_23318(), z=player.method_23321();
            if(op.equals("point")||op.equals("undo")||op.equals("reset")){
                if(op.equals("reset"))draft.clear();
                else if(op.equals("undo")){if(!draft.isEmpty())draft.removeLast();}
                else {
                    check(draft.size()<Line.MAX_POINTS,"最多 128 个点");
                    check(a.length==1||a.length==4,"/h380 point [x y z]");
                    draft.add(a.length==1?new Point(x,y,z):new Point(Double.parseDouble(a[1]),Double.parseDouble(a[2]),Double.parseDouble(a[3])));
                }
                say(src,"共用线路草稿 · "+draft.size()+" 个控制点");return 1;
            }
            if(Set.of("demo","curve","real","build").contains(op)){
                check(train==null,"已有线路。确认移除时输入 /h380 clear");
                String variant=a.length>1?a[1].toUpperCase(Locale.ROOT):"A";
                check(a.length<=(op.equals("build")?4:2),"参数过多，输入 /h380 help");
                Line line=op.equals("build")?new Line(variant,a.length>2?Integer.parseInt(a[2]):350,a.length>3?Integer.parseInt(a[3]):1,draft)
                    :op.equals("demo")?Line.shuttle(variant,x,y,z,player.method_36454()):Line.demo(variant,x,y,z,player.method_36454(),op.equals("real"),op.equals("curve"));
                train=new Service(line);train.initialStop();map();
                if(line.shuttle()){
                    site=new Construction(world,line);
                    say(src,"三站线将按需开挖自然地形，清线不会回填。/h380 terrain off 可停止后续施工。");
                }
                dirty=true;save();
                say(src,status()+"  ·  /h380 hall 到进站口  ·  /h380 12306 购票，通过安检后按票面站台候车");return 1;
            }
            check(train!=null,"请先用 /h380 demo A 建立演示线");
            boolean onboard=rider(player)>=0;
            if(lifts.riding(player))check(Set.of("status","ticket","clear").contains(op),"请等电梯到达");
            switch(op){
                case "12306"->{
                    check(booking.available(),"当前线路未设客运站台，请在设站线路购票");
                    check(booking.show(player,train,onboard,false),"请使用同版本客户端模组");
                }
                case "ticket"->say(src,booking.ticket(player,onboard));
                case "buy"->{
                    check(booking.available(),"此线路没有平直站台，无法出售客票");
                    boolean gui=a.length>=2&&a[1].equals("gui");
                    int arg=gui?2:1;
                    check(a.length<=arg+1&&(a.length==arg||a[arg].matches("[1-3]")),"/h380 buy [1 舒城东 / 2 桐城东 / 3 安庆西]");
                    if(onboard)say(src,"本次车票已使用，请到站后购买返程票");
                    else say(src,booking.buy(player,a.length==arg?booking.target(player):Integer.parseInt(a[arg])-1));
                    if(gui)booking.show(player,train,onboard,true);
                }
                case "lift"->{
                    check(Booking.passed(player),"请先购票并通过安检");
                    say(src,lifts.ride(player,world,train.route));
                }
                case "hall","plaza"->{
                    int back=op.equals("hall")?booking.returnStop(player):-1;
                    check(Platform.terminal(player,world,op.equals("plaza"),back),"请靠近车站，检查目标区域已加载且有足够净空");
                    if(back>=0)booking.returned(player);
                    booking.release(player);
                    say(src,(mate==null?"桐城东":Stations.name(booking.station(player)))+(op.equals("plaza")?"站广场 · 进门后向左右乘扶梯，正门进站，一层左侧出站。":" · 空手右键售票机或 /h380 12306 选到站，过检后请看站台指引"));
                }
                case "exit"->{
                    check(Platform.exit(player,world),"请先在站台上站好，换到下方有实心地面的位置");
                    booking.release(player);say(src,"已从站台返回地面");
                }
                case "platform"->{
                    check(player.method_5854()==null,"请先下车");
                    check(Booking.passed(player),"请购票并通过安检后再前往站台");
                    check(a.length==1||a.length==2&&a[1].matches("[12]"),"/h380 platform [1 或 2]");
                    int lane=a.length==1?booking.advice(player,train):Integer.parseInt(a[1])-1;
                    check(lane<count(),"旧线仅设 1 站台");
                    boolean placed=false;
                    for(int i:new int[]{4,3,5,2,6,1,7,0}){
                        if(mate!=null?Platform.visit(player,world,booking.station(player),lane,i):
                                Platform.visit(player,world,false,i)||Platform.visit(player,world,true,i)){placed=true;break;}
                    }
                    check(placed,"请先靠近检票口或站台，确保目标区域已加载");
                    say(src,"已到 "+(lane+1)+" 站台 · 核对方向，绿灯时走向车门或输入 /h380 coach 4。出站请沿绿色标牌下到一层");
                }
                case "board","coach"->{
                    check(prep==null || !prep.active(),"正在准备线路，完成后上车或用 cancel 结束");
                    int lane=booking.lane(player);
                    check(lane>=0 && lane<count(),"请先到站台候车");
                    Service t=vehicle(lane);
                    check(seats[lane]==null && player.method_5854()==null,"本列席位已占用或你正在骑乘");
                    check(t.atStop(),"仅可在站停时登车");
                    if(booking.available())check(t.dwell()>0 && booking.admit(player,t,lane,sequence),"请核对票面方向、安检状态和站台，绿灯亮时才可上车");
                    check(t.dwell()==0?!t.enabled():Stations.boarding(Stations.doors(t.dwell(),t.route.shuttle)),"请等站台门绿灯亮起再上车");
                    boolean high=!t.leavingReverse();
                    int coach=0;
                    if(op.equals("coach")){
                        check(a.length==2&&a[1].matches("0?[1-8]"),"/h380 coach 1 至 8");
                        coach=Integer.parseInt(a[1]);
                    }
                    var pos=coach==0?t.seatPose(high,t.seatS(high)):
                        Service.coachPose(t.route,coach,t.nose()-(train.reverse()?0:204)+Service.coachOffset(coach));
                    check(Math.hypot(Math.hypot(x-pos.x(),z-pos.z()),y-pos.y())<=56,"请靠近目标车厢 56 米内，位置约在 "+Math.round(pos.x())+" "+Math.round(pos.y())+" "+Math.round(pos.z()));
                    check(world.method_37116(class_1923.method_8331(((int)Math.floor(pos.x()))>>4,((int)Math.floor(pos.z()))>>4)),"驾驶室所在区块尚未就绪");
                    check(Link.send(player,routeData),"乘车需安装同版本客户端模组");
                    Seat next=new Seat(world,player,high,pos);
                    check(world.method_8649(next),"座位创建失败");
                    player.field_13987.method_14363(x,y,z,(float)pos.yaw(),(float)pos.pitch());
                    if(!player.method_5873(next,true)){next.method_31472();throw new IllegalArgumentException("上车失败");}
                    t.coach(coach);seats[lane]=next;next.moveTo(t);
                    destination[lane]=mate==null?(train.reverse()?2:0):booking.target(player);
                    if(booking.available()){
                        booking.boarded(player);
                        if(!train.enabled()&&mate==null){
                            train.restore(train.reverse(),train.pilot().ticks(),Math.max(108,train.dwell()),true);
                            dirty=true;
                        }
                    }
                    say(src,coach==0?"已进入驾驶室 · 到目的站自动下车":
                            "已入座 · W/S 沿过道走动，靠近车厢端门自动开启，空格回到本车座位 · 到站自动下车");
                }
                case "tray"->{
                    check(onboard && seats[rider(player)].valid(world),"请先乘车");
                    check(player.method_6047().method_7960() && vehicle(rider(player)).toggleTable(),
                        "请坐在客室座位上，主手留空再打开小桌板");
                }
                case "water"->{
                    int lane=rider(player);
                    check(lane>=0&&seats[lane].valid(world),"请先乘车");
                    var t=vehicle(lane);
                    check(t.coach()>0&&t.walking(),"请先起身，走到车厢连接处的饮水机旁");
                    seats[lane].fill(t,sequence);
                }
                case "sit"->{
                    check(onboard,"当前没有乘车");
                    var t=vehicle(rider(player));
                    check(t.walking(),"当前已就座");
                    var pos=Service.coachPose(t.route,t.coach(),t.seatS(false));
                    check(world.method_37116(class_1923.method_8331(((int)Math.floor(pos.x()))>>4,((int)Math.floor(pos.z()))>>4)),
                        "座位所在区块正在加载，请稍后再试");
                    t.sit();
                    say(src,"已回到 "+t.coach()+" 车座位");
                }
                case "leave"->{check(train.atStop()&&(train.dwell()==0||Stations.boarding(Stations.doors(train.dwell(),train.route.shuttle))),"请等车门开好，绿灯亮起后再下车");check(onboard,"当前没有乘车");unseat(rider(player));say(src,"已下车");}
                case "terrain"->{
                    check(train.line.shuttle(),"地形施工只适用于三站双线");
                    check(a.length<=2,"/h380 terrain on|off|status");
                    switch(a.length==1?"status":a[1]){
                        case "on"->{site=new Construction(world,train.line);dirty=true;save();
                            say(src,"开始按需开挖地形，清线不会回填。");}
                        case "off"->{site=null;dirty=true;save();}
                        case "status"->{}
                        default->throw new IllegalArgumentException("/h380 terrain on|off|status");
                    }
                    say(src,terrainStatus());
                }
                case "prepare"->{
                    check(!train.enabled()&&seats[0]==null&&seats[1]==null,"请先暂停列车并离座");
                    check(prep==null||!prep.active(),"线路正在准备，status 可查进度");
                    prep=new Preparation(train.route,manager(site==null?3:4,1));
                    say(src,"开始逐段加载沿线地形。施工已开启时会同步开挖区间，增加存档体积。cancel 停止预生成。");
                }
                case "cancel"->{cancelPrep();say(src,"已释放预生成占用。");}
                case "go"->{cancelPrep();run(true);say(src,status());}
                case "pause"->{run(false);say(src,status());}
                case "status"->say(src,status()+"  ·  活跃预取票 "+(corridors[0].count()+corridors[1].count())+preparation()+" · "+terrainStatus());
                case "clear"->{
                    for(var p:world.method_18456())if(!p.method_7337()&&!p.method_7325())
                        check(!Platform.standing(p)&& rider(p)<0,"有生存乘客，请先离开轨道、站台和列车");
                    cancelPrep();lifts.reset(world);unseat();booking.map(null);Platform.sync(false,null,false,0);TrainCollision.server(null,null);
                    for(var p:world.method_18456())booking.release(p);
                    for(var p:synced)Link.send(p,new byte[]{Protocol.CLEAR});
                    synced.clear();train=mate=null;site=null;routeData=null;dirty=true;save();
                    say(src,"已移除演示列车和线路，已开挖地形及衬砌保留。");
                }
                default->throw new IllegalArgumentException("输入 /h380 help");
            }
            return 1;
        }catch(IllegalArgumentException ex){src.method_9213(class_2561.method_43470("Harmony 380 · "+ex.getMessage()));return 0;}
    }
}
