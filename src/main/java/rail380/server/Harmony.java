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
    private Seat seat;
    private Corridor corridor;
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
        ServerLifecycleEvents.SERVER_STOPPING.register(server->{cancelPrep();unseat();save();synced.clear();Platform.sync(false,null,false,0);world=null;train=null;});
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        CommandRegistrationCallback.EVENT.register((dispatcher,access,environment)->{
            var base=LiteralArgumentBuilder.<class_2168>literal("h380")
                .executes(ctx->command(ctx.getSource(),"help"));
            for(String verb:List.of("demo","curve","real","point","undo","reset","build","hall","plaza","platform","exit","coach","board","leave","go","pause","status","clear","prepare","cancel","help")){
                var sub=LiteralArgumentBuilder.<class_2168>literal(verb).executes(ctx->command(ctx.getSource(),verb));
                if(!Set.of("hall","plaza","platform","exit","coach","board","leave","status","help").contains(verb))sub.requires(source->source.method_9259(2));
                if(List.of("demo","curve","real","build","point","coach").contains(verb)){
                    sub.then(RequiredArgumentBuilder.<class_2168,String>argument("options",StringArgumentType.greedyString())
                        .executes(ctx->command(ctx.getSource(),verb+" "+ctx.getArgument("options",String.class))));
                }
                base.then(sub);
            }
            dispatcher.register(base);
        });
    }
    private void start(MinecraftServer server){
        synced.clear();draft.clear();dirty=false;train=null;seat=null;sequence=0;
        world=server.method_30002();
        file=server.method_27050(class_5218.field_24188).resolve("data").resolve("harmony380.bin");
        corridor=new Corridor(manager(1,0));load();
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
            train=Protocol.load(Files.readAllBytes(file));map();
        }catch(RuntimeException|IOException e){LOG.log(System.Logger.Level.ERROR,"Unable to read "+file,e);}
    }
    private void save(){
        if(file==null || !dirty)return;
        try{
            if(train==null)Files.deleteIfExists(file);
            else {
                Files.createDirectories(file.getParent());
                Path tmp=file.resolveSibling("harmony380.bin.tmp");
                Files.write(tmp,Protocol.save(train));
                try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
                catch(AtomicMoveNotSupportedException noAtomic){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
            }
            dirty=false;
        }catch(IOException e){LOG.log(System.Logger.Level.ERROR,"Cannot save Harmony380",e);}
    }
    private void map(){
        Platform.sync(false,train.route,train.reverse(),train.dwell());
        revision++;
        routeData=Protocol.route(train.line,revision);
        synced.clear();
    }
    private void unseat(){
        if(seat!=null){seat.close(world,train!=null&&train.atStop(),train);seat=null;if(train!=null)train.coach(0);}
        if(corridor!=null)corridor.clear();
    }
    private void tick(MinecraftServer server){
        if(train==null||world==null)return;
        sequence++;
        if(prep!=null && prep.active())prep.step();
        var players=server.method_3760().method_14571();
        boolean changed=false;
        if(seat!=null && (!seat.valid(world)||!players.contains(seat.rider))){unseat();changed=true;}
        var before=train.state();
        boolean ready=seat==null||corridor.update(train,seat.highEnd);
        train.tick(ready);
        Platform.sync(false,train.route,train.reverse(),train.dwell());
        if(seat==null && Stations.boarding(train.dwell()) && (prep==null||!prep.active()) && sequence%3==0)
            for(class_3222 p:players)if(p.method_51469()==world){
                int n=Platform.entrance(p);
                if(n>0 && command(p.method_5671(),"coach "+n)==1){changed=true;break;}
            }
        if(train.enabled())dirty=true;
        if(seat!=null) {
            seat.moveTo(train);
            if(sequence%10==0)seat.rider.method_7353(class_2561.method_43470(
                    (train.coach()==0?"驾驶室":train.coach()+" 车")+" · "+Stations.display(train.dwell(),train.reverse())+
                    (train.dwell()>0?"  "+((train.dwell()+19)/20)+"s":String.format(Locale.ROOT,"  %.1f km/h  余 %.0f m",train.speed(),train.route.length()-Line.LENGTH-train.pilot().s()))),true);
        }
        boolean doors=train.enabled() && train.dwell()>0 && (train.dwell()>=258||train.dwell()<=62);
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
            boolean cab=seat!=null && seat.rider==p;
            if(!Link.send(p,Protocol.state(train.sample(revision,sequence,cab?seat.method_5628():0,cab&&seat.highEnd))))synced.remove(p);
        }
    }
    private String preparation(){
        return prep==null?"":prep.failed()?"  ·  预生成超时":"  ·  线路准备 "+prep.percent()+"%";
    }
    private String status(){
        var label=switch(train.state()){
            case READY->"待发";case RUNNING->"运行";case DWELLING->"停站 "+((train.dwell()+19)/20)+"s";
            case PAUSED->"暂停";case BUFFERING->"等待前方区块";
        };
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
                say(src,"/h380 demo A  ·  curve B  ·  real C  ·  plaza  ·  hall  ·  platform  ·  exit  ·  coach 2  ·  board  ·  prepare  ·  cancel  ·  go  ·  pause  ·  leave  ·  status  ·  clear\n自建线路用 point [x y z]、undo、reset、build A 350 1。主世界创造管理员可建线。乘客用 board 上车，leave 下车。");return 1;
            }
            check(world!=null,"主世界尚未就绪");
            class_3222 player=src.method_44023();
            check(player!=null && player.method_51469()==world && !player.method_7325(),"请在主世界以非旁观玩家身份操作");
            if(!Set.of("hall","plaza","platform","exit","coach","board","leave","status").contains(op))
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
                    :Line.demo(variant,x,y,z,player.method_36454(),op.equals("real"),op.equals("curve"));
                train=new Service(line);train.initialStop();map();dirty=true;save();
                say(src,status()+"  ·  /h380 board 上车  ·  /h380 go 发车");return 1;
            }
            check(train!=null,"请先用 /h380 demo A 建立演示线");
            switch(op){
                case "hall","plaza"->{
                    check(Platform.terminal(player,world,op.equals("plaza")),"请靠近桐城东站，检查目标区域已加载且有足够净空");
                    say(src,op.equals("plaza")?"桐城东站广场 · 从架空层进站，向左或向右乘扶梯，再沿站房回到二层正门。出站口在面向站房时的一层左侧":"桐城东站二层主厅 · 1 号检票口平进 1 站台，去 2 站台从厅内两侧横向上楼过天桥");
                }
                case "exit"->{
                    check(Platform.exit(player,world),"请先在站台上站好，换到下方有实心地面的位置");
                    say(src,"已从站台返回地面");
                }
                case "platform"->{
                    check(player.method_5854()==null,"请先下车");
                    boolean placed=false;
                    for(int i:new int[]{7,0,6,1,5,2,4,3}){
                        if(Platform.visit(player,world,false,i)||Platform.visit(player,world,true,i)){placed=true;break;}
                    }
                    check(placed,"请靠近已加载的平直站台并检查上方是否有障碍");
                    say(src,"已到站台 · 绿灯时走向车门上车，或输入 /h380 coach 2。出站请沿绿色标牌下到一层");
                }
                case "board","coach"->{
                    check(prep==null || !prep.active(),"正在准备线路，完成后上车或用 cancel 结束");
                    check(seat==null && player.method_5854()==null,"驾驶位已占用或你正在骑乘");
                    check(train.atStop(),"仅可在站停时登车");
                    check(train.dwell()==0?!train.enabled():Stations.boarding(train.dwell()),"请等站台门绿灯亮起再上车");
                    boolean high=(train.dwell()>0)==train.reverse();
                    int coach=0;
                    if(op.equals("coach")){
                        check(a.length==2&&a[1].matches("0?[1-8]"),"/h380 coach 1 至 8");
                        coach=Integer.parseInt(a[1]);
                    }
                    var pos=coach==0?train.seatPose(high,train.seatS(high)):
                        Service.coachPose(train.route,coach,train.nose()-(train.reverse()?0:204)+Service.coachOffset(coach));
                    check(Math.hypot(Math.hypot(x-pos.x(),z-pos.z()),y-pos.y())<=56,"请靠近目标车厢 56 米内，位置约在 "+Math.round(pos.x())+" "+Math.round(pos.y())+" "+Math.round(pos.z()));
                    check(world.method_37116(class_1923.method_8331(((int)Math.floor(pos.x()))>>4,((int)Math.floor(pos.z()))>>4)),"驾驶室所在区块尚未就绪");
                    check(Link.send(player,routeData),"乘车需安装同版本客户端模组");
                    Seat next=new Seat(world,player,high,pos);
                    check(world.method_8649(next),"座位创建失败");
                    player.field_13987.method_14363(x,y,z,(float)pos.yaw(),(float)pos.pitch());
                    if(!player.method_5873(next,true)){next.method_31472();throw new IllegalArgumentException("上车失败");}
                    train.coach(coach);seat=next;seat.moveTo(train);
                    say(src,"已入座 · 绿灯时用 /h380 leave 下车，/h380 exit 回地面");
                }
                case "leave"->{check(train.dwell()==0||Stations.boarding(train.dwell()),"请等车门开好，绿灯亮起后再下车");check(seat!=null && seat.rider==player,"你不在驾驶位");unseat();say(src,"已下车");}
                case "prepare"->{
                    check(!train.enabled()&&seat==null,"请先暂停列车并离座");
                    check(prep==null||!prep.active(),"线路正在准备，status 可查进度");
                    prep=new Preparation(train.route,manager(3,1));
                    say(src,"开始逐段加载沿线地形。会生成新区块并增加存档体积。cancel 停止预生成。");
                }
                case "cancel"->{cancelPrep();say(src,"已释放预生成占用。");}
                case "go"->{cancelPrep();train.run(true);dirty=true;say(src,status());}
                case "pause"->{train.run(false);dirty=true;say(src,status());}
                case "status"->say(src,status()+"  ·  活跃预取票 "+corridor.count()+preparation());
                case "clear"->{
                    for(var p:world.method_18456())if(!p.method_7337()&&!p.method_7325())
                        check(!Platform.standing(p)&& (seat==null||p!=seat.rider),"有生存乘客，请先离开站台和列车");
                    cancelPrep();unseat();Platform.sync(false,null,false,0);
                    for(var p:synced)Link.send(p,new byte[]{Protocol.CLEAR});
                    synced.clear();train=null;routeData=null;dirty=true;save();
                    say(src,"已移除演示列车和线路。");
                }
                default->throw new IllegalArgumentException("输入 /h380 help");
            }
            return 1;
        }catch(IllegalArgumentException ex){src.method_9213(class_2561.method_43470("Harmony 380 · "+ex.getMessage()));return 0;}
    }
}
