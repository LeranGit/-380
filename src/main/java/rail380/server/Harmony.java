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
    private Fleet fleet;
    private int visible,readyMask;
    private final String[] reasons=new String[Circuit.TRAINS];
    private boolean dual(){return fleet!=null||mate!=null;}
    private rail380.geometry.Route axis(){return fleet!=null?fleet.route.axis:train.route;}
    private String name(int st){return fleet!=null?fleet.route.name(st):Stations.name(st);}
    private int tickets(){int n=trips.size();for(int i=0;i<count();i++)n+=heads[i].count()+corridors[i].count();return n;}
    private void circuit(Fleet f,boolean terrain){
        fleet=f;train=f.train(0);mate=null;visible=readyMask=0;holdReason="";
        Arrays.fill(reasons,"");
        site=terrain?new Construction(world,f.route):null;
        booking.mapCircuit(f.route);crew.open(f);
        routeData=Fleet.map(f.route,++revision);
        synced.clear();windows.clear();sync();
    }
    private Circuit survey(Line line){
        // Query the biome generator, never loading 23 remote station chunks.
        var chunks=world.method_14178();var gen=chunks.method_12129();
        var noise=chunks.method_41248().method_42371();
        var axis=line.route();byte[] terrain=new byte[Circuit.STOPS];
        for(int i=0;i<terrain.length;i++){
            var pt=axis.at(Circuit.center(i));
            int[] votes=new int[4];
            for(int[] offset:new int[][]{{0,0},{64,0},{-64,0},{0,64},{0,-64}}){
                int x=(int)Math.floor(pt.x()+offset[0]),z=(int)Math.floor(pt.z()+offset[1]);
                var biome=gen.method_12098().method_38109(x>>2,(int)pt.y()>>2,z>>2,noise);
                String id=biome.method_40230().map(k->k.method_29177().toString()).orElse("");
                int type=id.matches(".*(ocean|river|swamp|beach|shore|marsh).*")?2:
                    id.matches(".*(peak|mountain|hill|slope|plateau|badlands|windswept|grove|crag).*")?1:
                    id.matches(".*(forest|taiga|jungle|cherry|wood|bamboo).*")?3:0;
                votes[type]+=offset[0]==0&&offset[1]==0?3:1;
            }
            for(byte k=1;k<4;k++)if(votes[k]>votes[terrain[i]])terrain[i]=k;
        }
        // This salt randomises dispatch decks; do not expose the world seed.
        return new Circuit(line,java.util.concurrent.ThreadLocalRandom.current().nextLong(),terrain);
    }
    private final Ride[] seats=new Ride[Circuit.TRAINS];
    // A detached mount is not a second ticket. Retain its live, paid journey
    // only until its destination, cancellation or the end of this session.
    private record ReturnRide(class_3222 player,boolean highEnd,int car,double walk,double side,int seat,boolean nativeFloor,boolean threshold){}
    private final ReturnRide[] away=new ReturnRide[Circuit.TRAINS];
    private final long[] requested=new long[Circuit.TRAINS];
    private final Map<UUID,Integer> lastStop=new HashMap<>();
    private int awayLane(class_3222 p){
        for(int i=0;i<count();i++)if(away[i]!=null&&away[i].player()==p)return i;
        return -1;
    }
    private final Corridor[] corridors=new Corridor[Circuit.TRAINS];
    private final LeadChunks[] heads=new LeadChunks[Circuit.TRAINS];
    private void releaseHeads(){for(var head:heads)if(head!=null)head.clear();}
    private int count(){return fleet!=null?Circuit.TRAINS:mate==null?1:2;}
    private Service vehicle(int lane){return fleet!=null?fleet.train(lane):lane==0?train:mate;}
    private int rider(class_3222 p){
        for(int i=0;i<count();i++)if(seats[i]!=null&&seats[i].rider==p)return i;
        return -1;
    }
    private void run(boolean value){if(!value)releaseHeads();if(fleet!=null){fleet.running(value);dirty=true;return;}train.run(value);if(mate!=null)mate.run(value);dirty=true;}
    private void sync(){
        if(fleet!=null){
            Platform.syncFleet(false,fleet.route,(station,lane)->{
                int i=fleet.calling(station,lane);
                return i<0||(visible&(1<<i))==0?0:fleet.train(i).dwell();
            });
            TrainCollision.fleet(fleet,visible);return;
        }
        Platform.sync(false,train.route,mate==null?null:mate.route,train.reverse(),Stations.doors(train.dwell(),train.route.shuttle),train.second());
        TrainCollision.server(train,mate);
    }
    private final Booking booking=new Booking();
    private final StationCrew crew=new StationCrew(booking);
    private final Lifts lifts=new Lifts();
    private static final Set<String> PUBLIC=Set.of("hall","plaza","platform","exit","coach","board","sit","stand","back","tray","water","leave","status","help","12306","buy","ticket","lift","story","loop","guide","abandon","room","rinse");
    private Construction site;
    private final Map<class_3222,byte[]> windows=new IdentityHashMap<>();
    private void startWork(class_3222 p){
        if(fleet==null){
            site=new Construction(world,train.line);site.around(p,0);
        }else{
            site=new Construction(world,fleet.route);
            site.loop.beginTick();site.loop.around(p.method_23317(),p.method_23321(),0);
        }
        dirty=true;
    }
    private String holdReason="等待前方区块";
    private String terrainStatus(){return site==null?"地形施工未启用":"地形施工已启用 · "+site.works.status()+" · 村屋原墙 "+(site.village?"按截面开路("+site.shellCount+" 格)":"保护");}
    private Preparation prep;
    private void cancelPrep(){if(prep!=null){prep.cancel();prep=null;}}
    private int revision;
    private long sequence;
    private Path file;
    private byte[] routeData;
    private boolean dirty;

    // A single Fabric mod instance survives a single-player world change.
    // The level identity and the live construction switch are checked on every call.
    private static Harmony active;
    static boolean travelling(class_3222 p){
        Harmony a=active;return a!=null&&a.rider(p)>=0;
    }
    public static void passengerTeleport(class_3222 p){
        var state=active;if(state!=null&&p!=null){
            state.booking.movedByServer(p);
            state.lifts.moved(p);
            int at=state.rider(p);if(at>=0)state.seats[at].movedExternally();
        }
    }
    public static double liftY(class_3222 p,double vanillaY,boolean positional){
        Harmony h=active;
        return h==null||h.world!=p.method_51469()?vanillaY:h.lifts.playerY(p,vanillaY,positional);
    }
    public static boolean stationBoundary(class_1922 view,class_2338 from,class_2338 to){
        Harmony current=active;
        if(current==null||current.world!=view||current.site==null||current.site.loop==null)return false;
        return current.site.loop.exteriorFlow(from.method_10263(),from.method_10264(),from.method_10260(),
                to.method_10263(),to.method_10264(),to.method_10260());
    }

    @Override public void onInitialize(){
        active=this;
        Link.install();
        LiftLink.install();
        DeckLink.install((p,k)->{
            int n=rider(p);
            if(n>=0&&p.method_51469()==world&&seats[n].valid(world))seats[n].input(k,sequence);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(this::start);
        ServerLifecycleEvents.BEFORE_SAVE.register((server,flush,force)->save());
        ServerLifecycleEvents.SERVER_STOPPING.register(server->{crew.clear();clearTrips();cancelPrep();releaseHeads();lifts.reset(world);for(int i=0;i<count();i++)unseat(i,true);save();booking.map(null);synced.clear();windows.clear();Platform.sync(false,null,false,0);TrainCollision.server(null,null);world=null;train=mate=null;site=null;fleet=null;});
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        CommandRegistrationCallback.EVENT.register((dispatcher,access,environment)->{
            var base=LiteralArgumentBuilder.<class_2168>literal("h380")
                .executes(ctx->command(ctx.getSource(),"help"));
            for(String verb:List.of("terrain","demo","classic","curve","real","point","undo","reset","build","hall","plaza","platform","exit","coach","board","sit","stand","back","tray","water","leave","go","pause","status","clear","prepare","cancel","help","12306","buy","ticket","lift","story","loop","guide","goto","abandon","room","rinse")){
                var sub=LiteralArgumentBuilder.<class_2168>literal(verb).executes(ctx->command(ctx.getSource(),verb));
                if(!PUBLIC.contains(verb))sub.requires(source->source.method_9259(2));
                if(List.of("terrain","demo","classic","curve","real","build","point","coach","buy","platform","sit","story","loop","guide","goto","abandon","lift").contains(verb)){
                    sub.then(RequiredArgumentBuilder.<class_2168,String>argument("options",StringArgumentType.greedyString())
                        .executes(ctx->command(ctx.getSource(),verb+" "+ctx.getArgument("options",String.class))));
                }
                base.then(sub);
            }
            dispatcher.register(base);
        });
    }
    private void start(MinecraftServer server){
        site=null;fleet=null;Arrays.fill(away,null);Arrays.fill(requested,0);synced.clear();windows.clear();lastStop.clear();draft.clear();dirty=false;train=mate=null;Arrays.fill(seats,null);sequence=0;
        world=server.method_30002();
        file=server.method_27050(class_5218.field_24188).resolve("data").resolve("harmony380.bin");
        for(int i=0;i<heads.length;i++){
            corridors[i]=new Corridor(manager(1,100+i));
            heads[i]=new LeadChunks(manager(LeadChunks.RADIUS,3+i));
        }
        load();
    }
    private Corridor.Chunks manager(int radius,int key){
        return new Corridor.Chunks(){
            public boolean ready(int x,int z){return world.method_37116(class_1923.method_8331(x,z));}
            public void acquire(int x,int z){world.method_14178().method_17297(TICKET,new class_1923(x,z),radius,key);}
            public void release(int x,int z){world.method_14178().method_17300(TICKET,new class_1923(x,z),radius,key);}
        };
    }
    /** A target is a public, landside entrance, not a platform. One finite
     * ticket per operator. Never ask getBlockState to load a missing chunk. */
    private record Transfer(class_3222 p,int station,Point target,int cx,int cz,long deadline,Corridor.Chunks loader){
        void release(){loader.release(cx,cz);}
        void tell(String message){p.method_7353(class_2561.method_43470(message),false);}
    }
    private final Map<UUID,Transfer> trips=new HashMap<>();
    private int nextTrip=200;
    private void clearTrips(){trips.values().forEach(Transfer::release);trips.clear();}
    private void requestVisit(class_3222 p,int st){
        var a=fleet.route.site(st);double r=Math.toRadians(a.yaw()),c=Math.cos(r),s=Math.sin(r);
        var mark=Circuit.main(st)?new LocalStation.Point(76,1.11,0):fleet.route.layout(st).anchor(LocalStation.Spot.ENTRY);
        var to=new Point(a.x()+c*mark.x()-s*mark.z(),a.y()+mark.y()+.002,a.z()+s*mark.x()+c*mark.z());
        int x=(int)Math.floor(to.x())>>4,z=(int)Math.floor(to.z())>>4;
        var old=trips.remove(p.method_5667());if(old!=null)old.release();
        var manager=manager(2,nextTrip++);
        manager.acquire(x,z);
        trips.put(p.method_5667(),new Transfer(p,st,to,x,z,sequence+300,manager));
    }
    private void visits(List<class_3222> players){
        for(var it=trips.values().iterator();it.hasNext();){
            var t=it.next();var p=t.p();var a=t.target();
            if(!players.contains(p)||p.method_51469()!=world||p.method_5854()!=null||awayLane(p)>=0
                    ||!p.method_5805()||p.method_7325()||!p.method_7337()||!p.method_5671().method_9259(2)||lifts.riding(p)){
                t.release();it.remove();continue;
            }
            if(sequence>=t.deadline()){
                t.tell(name(t.station())+" · 入口区块未就绪或净空不足，未传送");
                t.release();it.remove();continue;
            }
            if(!t.loader().ready(t.cx(),t.cz()))continue;
            if(site!=null)site.loop.around(a.x(),a.z(),0);
            if(!Platform.passable(world,a.x(),a.y(),a.z()))continue;
            var base=fleet.route.site(t.station());
            p.field_6017=0;p.method_14251(world,a.x(),a.y(),a.z(),(float)base.yaw()+90,0);
            booking.release(p);lastStop.put(p.method_5667(),t.station());
            t.tell(name(t.station())+" · 公共入口，/h380 12306 购票后从安检门入站");
            t.release();it.remove();
        }
    }
    private void load(){
        if(Files.isRegularFile(file))try{
            if(Files.size(file)>4096)throw new IOException("Oversized line save");
            var bytes=Files.readAllBytes(file);
            if(Fleet.saved(bytes)){circuit(Fleet.restore(bytes),Fleet.earth(bytes));return;}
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
                Files.write(tmp,fleet!=null?fleet.save(site!=null):Protocol.save(train,site!=null));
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
        synced.clear();windows.clear();
    }
    private void detach(int lane){
        Ride old=seats[lane];
        var p=old.rider;var t=vehicle(lane);
        // The movable bridge is outside the permanent saloon footprint.
        // If a player explicitly requests recovery after leaving the game
        // world at this seam, restore INSIDE its vestibule, never outside
        // a closed door. Don't weaken placePose() for other coordinates.
        boolean atDoor=t.walking()&&Service.atPortal(t.coach(),t.along())&&t.side()>1.26;
        double safe=atDoor?0:t.side();
        away[lane]=new ReturnRide(p,old.highEnd,t.coach(),t.walking()?t.along():-1,safe,t.seat(),old.advanced(),atDoor);
        requested[lane]=0;
        // A real teleport must leave the player where they chose to go. For a
        // nearby vanilla dismount keep the existing safe landing behaviour.
        if(p.method_51469()==world&&old.nearOrigin())old.close(world,t.atStop(),t,lane);
        else old.discard();
        seats[lane]=null;t.coach(0);corridors[lane].clear();
        p.method_7353(class_2561.method_43470("已离开列车 · 到达目的站前输入 /h380 back 回到原车厢，/h380 leave 结束行程"),false);
    }
    private void cancelReturn(int lane,String reason){
        var ride=away[lane];requested[lane]=0;
        corridors[lane].clear();vehicle(lane).coach(0);
        if(ride!=null)ride.player().method_7353(class_2561.method_43470(reason),false);
    }
    private boolean tryReturn(int lane){
        ReturnRide ride=away[lane];
        if(ride==null||requested[lane]==0)return false;
        var t=vehicle(lane);var p=ride.player();
        if(sequence>requested[lane]||p.method_5854()!=null||lifts.riding(p)){
            cancelReturn(lane,"返回列车未完成，原行程仍保留，可重新输入 /h380 back");return false;
        }
        if(!corridors[lane].update(t,ride.highEnd()))return false;
        if(fleet!=null){
            if(site!=null&&(readyMask&(1<<lane))==0)return false;
        }else if(site!=null&&!site.clearAhead(lane,t,ride.highEnd()))return false;
        var pos=t.seatPose(ride.highEnd(),t.seatS(ride.highEnd()));
        if(!Link.send(p,routeData))return false;
        boolean nativeFloor=ride.nativeFloor()&&DeckLink.compatible(p);
        boolean standing=nativeFloor&&t.walking();
        double height=standing?Service.sole(t.side()):1.112;
        // A seat intersects our external furniture mesh by design. Check
        // world shapes/fluids only here; restorePlace vetted the interior.
        double foot=standing?height:Service.eyeAt(t.side())-1.62;
        if(!Platform.worldClear(world,pos.x(),pos.y()+foot,pos.z()))return false;
        var next=standing?null:new Seat(world,p,ride.highEnd(),pos);
        if(next!=null&&!world.method_8649(next)){next.method_31472();return false;}
        double x=p.method_23317(),y=p.method_23318(),z=p.method_23321();
        var from=p.method_51469();
        p.field_6017=0;
        p.method_14251(world,pos.x(),pos.y()+height,pos.z(),p.method_36454(),p.method_36455());
        if(next!=null&&!p.method_5873(next,true)){
            next.method_31472();
            if(from instanceof class_3218 level)p.method_14251(level,x,y,z,p.method_36454(),p.method_36455());
            cancelReturn(lane,"车厢正在加载，请稍后输入 /h380 back");return false;
        }
        seats[lane]=standing?new Ride(p,ride.highEnd()):new Ride(next,nativeFloor);
        away[lane]=null;requested[lane]=0;
        seats[lane].moveTo(t);
        p.method_7353(class_2561.method_43470("已返回 "+t.coach()+" 车"+(ride.threshold()?" · 原车门内侧":t.walking()?" · 原站立位置":" · "+Seating.label(t.coach(),t.seat()))),false);
        return true;
    }
    private void unseat(){for(int i=0;i<2;i++)unseat(i);}
    private void unseat(int lane){unseat(lane,false);}
    private void unseat(int lane,boolean interrupted){
        Ride seat=seats[lane];Service t=vehicle(lane);
        if(away[lane]!=null){
            booking.disembark(away[lane].player(),interrupted);away[lane]=null;requested[lane]=0;
            t.coach(0);
        }
        if(seat!=null){
            booking.disembark(seat.rider,interrupted);
            seat.close(world,t.atStop(),t,lane);seats[lane]=null;t.coach(0);
        }
        if(corridors[lane]!=null)corridors[lane].clear();
    }
    private String travel(int lane){
        if(fleet!=null){
            var s=vehicle(lane);var m=s.motion();
            return Circuit.number(lane)+" · CRH380"+s.line.variant()+" · "+(m.waiting()>0?name(m.station())+"站":"下一站 "+name(m.station()));
        }
        if(mate==null)return Stations.display(train.dwell(),train.reverse());
        int stop=train.station(lane);
        boolean back=train.leavingReverse()^(lane==1);
        return "C38"+(lane==0?"01":"02")+" · "+(train.dwell()>0?Stations.name(stop)+"站":"下一站 "+Stations.name(stop))
            +" · 开往"+Stations.name(back?0:2);
    }
    private void tick(MinecraftServer server){
        if(train==null||world==null)return;
        sequence++;
        if(site!=null){if(fleet==null)site.works.beginTick();else site.loop.beginTick();}
        if(prep!=null && prep.active())prep.step(site==null?null:site.works);
        var players=server.method_3760().method_14571();
        boolean changed=false;
        for(int i=0;i<count();i++){
            Ride seat=seats[i];
            if(seat!=null && (!seat.valid(world)||!players.contains(seat.rider))){
                if(dual()&&vehicle(i).coach()>0&&seat.rider.method_5805()&&!seat.rider.method_7325()&&players.contains(seat.rider))detach(i);
                else unseat(i,true);
                changed=true;
            }
            if(away[i]!=null){
                var p=away[i].player();
                if(!players.contains(p)||!p.method_5805()||p.method_7325())unseat(i,true);
                else changed|=tryReturn(i);
            }
        }
        if(!trips.isEmpty())visits(players);
        if(fleet!=null&&sequence%20==1)crew.tick(world,fleet,players);
        lifts.tick(world,axis(),booking);
        if(sequence%400==0){
            booking.trim(players);
            lastStop.keySet().removeIf(id->players.stream().noneMatch(p->p.method_5667().equals(id)));
        }
        for(class_3222 p:players)if(p.method_51469()==world && !lifts.riding(p) && p.method_5854()==null&&rider(p)<0){
            if(dual()&&(sequence%10==1||!lastStop.containsKey(p.method_5667()))){
                int st=booking.station(p);
                var at=fleet==null?Stations.site(train.route,st):fleet.route.site(st);
                if(Math.hypot(p.method_23317()-at.x(),p.method_23321()-at.z())<(fleet!=null&&!Circuit.main(st)?StationAccess.RECALL:224))lastStop.put(p.method_5667(),st);
            }
            booking.tick(p,world,sequence,train);
            Escalators.tick(p,world,axis());
        }
        // One bounded step in the train frame per tick, not per packet.
        for(int i=0;i<count();i++){
            var t=vehicle(i);
            if(seats[i]!=null){
                var p=seats[i].rider;
                double forward=seats[i].forward(sequence),sideways=seats[i].side(sequence);
                if(seats[i].stalled()){forward=sideways=0;}
                if(seats[i].act(world,t,sequence))changed=true;
                else if(t.exits(forward,sideways,p.method_36454())){
                    if(Platform.stepOff(seats[i],world,t)){
                        int at=t.motion()!=null?t.motion().station():t.route.shuttle?t.station(i):t.reverse()?0:2;
                        if(booking.reached(p,at,t.motion()==null?-1:t.motion().to()))crew.arrived(p,at);
                        booking.alighted(p,t);lastStop.put(p.method_5667(),at);booking.disembark(p,false);seats[i]=null;t.coach(0);
                        corridors[i].clear();changed=true;
                    }else if(sequence%20==0)p.method_7353(class_2561.method_43470("门外暂时没有安全落脚处，请换个门或输入 /h380 leave"),true);
                }else if(!seats[i].advanced()||seats[i].floor())changed|=t.walk(forward,sideways,p.method_36454(),seats[i].path(world));
            }
            int beams=0;
            for(var p:players)if(p.method_51469()==world && !p.method_7325() && p.method_5854()==null&&rider(p)<0)
                beams|=TrainCollision.sensors(i,p.method_23317(),p.method_23318(),p.method_23321());
            changed|=t.passage().tickPassenger(t,beams);
            changed|=t.tickTable();
        }
        var before=train.state();
        if(fleet!=null){
            changed|=dispatch(players);
        }else{
        // Both reservations advance even if one is currently waiting.
        boolean ready=true;
        holdReason="";
        for(int i=0;i<count();i++)if(seats[i]!=null&&(seats[i].stalled()||!corridors[i].update(vehicle(i),seats[i].highEnd))){
            ready=false;holdReason="C380"+(i+1)+(seats[i].stalled()?" 客室有实体阻挡":" 等待乘客所在区块加载");
        }
        if(site!=null){
            boolean clear=true;
            // Test both physical noses independently of which coach (if any)
            // is occupied. The two routes have opposite chainage axes.
            if(train.enabled()){
                for(int i=0;i<count();i++)heads[i].update(vehicle(i));
                for(int i=0;i<count();i++)clear&=site.survey(i,vehicle(i),true);
            }
            for(int i=0;i<count();i++)if(seats[i]!=null)
                clear&=site.clearAhead(i,vehicle(i),seats[i].highEnd);
            if(!clear)holdReason=site.works.holdReason();
            ready&=clear;
            if(train.enabled())for(int i=0;i<count();i++)site.survey(i,vehicle(i),false);
            // Rotate which observer gets the first slice of the shared construction budget.
            for(int j=0;j<players.size();j++){
                var p=players.get((int)((sequence+j)%players.size()));
                if(p.method_51469()!=world)continue;
                int lane=rider(p);
                int dir=lane<0?0:(vehicle(lane).reverse()^(lane==1)?-1:1);
                site.around(p,dir);
                if(lane>=0 && !ready && train.enabled() && train.dwell()==0 && sequence%60==1)
                    p.method_7353(class_2561.method_43470("双车同步等候 · "+holdReason),false);
            }
        }
        if(ready&&train.enabled()&&train.dwell()==0)for(var p:players){
            if(p.method_51469()!=world||p.method_7325()||p.method_5854()!=null||lifts.riding(p)||rider(p)>=0)continue;
            int lane=TrainCollision.blockingLane(p.method_5829(),train,mate);
            if(lane>=0){
                ready=false;
                holdReason=(mate==null?"":"C380"+(lane+1)+" ")+"等待玩家离开通行范围";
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
            if((seats[i]!=null||away[i]!=null) && train.dwell()==train.stopTime()-54){
                var p=seats[i]!=null?seats[i].rider:away[i].player();
                lastStop.put(p.method_5667(),here);
                if(booking.reached(p,here,-1)){
                    if(away[i]!=null){unseat(i,true);changed=true;}
                    p.method_7353(class_2561.method_43470("已到 "+(mate==null?Stations.name(here==2):Stations.name(here))+" · 绿灯时下车，客票在出闸机核销"),false);
                }
            }
        }
        if(Stations.boarding(Stations.doors(train.dwell(),train.route.shuttle)) && (prep==null||!prep.active()))
            for(class_3222 p:players)if(p.method_51469()==world){
                int n=Platform.entrance(p),lane=booking.lane(p);
                if(n>0 && lane>=0 && seats[lane]==null && away[lane]==null && Booking.checkedIn(p)
                    && booking.admit(p,vehicle(lane),lane,sequence) && walkAboard(p,lane,n))changed=true;
            }
        }
        if(train.enabled())dirty=true;
        for(int i=0;i<count();i++)if(seats[i]!=null) {
            var t=vehicle(i);
            seats[i].moveTo(t);changed|=seats[i].floor();
            String hint=seats[i].water.hint(sequence,t.walking()?t.along():-1);
            if(hint==null&&t.state()!=Service.State.BUFFERING)hint=seats[i].destination(t);
            if(hint!=null){
                if(sequence%4==0)seats[i].rider.method_7353(class_2561.method_43470(hint),true);
            }else if(sequence%10==0)seats[i].rider.method_7353(class_2561.method_43470(
                    (t.coach()==0?"驾驶室":t.coach()+(t.walking()?" 车 · V 选座":" 车 "+Seating.label(t.coach(),t.seat())+" · V 换座"))+" · "+travel(i)+(t.state()==Service.State.BUFFERING?" · "+(fleet==null?holdReason:reasons[i]):"")+
                    (t.state()==Service.State.BUFFERING?"":t.dwell()>0?"  "+(((fleet==null?t.dwell():t.motion().waiting())+19)/20)+"s":String.format(Locale.ROOT,"  %.1f km/h  余 %.0f m",t.speed(),t.remaining()))),true);
        }
        boolean doors=train.enabled() && train.dwell()>0 && (train.dwell()>=train.stopTime()-42||train.dwell()<=62);
        if(sequence%4!=0 && !doors && !changed && before==train.state())return;
        synced.removeIf(p->!players.contains(p));
        windows.keySet().retainAll(synced);
        for(class_3222 p:players){
            if(p.method_51469()!=world){
                windows.remove(p);
                if(synced.remove(p))Link.send(p,new byte[]{Protocol.CLEAR});
                continue;
            }
            if(!synced.contains(p)){
                if(!Link.send(p,routeData))continue;
                synced.add(p);
                windows.remove(p);
            }
            if(site!=null||windows.containsKey(p)){
                var works=site==null?null:site.works;
                int s=works==null?0:works.chainage(p.method_23317(),p.method_23321());
                var next=TrackWindow.packet(revision,works,s,site==null?null:site.loop,
                        p.method_23317(),p.method_23321());
                if(!Arrays.equals(next,windows.get(p))){
                    if(!Link.send(p,next)){synced.remove(p);continue;}
                    if(works==null)windows.remove(p);else windows.put(p,next);
                }
            }
            int lane=rider(p);
            Ride seat=lane>=0?seats[lane]:null;
            if(fleet!=null){
                int focus=lane>=0?lane:nearest(p);
                if(!Link.send(p,fleet.packet(revision,sequence,focus,seat==null?0:seat.id(),seat!=null&&seat.highEnd,visible)))synced.remove(p);
                continue;
            }
            int index=Math.max(lane,0);
            var frame=vehicle(index).sample(revision,sequence,seat==null?0:seat.id(),seat!=null&&seat.highEnd).atLane(index);
            if(!Link.send(p,Protocol.state(frame,train.passage(),mate==null?null:mate.passage(),
                    train.tableCode(),mate==null?0:mate.tableCode())))synced.remove(p);
        }
    }
    private int nearest(class_3222 p){
        int mounted=rider(p);
        if(mounted>=0)return mounted;
        int index=0;double best=Double.POSITIVE_INFINITY;
        for(int i=0;i<Circuit.TRAINS;i++){
            var t=fleet.train(i);var center=t.route.at(t.nose()+102);
            double d=Math.hypot(p.method_23317()-center.x(),p.method_23321()-center.z());
            if(d<best){index=i;best=d;}
        }
        return index;
    }

    /** Far trains keep a small timetable state only. Active vehicles get
     * rolling reservations and independent emergency interlocks; restricting
     * one train never forces a stopped train on the other platform. */
    private boolean dispatch(List<class_3222> players){
        int wanted=0,obstacles=0,occupied=0,previous=visible;
        boolean changed=false;
        Arrays.fill(reasons,"");
        for(int i=0;i<Circuit.TRAINS;i++){
            int bit=1<<i;
            var t=vehicle(i);
            if(seats[i]!=null||requested[i]>0){
                occupied|=bit;wanted|=bit;
                if(seats[i]!=null&&seats[i].stalled()){
                    obstacles|=bit;reasons[i]=Circuit.number(i)+" 客室有实体阻挡";
                }else if(seats[i]!=null&&!corridors[i].update(t,seats[i].highEnd)){
                    obstacles|=bit;reasons[i]=Circuit.number(i)+" 等待乘客所在区块加载";
                }
            }else{
                var center=t.route.at(t.nose()+102);
                for(var p:players)if(p.method_51469()==world&&
                    Math.hypot(p.method_23317()-center.x(),p.method_23321()-center.z())<((previous&bit)!=0?736:640)){
                    wanted|=bit;break;
                }
            }
            if(site!=null&&(wanted&bit)!=0&&(fleet.running()||requested[i]>0))heads[i].update(t);
            else heads[i].clear();
        }
        readyMask=wanted;
        if(site!=null){
            for(int step=0;step<Circuit.TRAINS;step++){
                int i=(int)((sequence+step)%Circuit.TRAINS),bit=1<<i;
                if((wanted&bit)==0)continue;
                if(!site.loop.front(vehicle(i),i,(occupied&bit)!=0)){
                    reasons[i]=site.loop.reason();readyMask&=~bit;obstacles|=bit;
                }
            }
            for(int i=0;i<Circuit.TRAINS;i++)if((wanted&(1<<i))!=0&&fleet.running())site.loop.advance(vehicle(i),i);
            for(int j=0;j<players.size();j++){
                var p=players.get((int)((sequence+j)%players.size()));
                if(p.method_51469()!=world)continue;
                int n=rider(p),dir=n<0?0:Circuit.axisLane(vehicle(n).nose())==1?1:-1;
                site.loop.around(p.method_23317(),p.method_23321(),dir);
            }
        }
        visible=(previous&wanted)|readyMask;
        // If the player is on a platform when the train first enters range,
        // use its real updated stock profile even on the materialisation tick.
        if(previous!=visible)TrainCollision.fleet(fleet,visible);
        if(fleet.running())for(var p:players){
            if(p.method_51469()!=world||p.method_7325()||p.method_5854()!=null||lifts.riding(p))continue;
            for(int i=0;i<Circuit.TRAINS;i++)if(rider(p)!=i&&(visible&(1<<i))!=0&&TrainCollision.blocks(i,p.method_5829(),vehicle(i))){
                obstacles|=1<<i;reasons[i]=Circuit.number(i)+" 等待玩家离开通行范围";
                if(sequence%40==1)p.method_7353(class_2561.method_43470("列车正在等待，请离开列车通行范围"),false);
            }
        }
        fleet.tick(obstacles);
        sync();
        holdReason="";
        for(int i=0;i<Circuit.TRAINS;i++){
            var t=vehicle(i);var m=t.motion();
            if(fleet.held(i)){
                if(fleet.headway(i))reasons[i]=Circuit.number(i)+" 本站发车间隔未到";
                else if(fleet.following(i)&&reasons[i].isEmpty())reasons[i]=Circuit.number(i)+" 与前车距离不足 · "+(int)fleet.gap(i)+" m";
                else if(reasons[i].isEmpty())reasons[i]=Circuit.number(i)+" 等待通行信号";
                if(holdReason.isEmpty())holdReason=reasons[i];
            }
            if(t.dwell()==0)continue;
            if(t.dwell()>=258||t.dwell()<=62)changed|=(visible&(1<<i))!=0;
            if((seats[i]!=null||away[i]!=null)&&m.waiting()>0&&t.atStop()){
                var p=seats[i]!=null?seats[i].rider:away[i].player();
                if(booking.reached(p,m.station(),m.to())){
                    lastStop.put(p.method_5667(),m.station());
                    if(seats[i]!=null)crew.arrived(p,m.station());
                    if(away[i]!=null){unseat(i,true);changed=true;}
                    p.method_7353(class_2561.method_43470("已到 "+name(m.station())+" · 绿灯时下车，车票在绿色出站闸核销。"),false);
                }
            }
            if(!fleet.running()||fleet.held(i))continue;
            if(t.dwell()==51&&(visible&(1<<i))!=0){
                var at=fleet.route.site(m.station());
                for(var p:players)if(p.method_51469()==world&&Math.hypot(p.method_23317()-at.x(),p.method_23321()-at.z())<113
                        &&Math.abs(p.method_23318()-at.y())<7)Link.send(p,new byte[]{Passenger.FLASH,Passenger.CLOSING});
            }
        }
        booking.tickCalls();
        if(prep==null||!prep.active())for(var p:players){
            if(p.method_51469()!=world||p.method_5854()!=null||p.method_7325()||rider(p)>=0)continue;
            int car=Platform.entrance(p),lane=booking.lane(p);
            if(lane<0||car<=0)continue;
            int i=fleet.calling(booking.station(p),lane);
            if(!Booking.checkedIn(p)){
                if(sequence%18==0)p.method_7353(class_2561.method_43470(Booking.passed(p)?"请通过检票闸，安检不代替检票":Booking.paid(p)?"请持本站车票经安检和检票后上车":"请先购票过检"),true);
                continue;
            }
            if(i>=0&&seats[i]==null&&away[i]==null&&booking.admit(p,vehicle(i),lane,sequence)
                    &&walkAboard(p,i,car))changed=true;
        }
        return changed||previous!=visible;
    }
    /** Public boarding never goes through /coach or a position packet.
     * New clients keep their own feet; only an old client lacking the
     * floor channel requires the 0.9.8 compatibility mount. */
    private boolean walkAboard(class_3222 p,int lane,int car){
        var t=vehicle(lane);
        if(rider(p)>=0||seats[lane]!=null||away[lane]!=null||p.method_5854()!=null||p.method_31549().field_7479)return false;
        if(fleet!=null&&(visible&(1<<lane))==0)return false;
        double x=p.method_23317(),y=p.method_23318(),z=p.method_23321();
        if(!booking.approaching(p,booking.lane(p),sequence))return false;
        var entry=t.threshold(car,x,y,z);
        if(entry==null||!world.method_37116(class_1923.method_8331(((int)Math.floor(x))>>4,((int)Math.floor(z))>>4)))return false;
        if(!synced.contains(p)&&!Link.send(p,routeData))return false;
        var pos=new rail380.geometry.Route.Pose(x,y-entry.y(),z,p.method_36454(),p.method_36455(),0);
        Ride next;
        if(DeckLink.compatible(p))next=new Ride(p,!t.leavingReverse());
        else{
            var legacy=new Seat(world,p,!t.leavingReverse(),pos);
            if(!world.method_8649(legacy))return false;
            if(!p.method_5873(legacy,true)){legacy.method_31472();return false;}
            next=new Ride(legacy);
        }
        p.field_6212=p.field_6250=0;
        t.boardOnFoot(car,entry);
        seats[lane]=next;next.moveTo(t);
        booking.boarded(p);
        p.method_7353(class_2561.method_43470("已登车 · 向内走入车厢，空手右键座位坐下，空格起身 · 绿灯时原门可下"),true);
        return true;
    }
    private String preparation(){
        return prep==null?"":prep.failed()?"  ·  预生成超时":"  ·  线路准备 "+prep.percent()+"%";
    }
    private String status(){return status(null);}
    private String status(class_3222 viewer){
        if(fleet!=null){
            int focus=viewer==null?0:nearest(viewer);
            var t=vehicle(focus);
            // A halt on the opposite platform is not a fault in this train.
            String issue=fleet.held(focus)?" · "+reasons[focus]:"";
            return "逆时针环线 · 23 站 / 27 列 · 本站两站台交替 2 分钟一班 · "+(fleet.running()?"运行":"已暂停")+
                " · 活跃 "+Integer.bitCount(visible)+" 列 · "+travel(focus)+
                (fleet.held(focus)?" 暂缓":t.dwell()>0?" 停站 "+((t.motion().waiting()+19)/20)+" s":String.format(Locale.ROOT," %.1f km/h · 余 %.0f m",t.speed(),t.remaining()))+issue;
        }
        var label=switch(train.state()){
            case READY->"待发";case RUNNING->"运行";case DWELLING->"停站 "+((train.dwell()+19)/20)+"s";
            case PAUSED->"暂停";case BUFFERING->(mate==null?"":"双车同步等候 · ")+holdReason;
        };
        if(mate!=null)return travel(0)+"  /  "+travel(1)+"  ·  "+label+String.format(Locale.ROOT,"  %.1f km/h · 余 %.0f m",train.speed(),train.remaining());
        return Stations.display(train.dwell(),train.reverse())+"  "+String.format(Locale.ROOT,"CRH380%s  %s  %s  %.1f km/h  余 %.0f m  ×%d",
            train.line.variant(),train.reverse()?"B→A":"A→B",label,train.speed(),
            train.route.length()-Line.LENGTH-train.pilot().s(),train.line.compression());
    }
    private static void say(class_2168 src,String msg){src.method_9226(()->class_2561.method_43470(msg),false);}
    private static void check(boolean ok,String msg){if(!ok)throw new IllegalArgumentException(msg);}
    /** Information only: no teleportation, chunk tickets, fare or clock edits. */
    private void guide(class_2168 source,class_3222 player,String[] a){
        check(fleet!=null,"站苑导览适用于 demo 环线，旧三站线请用 /h380 12306");
        check(a.length<=2,"/h380 guide [all 或站号 1–23]");
        if(a.length==2&&a[1].equalsIgnoreCase("all")){
            for(int i=0;i<Circuit.STOPS;i+=6){
                var row=new java.util.StringJoiner("    ");
                for(int j=i;j<Math.min(i+6,Circuit.STOPS);j++)row.add((j+1)+" "+name(j));
                say(source,row.toString());
            }
            say(source,"/h380 guide 7 看第 7 站 · /h380 12306 购票 · 同站票可环游一周");
            return;
        }
        int aboard=rider(player);
        int st=aboard<0?booking.station(player):fleet.train(aboard).motion().station();
        if(a.length==2){
            check(a[1].matches("(?:[1-9]|1[0-9]|2[0-3])"),"站号为 1–23，输入 /h380 guide all 看全线");
            st=Integer.parseInt(a[1])-1;
        }
        var route=fleet.route;
        var pt=route.site(st);
        String label=PassengerInfo.station(route,st).en();
        say(source,String.format(Locale.ROOT,"§b%02d  %s站 §f%s · 站台中心 %.0f / %.0f / %.0f",st+1,name(st),label,
            pt.x(),pt.y()+1.11,pt.z()));
        if(Circuit.main(st)){
            say(source,"主站 · 进门后向两侧乘扶梯或主厅电梯上检票层。两站台另有至一层出站通道的下行电梯，空手右键按钮；走绿闸出站。");
        }else{
            var layout=route.layout(st);
            String terrain=switch(layout.terrain()){
                case WATER->"滨水";case HILLS->"山地";case FOREST->"林地";case PLAIN->"平畴";
            };
            say(source,"§6"+layout.design().title()+"§f · "+terrain+" · "+layout.design().description());
            if(layout.rooms().size()>=2)say(source,"候车厅 · "+layout.rooms().getFirst().use()+" 找许师傅，出站侧 · "+
                    layout.rooms().getLast().use()+" 找小桐。空手右键交谈，/h380 story 查小记。");
            say(source,"安检前购票。"+StationAccess.instructions(layout)+"/h380 plaza 回站前，/h380 hall 回大厅。");
        }
        for(int i=0;i<2;i++){
            int unit=fleet.next(st,i);
            int next=Circuit.station((Circuit.call(st,i)+1)%Circuit.CALLS);
            String via=next==st?"经 33.14 公里大弯回本站 "+(2-i)+" 站台 · /h380 loop":("下一站 "+name(next));
            String eta=!fleet.running()?"暂停":fleet.held(unit)?"暂缓":
                "计划 "+((fleet.eta(st,i)+19)/20)+" 秒后发车";
            say(source,(i+1)+" 站台 · "+via+" · "+Circuit.number(unit)+" "+eta);
        }
    }
    private int command(class_2168 src,String text){
        try{
            String[] a=text.strip().split("\\s+");
            String op=a[0];
            if(op.equals("help")){
                say(src,"/h380 demo A 逆时针环线 23 站 · classic A 旧三站线 · loop 两端回弯 · guide [all/站号] 站苑导览 · story 环线小记 · plaza 广场 · hall 安检前 · 12306 选到站 · ticket 查票 · exit 指路 · abandon 提前结束说明 · lift 电梯 · platform 1/2 · coach 4 · WASD 随视角走动 · V 选座 · 右键座位入座，空格只起身 · sit 05A · stand 起身 · back 返回原车厢或车站 · 玻璃瓶右键或 water 接水 · board · leave\n舒城东 — 桐城东 — 安庆西 · 两端大弯连通，本站两站台交替 2 分钟一班 · 创造管理员 goto 站号 到公共入口 · pause / go / prepare / cancel / clear / terrain on|off|status|village|protect（新环线和三站线自动开挖地形，清线不回填） · 单线 curve / real / point / undo / reset / build");return 1;
            }
            check(world!=null,"主世界尚未就绪");
            class_3222 player=src.method_44023();
            check(player!=null && (player.method_51469()==world||op.equals("back")&&awayLane(player)>=0) && !player.method_7325(),"请在主世界以非旁观玩家身份操作");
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
            if(Set.of("demo","classic","curve","real","build").contains(op)){
                check(train==null,"已有线路。确认移除时输入 /h380 clear");
                String variant=a.length>1?a[1].toUpperCase(Locale.ROOT):"A";
                check(a.length<=(op.equals("build")?4:2),"参数过多，输入 /h380 help");
                Line line=op.equals("build")?new Line(variant,a.length>2?Integer.parseInt(a[2]):350,a.length>3?Integer.parseInt(a[3]):1,draft)
                    :(op.equals("demo")||op.equals("classic"))?Line.shuttle(variant,x,op.equals("demo")?Math.clamp(y,-45,225):y,z,player.method_36454()):Line.demo(variant,x,y,z,player.method_36454(),op.equals("real"),op.equals("curve"));
                if(op.equals("demo")){
                    if(y< -45||y>225)say(src,"为地下通道和高层站房预留净空，环线轨面调整至 Y="+(int)line.points().getFirst().y()+"。");
                    var route=survey(line);
                    circuit(new Fleet(route),true);
                    site.loop.beginTick();site.loop.around(x,z,0);
                    dirty=true;save();
                    say(src,status(player)+" · 桐城东始发区 · /h380 loop 查两端回弯 · /h380 guide all 站苑导览 · /h380 hall 进站 · /h380 12306 选站或环游一周 · 将清理已加载范围内沿线地形，不回填，terrain off 可停工。");
                    return 1;
                }
                train=new Service(line);train.initialStop();map();
                if(line.shuttle()){
                    startWork(player);
                    say(src,"三站线已开始清树、开挖和铺轨，清线不会回填。/h380 terrain status 查进度，terrain off 停止施工。");
                }
                dirty=true;save();
                say(src,status()+"  ·  /h380 hall 到进站口  ·  /h380 12306 购票，通过安检后按票面站台候车");return 1;
            }
            check(train!=null,"请先用 /h380 demo A 建立演示线");
            boolean onboard=rider(player)>=0;
            if(lifts.riding(player))check(Set.of("status","ticket","clear").contains(op),"请等电梯到达");
            int detached=awayLane(player);
            if(detached>=0&&Set.of("buy","coach","board","12306").contains(op))
                throw new IllegalArgumentException("已有行程，输入 /h380 back 返回，或用 /h380 leave 结束");
            switch(op){
                case "goto"->{
                    check(fleet!=null,"指定站访问只适用于 23 站环线");
                    check(a.length==2&&a[1].matches("0?[1-9]|1[0-9]|2[0-3]"),"/h380 goto 1–23 · /h380 guide all 查站号");
                    check(!onboard&&detached<0&&player.method_5854()==null,"请先结束当前行程，或 /h380 back 返回原车");
                    int st=Integer.parseInt(a[1])-1;
                    requestVisit(player,st);say(src,"正在检查 "+name(st)+" 入口净空…");
                }
                case "story"->{
                    check(fleet!=null,"环线小记只在 23 站环线开放");
                    check(a.length==1||a.length==2&&a[1].equals("cancel"),"/h380 story [cancel]");
                    if(a.length==2){StationCrew.forget(player);say(src,"已放下环线小记，车票和行程不变");}
                    else say(src,crew.journal(player));
                }
                case "loop"->{
                    check(fleet!=null,"当前不是 23 站环线。/h380 classic 是旧三站线，另建测试世界运行 /h380 demo a 才有两端大弯。");
                    say(src,"§b逆时针闭环§f · 不是站内道岔。两股道延出站端，向两侧展开，经 33.14 公里回弯回到同站另一侧。");
                    for(int st:new int[]{0,Circuit.STOPS-1}){
                        int side=st==0?0:1;
                        var portal=fleet.route.path.at(Circuit.origin(Circuit.call(st,side)));
                        say(src,String.format(Locale.ROOT,"%s %d → %d 站台 · 弯口 %.0f / %.0f / %.0f · /h380 guide %d",
                            name(st),side+1,2-side,portal.x(),portal.y(),portal.z(),st+1));
                    }
                    say(src,"在端站买本站票，过检后选上面左侧站台。乘车经过大弯，中途不要下车。地形施工限已加载区段。");
                }
                case "guide"->{guide(src,player,a);}
                case "back"->{
                    check(dual(),"返回功能适用于环线和三站线");
                    check(!onboard&&player.method_5854()==null,"请先离开当前载具");
                    if(detached>=0){
                        var r=away[detached];
                        vehicle(detached).restorePlace(r.car(),r.walk(),r.side(),r.seat());
                        requested[detached]=sequence+600;
                        say(src,"正在加载原车厢，将自动返回 "+r.car()+" 车");
                    }else{
                        int origin=booking.returnStop(player);
                        check(origin>=0||!Booking.passed(player)||player.method_7337(),"原票仍在站内，请走出口闸；/h380 exit 查路线");
                        int st=origin>=0?origin:lastStop.getOrDefault(player.method_5667(),fleet==null?1:Circuit.MID);
                        check(Platform.terminal(player,world,false,st),"车站入口暂时受阻，请检查施工状态");
                        booking.returned(player);booking.release(player);
                        say(src,"已返回 "+name(st)+" 站进站大厅");
                    }
                }
                case "12306"->{
                    check(booking.available(),"当前线路未设客运站台，请在设站线路购票");
                    check(booking.show(player,train,onboard,false),"请使用同版本客户端模组");
                }
                case "ticket"->say(src,booking.ticket(player,onboard||detached>=0)+(detached>=0?" · /h380 back 返回列车":""));
                case "rinse"->{
                    check(fleet!=null&&!onboard&&detached<0&&player.method_5854()==null&&!player.method_7325()&&
                          player.method_6047().method_7960(),"站在洗手台前，空手右键水龙头");
                    int st=booking.station(player);
                    check(!Circuit.main(st),"本站没有此洗手装置");
                    var p=fleet.route.site(st);
                    var v=Passenger.local(p,x,y,z);
                    var look=player.method_5828(1);
                    double theta=Math.toRadians(p.yaw()),c=Math.cos(theta),r=Math.sin(theta);
                    var tap=Washrooms.pick(fleet.route.layout(st),v,player.method_23320()-p.y(),
                            c*look.field_1352+r*look.field_1350,look.field_1351,-r*look.field_1352+c*look.field_1350);
                    check(tap!=null,"请靠近洗手台真正的龙头并对准");
                    check(StationWater.rinse(world,player,p,tap,look),"请稍候，或移开挡住水龙头的方块");
                    say(src,"洗手台 · 已出水");
                }
                case "room"->{
                    check(fleet!=null&&!onboard&&detached<0&&player.method_5854()==null&&!player.method_7325()&&
                          player.method_6047().method_7960(),"站在展台前，空手看向仪器");
                    int st=booking.station(player);
                    check(!Circuit.main(st),"本站请看实体站牌与展厅");
                    var p=fleet.route.site(st);var v=Passenger.local(p,x,y,z);
                    var look=player.method_5828(1);
                    double theta=Math.toRadians(p.yaw()),c=Math.cos(theta),r=Math.sin(theta);
                    var hit=StationInteriors.pick(fleet.route.layout(st),v,player.method_23320()-p.y(),
                         c*look.field_1352+r*look.field_1350,look.field_1351,-r*look.field_1352+c*look.field_1350);
                    check(hit!=null,"距离、楼层或视线不符；请对准可用展台");
                    say(src,StationInteriors.response(hit,fleet,st));
                }
                case "abandon"->{
                    check(!onboard&&detached<0&&player.method_5854()==null,"先下车，再办理提前出站");
                    check(a.length==1||a.length==2&&a[1].equals("confirm"),"/h380 abandon [confirm]");
                    say(src,booking.prepareEnd(player,a.length==2));
                }
                case "buy"->{
                    check(booking.available(),"此线路没有平直站台，无法出售客票");
                    boolean gui=a.length>=2&&a[1].equals("gui");
                    int arg=gui?2:1;
                    check(a.length<=arg+1&&(a.length==arg||a[arg].matches(fleet==null?"[1-3]":"(?:[1-9]|1[0-9]|2[0-3])")),fleet==null?"/h380 buy [1 舒城东 / 2 桐城东 / 3 安庆西]":"/h380 buy 1–23 · /h380 12306 查看站名");
                    if(onboard)say(src,"车票在途，请出闸核销后购买返程票");
                    else say(src,booking.buy(player,a.length==arg?booking.target(player):Integer.parseInt(a[arg])-1));
                    if(gui)booking.show(player,train,onboard,true);
                }
                case "lift"->{
                    // A lift connects two levels, not two fare zones. An
                    // arriving rider has already used their ticket.
                    check(fleet==null||Circuit.main(booking.station(player)),"本站请按站内标识步行前往站台，电梯设在三座主站");
                    check(a.length<=2&&(a.length==1||Set.of("press","1","2","3").contains(a[1])),"/h380 lift 呼梯 · 轿厢内可选择本站的楼层");
                    say(src,lifts.request(player,world,axis(),a.length==1?"":a[1],booking));
                }
                case "hall","plaza"->{
                    int back=op.equals("hall")?booking.returnStop(player):-1;
                    check(back>=0||!Booking.passed(player)||player.method_7337(),"站内活动票还未出闸，请沿绿色出站标牌步行。/h380 exit 查通道");
                    check(Platform.terminal(player,world,op.equals("plaza"),back),"请靠近车站，检查目标区域已加载且有足够净空");
                    if(back>=0)booking.returned(player);
                    booking.release(player);
                    int at=booking.station(player);
                    boolean local=fleet!=null&&!Circuit.main(at);
                    String entry=local?"站广场 · "+StationAccess.instructions(fleet.route.layout(at)):"站广场 · 进门后向左右乘扶梯，正门进站，一层左侧出站。";
                    say(src,(!dual()?"桐城东":name(at))+(op.equals("plaza")?entry:" · 空手右键售票机或 /h380 12306 选到站，过检后请看站台指引"));
                }
                case "exit"->{
                    int st=booking.station(player);
                    say(src,fleet!=null&&!Circuit.main(st)?"本站请沿出站绿标，走候车厅外侧专用出站闸机。":"请从站台走下行楼梯，或右键站台电梯选 1 层到出站通道；沿绿标步行过闸，车票不凭命令注销。");
                }
                case "platform"->{
                    check(!onboard&&player.method_5854()==null,"请先下车");
                    check(Booking.checkedIn(player),"请购票并通过安检、检票闸后再前往站台");
                    check(a.length==1||a.length==2&&a[1].matches("[12]"),"/h380 platform [1 或 2]");
                    int lane=a.length==1?booking.advice(player,train):Integer.parseInt(a[1])-1;
                    check(lane<count(),"旧线仅设 1 站台");
                    boolean placed=false;
                    for(int i:new int[]{4,3,5,2,6,1,7,0}){
                        if(dual()?Platform.visit(player,world,booking.station(player),lane,i):
                                Platform.visit(player,world,false,i)||Platform.visit(player,world,true,i)){placed=true;break;}
                    }
                    check(placed,"请先靠近检票口或站台，确保目标区域已加载");
                    String exit=fleet!=null&&!Circuit.main(booking.station(player))?"出站请经候车厅前往广场。":"出站请沿绿色标牌下到一层。";
                    say(src,"已到 "+(lane+1)+" 站台 · 核对方向，绿灯时走向车门或输入 /h380 coach 4。"+exit);
                }
                case "board","coach"->{
                    check(prep==null || !prep.active(),"正在准备线路，完成后上车或用 cancel 结束");
                    int platform=booking.lane(player);
                    check(platform>=0 && platform<count(),"请先到站台候车");
                    int lane=fleet==null?platform:fleet.calling(booking.station(player),platform);
                    check(lane>=0&&(fleet==null||(visible&(1<<lane))!=0),"本站台暂无列车，请候车");
                    Service t=vehicle(lane);
                    check(!onboard&&seats[lane]==null && away[lane]==null && player.method_5854()==null,"本列席位已占用或你正在骑乘");
                    check(t.atStop(),"仅可在站停时登车");
                    if(booking.available())check(t.dwell()>0&&booking.admit(player,t,platform,sequence),"查票面方向、安检状态和站台，绿灯亮时才可上车；到站票不能搭新班次");
                    check(t.dwell()==0?!t.enabled():Stations.boarding(Stations.doors(t.dwell(),t.route.shuttle)),"请等站台门绿灯亮起再上车");
                    boolean high=!t.leavingReverse();
                    int coach=0;
                    if(op.equals("coach")){
                        check(a.length==2&&a[1].matches("0?[1-8]"),"/h380 coach 1 至 8");
                        coach=Integer.parseInt(a[1]);
                    }
                    var pos=coach==0?t.seatPose(high,t.seatS(high)):
                        t.doorPose(coach,x,z);
                    check(Math.hypot(Math.hypot(x-pos.x(),z-pos.z()),y-pos.y())<=56,"请靠近目标车厢 56 米内，位置约在 "+Math.round(pos.x())+" "+Math.round(pos.y())+" "+Math.round(pos.z()));
                    check(world.method_37116(class_1923.method_8331(((int)Math.floor(pos.x()))>>4,((int)Math.floor(pos.z()))>>4)),"驾驶室所在区块尚未就绪");
                    check(Link.send(player,routeData),"乘车需安装同版本客户端模组");
                    Seat next=new Seat(world,player,high,pos);
                    check(world.method_8649(next),"座位创建失败");
                    boolean crossing=coach>0&&Platform.entrance(player)==coach;
                    player.field_13987.method_14363(x,y,z,crossing?player.method_36454():(float)pos.yaw(),crossing?player.method_36455():(float)pos.pitch());
                    if(!player.method_5873(next,true)){next.method_31472();throw new IllegalArgumentException("上车失败");}
                    // Vanilla retains the last PlayerInput packet after a dismount.
                    // It must not walk a passenger straight out of the next train.
                    player.field_6212=player.field_6250=0;
                    if(coach==0)t.coach(0);else t.boardAtDoor(coach,x,z);
                    seats[lane]=new Ride(next);next.moveTo(t);
                    if(booking.available()){
                        booking.boarded(player);
                        if(!train.enabled()&&!dual()){
                            train.restore(train.reverse(),train.pilot().ticks(),Math.max(108,train.dwell()),true);
                            dirty=true;
                        }
                    }
                    say(src,coach==0?"已进入驾驶室 · 停车亮绿灯后 /h380 leave 下车":
                            "已上车 · WASD 走动，空手右键座位坐下，V 选座，空格起身 · /h380 back 返回");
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
                case "stand"->{
                    check(onboard,"当前没有乘车");
                    var t=vehicle(rider(player));
                    check(t.coach()>0,"请先进入客室");
                    check(!t.walking(),"已经站立");
                    if(seats[rider(player)].advanced()){
                        seats[rider(player)].rise(t);
                        say(src,t.tableStep()>0?"正在收起桌板，随后起身":"正在起身");return 1;
                    }
                    check(t.stand(pos->world.method_37116(class_1923.method_8331(
                            ((int)Math.floor(pos.x()))>>4,((int)Math.floor(pos.z()))>>4))),
                            "请稍等，车厢仍在加载");
                    seats[rider(player)].stand(t);
                    say(src,"已起身 · WASD 走动，按 V 选座");
                }
                case "sit"->{
                    check(onboard,"当前没有乘车");
                    var t=vehicle(rider(player));
                    check(t.coach()>0,"请先进入客室");
                    check(a.length<=2,"/h380 sit [05A]");
                    int code=a.length==2?Seating.code(t.coach(),a[1]):
                            t.walking()?Seating.nearest(t.coach(),t.along(),t.side(),t.reverse()):t.seat();
                    var pos=t.selectedPose(code);
                    check(world.method_37116(class_1923.method_8331(((int)Math.floor(pos.x()))>>4,((int)Math.floor(pos.z()))>>4)),
                        "座位所在区块正在加载，请稍后再试");
                    if(seats[rider(player)].advanced()){
                        say(src,seats[rider(player)].request(t,code));return 1;
                    }
                    check(seats[rider(player)].sit(world,t,code),"座椅正忙，请稍后再试");
                    say(src,"已就座 · "+t.coach()+" 车 "+Seating.label(t.coach(),code));
                }
                case "leave"->{
                    if(detached>=0){unseat(detached);say(src,"已结束原行程");return 1;}
                    check(onboard,"当前没有乘车");var trip=vehicle(rider(player));
                    check(trip.green()||(!booking.available()&&trip.atStop()&&trip.dwell()==0),"请等车门开好，绿灯亮起后再下车");
                    int i=rider(player);
                    int st=fleet!=null?trip.motion().station():mate==null?(trip.reverse()?0:2):trip.station(i);
                    if(booking.reached(player,st,trip.motion()==null?-1:trip.motion().to()))crew.arrived(player,st);
                    booking.alighted(player,trip);unseat(i);say(src,"已下车，客票请在出闸机核销");}
                case "terrain"->{
                    check(train.line.shuttle(),"地形施工只适用于环线和三站双线");
                    check(a.length<=2,"/h380 terrain on|off|status|village|protect");
                    switch(a.length==1?"status":a[1]){
                        case "on"->{startWork(player);save();
                            say(src,"开始重新检查并清树开路，清线不会回填。");}
                        case "village","protect"->{
                            check(site!=null,"请先启用地形施工");
                            site.village=a[1].equals("village");
                            say(src,site.village?"本次施工将拆除扫掠截面内与原生村屋完全相符的部分墙体，不回填。箱柜、床和不明方块仍保护；/h380 terrain protect 停止。":"已恢复村屋保护，不回填。");
                        }
                        case "off"->{releaseHeads();site=null;dirty=true;save();}
                        case "status"->{}
                        default->throw new IllegalArgumentException("/h380 terrain on|off|status|village|protect");
                    }
                    int focus=fleet==null?0:nearest(player);
                    String status=site==null?"":fleet!=null?(fleet.held(focus)?" · "+reasons[focus]:""):
                        train.state()==Service.State.BUFFERING?" · "+holdReason:site.works.warning();
                    say(src,terrainStatus()+status);
                }
                case "prepare"->{
                    check(!train.enabled()&&Arrays.stream(seats).allMatch(Objects::isNull),"请先暂停列车并离座");
                    check(prep==null||!prep.active(),"线路正在准备，status 可查进度");
                    prep=new Preparation(train.route,manager(site==null?3:4,1));
                    say(src,"开始逐段加载沿线地形。施工已开启时会同步开挖区间，增加存档体积。cancel 停止预生成。");
                }
                case "cancel"->{cancelPrep();say(src,"已释放预生成占用。");}
                case "go"->{cancelPrep();run(true);say(src,status());}
                case "pause"->{run(false);say(src,status());}
                case "status"->say(src,status(player)+"  ·  活跃预取票 "+tickets()+preparation()+" · "+terrainStatus());
                case "clear"->{
                    for(var p:world.method_18456())if(!p.method_7337()&&!p.method_7325())
                        check(!Platform.standing(p)&&rider(p)<0&&!lifts.riding(p),"有生存乘客，请先离开轨道、站台和列车");
                    crew.clear();clearTrips();cancelPrep();releaseHeads();lifts.reset(world);unseat();booking.map(null);Platform.sync(false,null,false,0);TrainCollision.server(null,null);
                    for(var p:world.method_18456())booking.release(p);
                    for(var p:synced)Link.send(p,new byte[]{Protocol.CLEAR});
                    synced.clear();windows.clear();lastStop.clear();train=mate=null;site=null;fleet=null;routeData=null;dirty=true;save();
                    say(src,"已移除演示列车和线路，已开挖地形及衬砌保留。");
                }
                default->throw new IllegalArgumentException("输入 /h380 help");
            }
            return 1;
        }catch(IllegalArgumentException ex){src.method_9213(class_2561.method_43470("Harmony 380 · "+ex.getMessage()));return 0;}
    }
}
