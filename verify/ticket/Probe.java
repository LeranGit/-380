package ticketcheck;

import java.lang.reflect.*;
import java.util.*;
import net.minecraft.*;
import net.minecraft.server.MinecraftServer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
import net.fabricmc.fabric.impl.networking.server.ServerNetworkingImpl;
import rail380.app.*;
import rail380.geometry.Route;
import rail380.server.Harmony;

/** Runs vanilla Fabric passenger actions on the built mod. Only clock, mock movement and handshake are fixtures. */
public final class Probe implements FabricGameTest,class_2165 {
    private static final int UNDER=5;
    private LocalStation.Point mark(LocalStation.Spot key){return fleet.route.layout(UNDER).anchor(key);}
    private void placeUnder(double x,double y,double z){
        var p=station(UNDER);
        double a=Math.toRadians(p.yaw());
        player.method_5808(p.x()+x*Math.cos(a)-z*Math.sin(a),p.y()+y+.002,
                           p.z()+x*Math.sin(a)+z*Math.cos(a),(float)p.yaw()+90,0);
        player.field_6017=0;
    }
    private void atMark(LocalStation.Spot key,String label){
        var p=where(UNDER);var to=mark(key);
        must(Math.abs(p.y()-to.y())<.012&&Math.hypot(p.x()-to.x(),p.z()-to.z())<.012,label+" landed at "+p+", expected "+to);
    }
    // A real Minecraft water source, not a predicate called in isolation.
    // Cover four sides so the only possible outlet is straight down.
    private void drop(double u,double v,boolean sealed){
        var a=block(UNDER,u,v);
        int x=a.method_10263(),z=a.method_10260(),y=(int)Math.floor(station(UNDER).y())-7;
        var from=new class_2338(x,y,z);var to=new class_2338(x,y-1,z);
        var air=class_7923.field_41175.method_10223(class_2960.method_60655("minecraft","air")).method_9564();
        var water=class_7923.field_41175.method_10223(class_2960.method_60655("minecraft","water")).method_9564();
        var glass=class_7923.field_41175.method_10223(class_2960.method_60655("minecraft","glass")).method_9564();
        for(int side:new int[]{-1,1}){
            world.method_8652(new class_2338(x+side,y,z),glass,2);
            world.method_8652(new class_2338(x,y,z+side),glass,2);
        }
        world.method_8652(to,air,2);
        world.method_8652(from,water,2);
        must(world.method_8320(from).method_26204()==water.method_26204(),"no water source");
        world.method_8316(from).method_15770(world,from);
        must(world.method_8320(to).method_26204()==(sealed?air:water).method_26204(),
            "water transition "+from+" -> "+to+" sealed="+sealed+" actually "+world.method_8320(to));
        world.method_8652(to,air,2);world.method_8652(from,air,2);
        for(int side:new int[]{-1,1}){
            world.method_8652(new class_2338(x+side,y,z),air,2);
            world.method_8652(new class_2338(x,y,z+side),air,2);
        }
    }
    private static final int ORIGIN=Circuit.MID, DEST=Circuit.MID-1;
    private static final class_2960 CHANNEL=class_2960.method_60655("harmony380","train_v1");
    private final PassengerInfo.Speaker speaker=new PassengerInfo.Speaker();
    private final Playback receiver=new Playback();
    private final List<String> playbackEvents=new ArrayList<>();
    private class_4516 ctx;
    private MinecraftServer server;
    private class_3218 world;
    private class_3222 player;
    private Harmony mod;
    private Fleet fleet;
    private Service train;
    private class_2168 src;
    private int stage,entered,door=-1,legCoach;
    private double walkFrom,initialDeparture;
    private static final String MODE=System.getProperty("h380.test.ride","short");
    private static final boolean RIDE=!"short".equals(MODE);
    private long departNanos,deadline;
    private void pace(){
        // The GameTest server normally runs as fast as possible. Give its
        // asynchronous chunk workers a real 50 ms window, not extra tickets.
        if("paced".equals(MODE)){
            // Let vanilla process queued tasks in the idle interval, just as a
            // regular server does. Do not request any chunks for the train here.
            server.method_18857(()->System.nanoTime()>=deadline);
        }else if("starve".equals(MODE)){
            long wait;
            while((wait=deadline-System.nanoTime())>0)java.util.concurrent.locks.LockSupport.parkNanos(wait);
        }else return;
        deadline=System.nanoTime()+50_000_000L;
    }
    private int holds,worstHold,heldTicks,previous,advances;
    private double peak;
    private final Set<Long> forced=new HashSet<>();
    private final StringBuilder reply=new StringBuilder();
    @Override public void method_43496(class_2561 text){reply.append(text.getString());}
    @Override public boolean method_9200(){return true;}
    @Override public boolean method_9201(){return false;}
    @Override public boolean method_9202(){return true;}
    private void out(String text){System.out.println("H380TICKET tick="+ctx.method_36045()+" "+text);}
    private void must(boolean yes,String detail){if(!yes)throw new IllegalStateException(detail);}
    private static Object read(Object o,String name){
        try{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
        catch(ReflectiveOperationException e){throw new IllegalStateException("clock fixture "+name,e);}
    }
    private static void invoke(Object o,String name){
        try{Method m=o.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(o);}
        catch(ReflectiveOperationException e){throw new IllegalStateException("clock fixture "+name,e);}
    }
    private String command(String args,boolean expected){
        reply.setLength(0);
        try{
            int code=server.method_3734().method_9235().execute(args,src);
            out("/"+args+" => "+code+" "+reply);
            must((code==1)==expected,"Unexpected command return for "+args+": "+reply);
            return reply.toString();
        }catch(Exception e){throw new IllegalStateException(args,e);}
    }
    private String command(String args){return command(args,true);}
    private void when(int next){stage=next;entered=(int)ctx.method_36045();}
    private void waitFor(String label,int ticks){
        if(ctx.method_36045()-entered<=ticks)return;
        throw new IllegalStateException(label+" phase="+fleet.clock(0)+" station="+train.motion().station()+
            " lane="+train.motion().lane()+" door="+train.dwell()+" visible="+read(mod,"visible")+
            " state="+train.state()+" hold="+read(mod,"holdReason")+" tags="+player.method_5752()+" player="+player.method_5829());
    }
    private void phase(int requested){
        int[] clocks=(int[])read(fleet,"phases");
        int delta=Circuit.phase(requested-clocks[0]);
        // A phase jump also advances time since recorded departures. Otherwise
        // the opposite platform's old headway could outlive an entire skipped lap.
        int[] age=(int[])read(fleet,"cooldown");
        for(int i=0;i<age.length;i++)age[i]=Math.max(0,age[i]-delta);
        for(int i=0;i<clocks.length;i++)clocks[i]=Circuit.phase(clocks[i]+delta);
        invoke(fleet,"sync");
        must(fleet.clock(0)==Circuit.phase(requested),"phase fixture failed");
    }
    private int phaseAtStop(int station,int platform,int door){
        int call=Circuit.call(station,platform);
        for(int delta=0;delta<Circuit.INTERVAL;delta++){
            int clock=Circuit.departure(call)-delta;
            Circuit.Motion m=Circuit.at(clock);
            if(m.station()==station&&m.lane()==platform&&m.waiting()>0&&m.door()==door)return clock;
        }
        throw new IllegalStateException("No matching stop curtain "+station+"/"+platform+"/"+door);
    }
    private Route.Pose station(int st){return fleet.route.site(st);}
    private class_2338 block(int st,double x,double z){
        Route.Pose p=station(st);
        double a=Math.toRadians(p.yaw());
        return new class_2338((int)Math.floor(p.x()+x*Math.cos(a)-z*Math.sin(a)),(int)Math.floor(p.y()+1.112),
              (int)Math.floor(p.z()+x*Math.sin(a)+z*Math.cos(a)));
    }
    private boolean loaded(int st,double x,double z){
        var p=block(st,x,z);
        return world.method_37116(class_1923.method_8331(p.method_10263()>>4,p.method_10260()>>4));
    }
    private static long key(int x,int z){return ((long)x<<32)|(z&0xffffffffL);}
    private void loadAt(int st,double x,double z){
        var q=block(st,x,z);int cx=q.method_10263()>>4,cz=q.method_10260()>>4;long k=key(cx,cz);
        if(!forced.contains(k)&&world.method_17988(cx,cz,true))forced.add(k);
    }
    private void warm(int st){
        for(int z=-144;z<=144;z+=12)for(int x:new int[]{-19,0,4})loadAt(st,x,z);
        for(int x:new int[]{13,32,48,57,71,77})loadAt(st,x,0);
        if(!Circuit.main(st))loadAt(st,fleet.route.layout(st).anchor(LocalStation.Spot.FORECOURT).x(),0);
    }
    private boolean ready(int st){
        for(int z=-100;z<=100;z+=15)for(int x:new int[]{-19,0,4})if(!loaded(st,x,z))return false;
        return loaded(st,76,0)&&loaded(st,38,0)&&loaded(st,52,0)
            && (Circuit.main(st)||loaded(st,fleet.route.layout(st).anchor(LocalStation.Spot.FORECOURT).x(),0));
    }
    private void place(int st,double x,double z){place(st,x,1.11,z);}
    private void place(int st,double x,double y,double z){
        Route.Pose p=station(st);
        double a=Math.toRadians(p.yaw());
        player.method_5808(p.x()+x*Math.cos(a)-z*Math.sin(a),p.y()+y+.002,
                          p.z()+x*Math.sin(a)+z*Math.cos(a), (float)p.yaw()+90,0);
        player.field_6017=0;
    }
    private Passenger.Place where(int st){
        return Passenger.local(station(st),player.method_23317(),player.method_23318(),player.method_23321());
    }
    private class_1297 nearbyWorker(String who){
        var staff=(Map<?,?>)read(read(mod,"crew"),"staff");
        for(var worker:staff.values()){
            var v=(class_1297)worker;
            if(v.method_5805()&&v.method_5477().getString().contains(who)&&player.method_5858(v)<20)return v;
        }
        return null;
    }
    private void speak(String who){
        var v=nearbyWorker(who);
        must(v!=null,"missing real villager: "+who+" player="+player.method_5829());
        v.method_5688(player,class_1268.field_5808);
    }
    private boolean letter(int state){return player.method_5752().stream().anyMatch(x->x.startsWith("h380.post.")&&x.endsWith("."+ORIGIN+"."+DEST+"."+state));}
    private void giveFare(){
        must(balance()==0,"fixture tried to add fare while Emerald already held");
        player.method_31548().method_5447(0,new class_1799(class_1802.field_8687,1));
    }
    private int balance(){
        class_1661 inv=player.method_31548();int n=0;
        for(int i=0;i<inv.method_5439();i++)if(inv.method_5438(i).method_31574(class_1802.field_8687))n+=inv.method_5438(i).method_7947();
        return n;
    }
    private boolean ticket(){return player.method_5752().contains("h380.fare");}
    private boolean checked(){return player.method_5752().contains("h380.validated");}
    private int validationStep;
    private void stepToward(int st,double x){
        double a=Math.toRadians(station(st).yaw());
        player.method_5784(class_1313.values()[0],new class_243(x*Math.cos(a),-.1,x*Math.sin(a)));
    }
    // The fixture begins on the landside of a real check-in reader; a
    // movement through its open leaves must grant the SECOND permission.
    private boolean validate(int st,int side){
        var gates=Circuit.main(st)?FareGates.main(st/Circuit.MID):FareGates.branch(fleet.route.layout(st));
        var reader=gates.stream().filter(g->g.kind()==FareGates.Kind.VALIDATE&&(g.platform()<0||g.platform()==side))
             .min(Comparator.comparingDouble(g->Math.abs(g.z()))).orElseThrow();
        if(validationStep==0){
            must(checked()&&!player.method_5752().contains("h380.boardchecked"),"security silently completed check-in");
            command("h380 platform "+(side+1),false);
            place(st,reader.x()+1.45,reader.y(),reader.z());validationStep=1;return false;
        }
        if(player.method_5752().contains("h380.boardchecked")){
            must(where(st).x()<=reader.x(),"granted check-in on public side");
            validationStep=0;out("CHECKIN crossed "+reader+" "+where(st));return true;
        }
        must(++validationStep<28,"check-in stalled "+reader+" "+where(st));
        stepToward(st,-.168);return false;
    }
    private boolean mounted(){return player.method_5854()!=null&&player.method_5854().getClass().getName().equals("rail380.server.Seat");}
    private boolean boarding(int st,int lane){
        return fleet.calling(st,lane)==0&&Stations.boarding(train.dwell())&&(((int)read(mod,"visible"))&1)!=0;
    }
    private void input(float sideways,float forward,boolean jump){
        player.field_13987.method_12067(new class_2851(sideways,forward,jump,false));
    }
    private void aim(){
        player.method_36456((float)train.route.car(train.seatS(false),17.5).yaw());
    }
    private void confirmMounted(){
        must(mounted()&&train.walking()&&train.coach()>0,"did not establish a real standing Seat mount");
        must(ticket()&&checked()&&balance()==0,"fare vanished at mount");
        String got=command("h380 ticket");
        must(got.contains("乘车中"),"production fare no riding state");
    }

    @class_6302(method_35936=FabricGameTest.EMPTY_STRUCTURE,method_35932=115000)
    public void probe(class_4516 c){
        ctx=c;world=c.method_35943();server=world.method_8503();
        mod=FabricLoader.getInstance().getEntrypoints("main",ModInitializer.class).stream().filter(Harmony.class::isInstance)
               .map(Harmony.class::cast).findFirst().orElseThrow();
        player=ctx.method_51891();player.method_7336(class_1934.field_9220);player.method_5875(true);
        player.method_5808(40.5,82.0,40.5,0,0);
        src=player.method_5671().method_9206(2).method_36321(this);
        // The fake client has no UI. Feed Fabric the same REGISTER payload a modded client sends.
        var addon=ServerNetworkingImpl.getAddon(player.field_13987);
        must(addon.handle(new RegistrationPayload(RegistrationPayload.REGISTER,List.of(CHANNEL))),"Fabric handshake fixture rejected");
        command("h380 demo a");
        fleet=(Fleet)read(mod,"fleet");must(fleet!=null,"demo did not choose ring");train=fleet.train(0);
        if("north".equals(MODE)||"south".equals(MODE)){
            must(command("h380 loop").contains("33.14"),"missing both return curves");
            prepareTurn("north".equals(MODE)?0:1);
            ctx.method_36003(1,this::turnStep);
            return;
        }
        receiver.accept(Fleet.map(fleet.route,83),0);
        must(command("h380 guide all").contains("23 安庆西"),"line guide missing terminus");
        must(command("h380 guide "+(DEST+1)).contains(fleet.route.layout(DEST).design().title()),"wrong district");
        must(command("h380 guide").contains(fleet.route.name(ORIGIN)),"nearest guide failed");
        command("h380 guide 0",false);command("h380 guide 24",false);
        command("h380 pause");phase(phaseAtStop(ORIGIN,0,206));warm(ORIGIN);
        when(0);ctx.method_36003(1,this::step);
    }
    private int terminus,side,call; private double lastX,lastZ,far;
    private void prepareTurn(int dir){
        if(fleet.running())command("h380 pause");
        side=dir;terminus=side==0?0:Circuit.STOPS-1;call=Circuit.call(terminus,side);
        phase(phaseAtStop(terminus,side,209));warm(terminus);
        when(0);
    }
    private void turnSill(double x){var g=ExitGate.MAIN;place(terminus,x,g.y(),g.z());}
    private ExitGate.Sill destinationGate(){return ExitGate.small(fleet.route.layout(DEST));}
    private void destSill(double dx,double dy){var g=destinationGate();place(DEST,g.x()+dx,g.y()+dy,g.z());}
    private void turnStep(){
        switch(stage){
            case 0->{
                if(!ready(terminus)||!ServerPlayNetworking.canSend(player,CHANNEL)){waitFor("warm",1800);break;}
                place(terminus,76,0);giveFare();command("h380 buy "+(terminus+1));
                place(terminus,Passenger.FRONT+.16,0);when(1);
            }
            case 1->{place(terminus,Passenger.FRONT-.15,0);when(2);}
            case 2->{
                if(!checked()){waitFor("validation",25);break;}
                if(!boarding(terminus,side)){waitFor("train",300);break;}
                if(!validate(terminus,side))break;
                place(terminus,30,0);command("h380 platform "+(side+1));
                command("h380 coach 4");confirmMounted();
                previous=fleet.clock(0);initialDeparture=train.motion().waiting();peak=far=0;
                advances=holds=heldTicks=worstHold=0;lastX=player.method_23317();lastZ=player.method_23321();
                command("h380 go");when(3);
            }
            case 31->{turnSill(ExitGate.MAIN.x()+.30);when(32);}
            case 32->{
                must(!ticket()&&!checked()&&balance()==0,"arrival exit did not consume exactly once");
                for(long k:forced)world.method_17988((int)(k>>32),(int)k,false);
                out("PASS ALL TICKETS: "+MODE+" full balloon ride, opposite-platform landing and exit gate settlement");
                ctx.method_36036();return;
            }
            case 3->{
                must(mounted(),"unmounted along curve");
                if(heldTicks>0) {
                    long until=System.nanoTime()+2_500_000L;
                    server.method_18857(()->System.nanoTime()>=until);
                }
                int now=fleet.clock(0),delta=Circuit.phase(now-previous);previous=now;
                must(delta<=1,"phase skipped");advances+=delta;
                if(delta==0){holds++;worstHold=Math.max(worstHold,++heldTicks);}
                else heldTicks=0;
                double x=player.method_23317(),z=player.method_23321();
                double moved=Math.hypot(x-lastX,z-lastZ);
                if(advances>4)must(moved<3.21,"jump "+moved);
                lastX=x;lastZ=z;
                var m=train.motion();
                far=Math.max(far,Math.hypot(x-station(terminus).x(),z-station(terminus).z()));
                peak=Math.max(peak,m.kmh());
                if(delta==1&&advances%1000==0||heldTicks!=0&&heldTicks%1000==0)out("TURN "+side+" steps="+advances+" holds="+holds+" remaining="+m.remaining()+" reason="+((String[])read(mod,"reasons"))[0]);
                if(m.lane()==1-side&&m.waiting()>0&&m.station()==terminus&&Stations.boarding(train.dwell())){
                    must(advances>=Circuit.duration(call)+initialDeparture&&far>8000&&peak>218,"turn failed");
                    out("TURN COMPLETE "+side+" advances="+advances+" peak="+peak+" far="+far+" holds="+holds+" worstHold="+worstHold);
                    command("h380 leave");must(!mounted()&&where(terminus).lane()==1-side,"arrival landing");
                    must(ticket()&&checked()&&command("h380 ticket").contains("待出闸"),"turn ended before exit gate");
                    turnSill(ExitGate.MAIN.x()-.30);when(31);
                }else waitFor("curve not finished",55500);
            }
        }
        ctx.method_36003(1,this::turnStep);
    }
    private void step(){
        switch(stage){
            case 0 -> {
                if(!ready(ORIGIN)||!ServerPlayNetworking.canSend(player,CHANNEL)){waitFor("initial station/handshake",260);break;}
                place(ORIGIN,46,-5.5);when(110);
            }
            case 110 -> {
                var before=where(ORIGIN);
                // The mock advertises the ticket channel, not an actual
                // client carrying the new elevator physics. It must not
                // trigger the legacy auto-mount choreography.
                must(command("h380 lift",false).contains("同版客户端"),"wrong capability reason");
                must(player.method_5854()==null&&before.equals(where(ORIGIN)),"elevator moved the old mock player");
                out("LIFT NO IMPLICIT RIDE WITHOUT MATCHING CLIENT; actual panel, input and lift passage tested separately through the client");
                player.method_31549().field_7478=true;
                player.method_31549().field_7479=true;
                place(ORIGIN,Passenger.FRONT+.21,0);when(116);
            }
            case 116 -> {
                place(ORIGIN,Passenger.FRONT-.21,0);when(117);
            }
            case 117 -> {
                must(!checked()&&where(ORIGIN).x()<Passenger.FRONT,"flying visitor ejected or checked");
                place(ORIGIN,52,0);player.method_31549().field_7479=false;
                when(118);
            }
            case 118 -> {
                must(!checked()&&where(ORIGIN).x()<53,"direct visitor ejected or checked");
                command("h380 platform 1",false);
                out("FLY free access, still no admission");
                place(ORIGIN,76,0);when(1);
            }
            case 1 -> {
                must(!ticket()&&!checked()&&balance()==0,"expected empty initial fare");
                must(command("h380 ticket").contains("未购票"),"initial server ticket state");
                command("h380 12306");
                command("h380 platform 1",false);
                String denied=command("h380 buy "+(DEST+1));must(denied.contains("需要 1 绿宝石")&&!ticket(),"cashless purchase succeeded");
                giveFare();
                must(command("h380 buy "+(DEST+1)).contains("出票成功"),"production one-emerald purchase");
                must(ticket()&&!checked()&&balance()==0,"actual inventory was not decremented by one");
                must(command("h380 buy "+(DEST+1)).contains("未重复扣款"),"duplicate purchase did not return existing fare");
                must(command("h380 ticket").contains(fleet.route.name(DEST)),"small station not selected as destination");
                place(ORIGIN,Passenger.FRONT+.16,0);when(101);
            }
            case 101 -> {
                must(!checked(),"validated before crossing");place(ORIGIN,Passenger.FRONT-.15,0);when(2);
            }
            case 2 -> {
                if(!checked()){waitFor("main physical security portal",35);break;}
                out("VALIDATED actual main station gate after one emerald");
                place(ORIGIN,62.55,3.4);when(119);
            }
            case 119 -> {
                if(ctx.method_36045()-entered<25)break;
                speak("许师傅");must(letter(0),"letter not picked up");
                command("h380 story");command("h380 story cancel");must(!letter(0)&&ticket()&&checked(),"story affected ticket");
                speak("许师傅");must(letter(0),"second pickup failed");
                out("REAL NPC picked up after cancellation; original fare preserved");
                place(ORIGIN,52,0);when(3);
            }
            case 3 -> {
                if(!validate(ORIGIN,0))break;
                when(203);
            }
            case 203 -> {
                command("h380 platform 1");
                must(where(ORIGIN).lane()==0,"wrong outgoing platform");
                if(!boarding(ORIGIN,0)){waitFor("train at platform",100);break;}
                command("h380 coach 4");confirmMounted();
                legCoach=train.coach();walkFrom=train.along();
                input(0,0,true);when(4);
            }
            case 4 -> {
                must(train.walking()&&train.seat()==0&&mounted(),"vanilla jump silently sat or detached standing rider");
                input(0,0,false);
                out("JUMP kept standing (vanilla input packet; no actual client key/UI)");
                // Select nearest saloon partition r/t actual boarding vestibule; walk with normal mounted packets.
                for(int i=0;i<Gangway.COUNT;i++)
                    if(door<0||Math.abs(Gangway.at(i)-walkFrom)<Math.abs(Gangway.at(door)-walkFrom))door=i;
                when(5);
            }
            case 5 -> {
                if(train.passage().progress(door)==Gangway.FULL&&Math.abs(train.along()-walkFrom)>.5){
                    input(0,0,false);
                    must(mounted()&&train.walking()&&train.coach()==legCoach,"walk departed its actual vestibule");
                    out("WALK and actual gangway sensor fully opened partition "+door+" from "+walkFrom+" to "+train.along());
                    // Select the most nearby compatible side seat. The V screen dispatches this same command.
                    String seat=Seating.label(legCoach,Seating.nearest(legCoach,train.along(),1.1));
                    command("h380 sit "+seat);
                    must(!train.walking()&&train.seat()>0&&mounted(),"selection did not sit");
                    out("EXPLICIT SEAT "+seat+" · server command emitted by desktop V seat selector");
                    when(6);break;
                }
                aim();input(0,(float)Math.signum(Gangway.at(door)-train.along()),false);
                waitFor("normal movement approaching gangway",90);
            }
            case 6 -> {
                must(!train.walking()&&mounted(),"seating lost without explicit action");
                if(train.passage().progress(door)!=0){waitFor("nearby seated rider still holding gangway",73);break;}
                out("GANGWAY closed after nearby rider sat; sitting does not hold aisle sensor");
                command("h380 stand");must(train.walking()&&mounted(),"explicit stand failed");
                phase(Circuit.departure(Circuit.call(ORIGIN,0))-2);
                initialDeparture=train.nose();
                command("h380 go");
                if(!RIDE)warm(DEST);
                previous=fleet.clock(0);
                departNanos=System.nanoTime();deadline=departNanos+50_000_000L;when(7);
            }
            case 7 -> {
                must(mounted(),"lost actual player mount before destination");
                if(RIDE){
                    pace();
                    // Same verified codec, fleet clock, rider mount and PA selector as Cab.
                    // The headless test exercises dispatch, not a physical audio device.
                    long seq=ctx.method_36045();
                    receiver.accept(fleet.packet(83,seq,0,player.method_5854().method_5628(),false,(int)read(mod,"visible")),seq*50_000_000L);
                    var sample=receiver.sample();
                    var cue=speaker.take(sample,true,receiver.travelTicks(true),receiver.fleet());
                    if(cue!=null){
                        must(cue.stop().zh().equals(fleet.route.name(DEST)),"stale station PA");
                        must(speaker.take(sample,true,receiver.travelTicks(true),receiver.fleet())==null,"duplicate PA");
                        playbackEvents.add(cue.key());
                        out("PA "+sample.tick()+" "+cue.key()+" "+cue.zh()+" / "+cue.en());
                    }
                    int now=fleet.clock(0),step=Circuit.phase(now-previous);
                    must(step<=1,"train phase skipped "+step+" ticks");
                    previous=now;advances+=step;
                    if(step==0){
                        holds++;worstHold=Math.max(worstHold,++heldTicks);
                        if(heldTicks==1||heldTicks==80||heldTicks%1500==0)out("HOLD "+((String[])read(mod,"reasons"))[0]);
                    }else heldTicks=0;
                    peak=Math.max(peak,train.motion().kmh());
                    if((step!=0&&advances%200==0)||heldTicks!=0&&heldTicks%1000==0)
                        out("RIDE steps="+advances+" holds="+holds+" peak="+peak+" remaining="+train.motion().remaining());
                    if(train.motion().station()!=DEST||train.motion().waiting()==0){
                        waitFor("continuous cold-track ride",17900);break;
                    }
                    int expected=Circuit.duration(Circuit.call(ORIGIN,0))+2;
                    must(advances==expected&&peak>345,"short or slow ride "+advances+" / "+expected+" peak="+peak);
                    int key=fleet.route.nameIndex(DEST);
                    must(playbackEvents.equals(List.of(PassengerInfo.key(PassengerInfo.NEXT,key),"pa.safety",
                        PassengerInfo.key(Circuit.duration(Circuit.call(ORIGIN,0))-PassengerInfo.APPROACH,key))),
                        "extra speed narration or missing PA: "+playbackEvents);
                    out("RIDE COMPLETE mode="+MODE+" advances="+advances+" holds="+holds+" worstHold="+worstHold+
                        " peak="+peak+" sec="+((System.nanoTime()-departNanos)*1e-9));
                    when(8);break;
                }
                if(!ready(DEST)||train.motion().waiting()!=0||
                   Math.abs(Math.IEEEremainder(train.nose()-initialDeparture,Circuit.LENGTH))<.5){
                    waitFor("observed main departure and remote chunks",170);break;
                }
                String booked=command("h380 ticket");
                must(booked.contains("乘车中")&&booked.contains(fleet.route.name(DEST)),"destination lost during travel");
                // Only jump the clock, pre-arrival; current Seat, fare, destination and boarding stay untouched.
                int inbound=Circuit.call(DEST,0)-1;
                phase(Circuit.departure(inbound)+Circuit.duration(inbound)-7);
                out("TIMETABLE fast-forwarded to 7 ticks before destination; real arrival/dwell continues");
                when(8);
            }
            case 8 -> {
                must(mounted(),"station teleported a standing rider");
                if(!boarding(DEST,0)||train.dwell()>225){waitFor("stay onboard past automatic threshold",160);break;}
                command("h380 leave");must(!mounted(),"manual leave at booked stop failed");
                must(train.motion().station()==DEST&&train.motion().lane()==0&&train.atStop(),"left outside booked destination");
                Passenger.Place q=where(DEST);
                must(q.lane()==0&&Math.abs(q.z())<103,"manual disembark did not land on its real platform: "+q);
                must(ticket()&&checked()&&balance()==0&&command("h380 ticket").contains("待出闸"),"raw alight invalidated fare");
                must(command("h380 buy "+(ORIGIN+1)).contains("未重复扣款"),"sale before exit");
                out("ALIGHT small station "+fleet.route.name(DEST)+" voluntary disembark, station platform 1");
                if(fleet.running())command("h380 pause");
                if(RIDE)warm(DEST); // Only now warm the return hall for teleported test inputs.
                must(letter(1),"not stamped at arrival");
                var room=fleet.route.layout(DEST).rooms().get(1).inside();
                loadAt(DEST,room.x(),room.z());
                place(DEST,room.x(),room.z()+1.6);when(120);
            }
            case 120 -> {
                // On a cold run, request before warping and do not assume the hall
                // chunk is available within 28 accelerated ticks. The actual
                // non-persistent worker must appear without injection.
                var room=fleet.route.layout(DEST).rooms().get(1).inside();
                if(nearbyWorker("小桐")==null){
                    waitFor("archive visitor waiting, room loaded="+loaded(DEST,room.x(),room.z())+
                            " staff="+read(read(mod,"crew"),"staff"),340);break;
                }
                must(ticket()&&checked()&&command("h380 ticket").contains("待出闸"),"left platform and lost fare before exit");
                out("ARCHIVE worker present after "+(ctx.method_36045()-entered)+" ticks; room loaded="+loaded(DEST,room.x(),room.z()));
                speak("小桐");must(!letter(1)&&!letter(0)&&balance()==0&&ticket(),"letter not handed to archivist");
                must(player.method_5752().contains("h380.vault."+DEST),"missing journal collection");
                int books=0;
                for(int k=0;k<player.method_31548().method_5439();k++){
                    var copy=player.method_31548().method_5438(k);
                    if(copy.method_31574(class_1802.field_8360)&&copy.method_57824(class_9334.field_49606)!=null)books++;
                }
                must(books==1,"expected exactly one readable finished edition");
                out("REAL NPC receipt, bound written book, persistent collection; no free fare");
                destSill(-.35,3);when(121);
            }
            case 121 -> {destSill(.35,3);when(122);}
            case 122 -> {
                must(ticket()&&checked(),"wrong floor settled fare");
                destSill(.35,0);when(123);
            }
            case 123 -> {destSill(-.35,0);when(127);}
            case 127 -> {
                must(ticket()&&checked(),"reverse crossing settled fare");
                destSill(.35,0);when(128);
            }
            case 128 -> {
                must(!ticket()&&!checked()&&balance()==0,"destination gate failed permanent settlement");
                destSill(-.35,0);when(129);
            }
            case 129 -> {destSill(.35,0);when(130);}
            case 130 -> {
                must(!ticket()&&!checked()&&balance()==0,"empty gate duplicated a fare");
                out("EGRESS PASS: destination alight retained paid fare, floor/reverse crossings ignored; outward physical sill consumed exactly once");
                phase(phaseAtStop(DEST,1,206));
                var p=fleet.route.layout(DEST).anchor(LocalStation.Spot.FORECOURT);
                place(DEST,p.x(),p.z());when(9);
            }
            case 9 -> {
                if(RIDE&&!ready(DEST)){waitFor("return station forecourt",340);break;}
                giveFare();
                must(command("h380 buy "+(ORIGIN+1)).contains("出票成功"),"return purchase unsuccessful");
                must(ticket()&&!checked()&&balance()==0,"one emerald not charged on return");
                var g=fleet.route.layout(DEST).anchor(LocalStation.Spot.SECURITY);
                place(DEST,g.x()+.16,g.z());when(102);
            }
            case 102 -> {
                var g=fleet.route.layout(DEST).anchor(LocalStation.Spot.SECURITY);
                must(!checked(),"validated before small-station crossing");
                place(DEST,g.x()-.10,g.z());when(10);
            }
            case 10 -> {
                if(!checked()){waitFor("actual small station security gate",48);break;}
                out("VALIDATED small station security for the return direction");
                // Test walk positioning at the checked ticket hall, then production platform guidance.
                place(DEST,14,0);when(11);
            }
            case 11 -> {
                if(!validate(DEST,1))break;
                when(211);
            }
            case 211 -> {
                command("h380 platform 2");
                must(where(DEST).lane()==1,"did not select opposite platform");
                if(!boarding(DEST,1)){waitFor("opposite train platform",78);break;}
                command("h380 coach 4");confirmMounted();
                must(command("h380 ticket").contains(fleet.route.name(ORIGIN)),"return itinerary missing");
                out("RETURN boarded small station opposite platform 2 via real paid and validated fare");
                aim();input(1,0,false);when(104);
            }
            case 104 -> {
                if(mounted()){aim();input(1,0,false);waitFor("walk out on opposite platform",30);break;}
                input(0,0,false);
                must(!mounted()&&where(DEST).lane()==1,"manual exit did not return to reverse platform");
                if(fleet.running())command("h380 pause");
                phase(phaseAtStop(DEST,1,60));when(124);
            }
            case 124 -> {
                must(!mounted()&&ticket()&&checked(),"green-frame alight lost fare");
                phase(phaseAtStop(DEST,1,59));when(125);
            }
            case 125 -> {
                must(!mounted()&&ticket()&&checked(),"door close changed ownership");
                command("h380 coach 4",false);
                phase(phaseAtStop(DEST,1,206));when(126);
            }
            case 126 -> {
                if(!boarding(DEST,1)){waitFor("same platform next call",78);break;}
                must(!mounted()&&ticket()&&checked(),"next train no longer eligible");
                command("h380 coach 4");confirmMounted();command("h380 leave");
                must(ticket()&&checked()&&!mounted(),"new eligible same-direction departure not allowed with active fare");
                destSill(-.35,0);when(131);
            }
            case 131 -> {destSill(.35,0);when(132);}
            case 132 -> {
                must(ticket()&&!checked(),"premature exit silently consumed ticket or allowed bypass");
                var g=fleet.route.layout(DEST).anchor(LocalStation.Spot.SECURITY);
                place(DEST,g.x()+.16,g.z());when(133);
            }
            case 133 -> {
                var g=fleet.route.layout(DEST).anchor(LocalStation.Spot.SECURITY);
                place(DEST,g.x()-.10,g.z());when(134);
            }
            case 134 -> {
                must(ticket()&&checked(),"re-screen did not restore the active ticket");
                command("h380 abandon");must(ticket()&&!player.method_5752().stream().anyMatch(x->x.startsWith("h380.confirm.")),"preview armed cancellation");
                command("h380 abandon confirm");must(ticket(),"confirmation consumed too soon");
                destSill(-.35,0);when(135);
            }
            case 135 -> {destSill(.35,0);when(136);}
            case 136 -> {
                must(!ticket()&&!checked(),"explicit early gate failed");
                out("REENTRY PASS: exact gate 60/59, active fare remains usable on next authorized departure. Crossing before destination retains fare, explicit confirmation + crossing settles it");
                // A tour is bought like a normal ticket, but its destination
                // equals its origin. Cross the 246-tick auto-exit threshold
                // twice without alighting: at boarding and on the other track.
                phase(phaseAtStop(DEST,0,256));
                var square=fleet.route.layout(DEST).anchor(LocalStation.Spot.FORECOURT);
                place(DEST,square.x(),square.z());when(12);
            }
            case 12 -> {
                giveFare();
                must(command("h380 buy "+(DEST+1)).contains("出票成功"),"same-station tour sale");
                var g=fleet.route.layout(DEST).anchor(LocalStation.Spot.SECURITY);
                place(DEST,g.x()+.16,g.z());when(103);
            }
            case 103 -> {
                var g=fleet.route.layout(DEST).anchor(LocalStation.Spot.SECURITY);
                must(!checked(),"validated before small-station crossing");
                place(DEST,g.x()-.10,g.z());when(13);
            }
            case 13 -> {
                if(!checked()){waitFor("tour security",45);break;}
                place(DEST,14,0);when(14);
            }
            case 14 -> {
                if(!validate(DEST,0))break;
                when(214);
            }
            case 214 -> {
                command("h380 platform 1");
                if(!boarding(DEST,0)){waitFor("tour platform",75);break;}
                command("h380 coach 4");confirmMounted();
                command("h380 go");when(15);
            }
            case 15 -> {
                must(mounted(),"tour alighted at departure station before moving");
                if(train.dwell()>242){waitFor("first tour dwell",25);break;}
                phase(Circuit.departure(Circuit.call(DEST,0))-2);when(16);
            }
            case 16 -> {
                must(mounted(),"lost mount starting tour");
                if(train.motion().waiting()>0||train.motion().tick()<2){waitFor("tour departure",75);break;}
                phase(phaseAtStop(DEST,1,252));when(17);
            }
            case 17 -> {
                must(mounted(),"tour ended on the opposite platform, not after a full loop "+where(DEST)+" tags "+player.method_5752()+" input "+player.field_6212+" "+player.field_6250);
                if(train.dwell()>242){waitFor("opposite dwell",25);break;}
                phase(phaseAtStop(DEST,0,252));when(18);
            }
            case 18 -> {
                must(mounted(),"tour auto-ejected before rider could choose");
                if(train.dwell()>236){waitFor("tour remains mounted",45);break;}
                aim();input(1,0,false);when(105);
            }
            case 105 -> {
                if(mounted()){aim();input(1,0,false);waitFor("tour walk out",32);break;}
                input(0,0,false);
                must(where(DEST).lane()==0&&ticket()&&checked()&&balance()==0&&command("h380 ticket").contains("待出闸"),"tour ended at wrong platform or deleted fare");
                destSill(-.35,0);when(137);
            }
            case 137 -> {destSill(.35,0);when(138);}
            case 138 -> {
                must(!ticket()&&!checked(),"same station tour not settled at actual final gate");
                out("TOUR same-station fare, no premature exit at boarding or opposite call; exited at original platform after clock jumps");
                if(fleet.running())command("h380 pause");
                phase(phaseAtStop(UNDER,1,206));warm(UNDER);
                loadAt(UNDER,-6,0);loadAt(UNDER,-6,12);loadAt(UNDER,65.5,0);
                when(19);
            }
            case 19 -> {
                if(!ready(UNDER)||!loaded(UNDER,-6,0)||!loaded(UNDER,-6,12)||!loaded(UNDER,65.5,0)){
                    waitFor("underground crossover and entry",380);break;
                }
                var p=mark(LocalStation.Spot.FORECOURT);
                placeUnder(p.x(),p.y(),p.z());when(20);
            }
            case 20 -> {
                var g=mark(LocalStation.Spot.SECURITY);
                must(g.y()<-7&&StationAccess.below(fleet.route.layout(UNDER)),"site is not a sunken station");
                command("h380 hall");atMark(LocalStation.Spot.ENTRY,"hall");
                command("h380 plaza");atMark(LocalStation.Spot.FORECOURT,"plaza");
                command("h380 hall");atMark(LocalStation.Spot.ENTRY,"hall-again");
                must(command("h380 guide").contains("地下"),"incorrect above-ground direction");
                command("h380 platform 2",false);
                placeUnder(g.x()-4.20,g.y(),g.z());when(106);
            }
            case 106 -> {
                var g=mark(LocalStation.Spot.SECURITY);
                must(!checked()&&Math.abs(where(UNDER).x()-g.x()+4.20)<.012,"remote entry ejected or validated a visitor");
                placeUnder(g.x()+1.18,g.y(),g.z());when(107);
            }
            case 107 -> {
                var g=mark(LocalStation.Spot.SECURITY);
                stepToward(UNDER,-.18);
                if(ctx.method_36045()-entered>=12)when(21);
            }
            case 21 -> {
                var g=mark(LocalStation.Spot.SECURITY);
                must(Math.abs(where(UNDER).x()-g.x()-.37)<.014,"no-ticket player did not collide with closed door");
                must(!ticket()&&!checked()&&Math.abs(where(UNDER).y()-g.y())<.012,"refusal changed floor or granted fare");
                var t=mark(LocalStation.Spot.TICKET);
                placeUnder(t.x(),t.y(),t.z());
                must(StationAccess.ticket(where(UNDER),fleet.route.layout(UNDER)),"underground machine unreachable");
                command("h380 12306");giveFare();
                must(command("h380 buy "+(ORIGIN+1)).contains("出票成功")&&ticket()&&!checked()&&balance()==0,"underground ticket");
                placeUnder(g.x()-.1,LocalStation.PLATFORM_Y,g.z());when(22);
            }
            case 22 -> {
                must(!checked()&&ticket(),"wrong floor validated ticket");
                if(ctx.method_36045()-entered<4)break;
                var g=mark(LocalStation.Spot.SECURITY);
                placeUnder(g.x()+.14,g.y(),g.z());when(108);
            }
            case 108 -> {
                var g=mark(LocalStation.Spot.SECURITY);
                placeUnder(g.x()-.1,g.y(),g.z());when(23);
            }
            case 23 -> {
                if(!checked()){waitFor("deep gate",48);break;}
                var g=mark(LocalStation.Spot.SECURITY);
                placeUnder(g.x()-1.18,g.y(),g.z());when(24);
            }
            case 24 -> {
                must(checked()&&ticket(),"cleared validated fare in deep hall");
                if(ctx.method_36045()-entered<5)break;
                // Same roof-edge drop just outside the covered passage must
                // still flow. After terrain off even the formerly sealed edge must.
                drop(-6,0,true);drop(-6,12,false);
                var g=mark(LocalStation.Spot.SECURITY);
                placeUnder(31,g.y(),g.z());when(25);
            }
            case 25 -> {
                must(checked()&&ticket(),"lost fare before cross-passage");
                if(!validate(UNDER,1))break;
                placeUnder(31,mark(LocalStation.Spot.SECURITY).y(),0);
                command("h380 platform 2");
                must(where(UNDER).lane()==1&&Math.abs(where(UNDER).y()-LocalStation.PLATFORM_Y)<.012,
                     "did not emerge on far platform at track level");
                when(26);
            }
            case 26 -> {
                if(!boarding(UNDER,1)){waitFor("underground boarding window",85);break;}
                command("h380 coach 4");confirmMounted();
                command("h380 leave");must(!mounted()&&ticket()&&checked(),"deep platform alight changed fare");
                command("h380 abandon confirm");var e=ExitGate.small(fleet.route.layout(UNDER));
                placeUnder(e.x()-.35,LocalStation.PLATFORM_Y,e.z());when(139);
            }
            case 139 -> {
                var e=ExitGate.small(fleet.route.layout(UNDER));
                placeUnder(e.x()+.35,LocalStation.PLATFORM_Y,e.z());when(140);
            }
            case 140 -> {
                must(ticket()&&checked(),"underground gate honored outside its floor");
                var e=ExitGate.small(fleet.route.layout(UNDER));
                placeUnder(e.x()-.35,e.y(),e.z());when(141);
            }
            case 141 -> {
                var e=ExitGate.small(fleet.route.layout(UNDER));
                placeUnder(e.x()+.35,e.y(),e.z());when(142);
            }
            case 142 -> {
                must(!ticket()&&!checked(),"underground gate not triggered at its actual level");
                command("h380 terrain off");
                drop(-6,0,false);
                out("SPATIAL PASS: different entry and plaza floors, refusal, valid and wrong-level checks, paid boarding and real liquid inside/outside/off");
                warm(UNDER+1);phase(phaseAtStop(UNDER,1,206));
                var g=fleet.route.layout(UNDER).anchor(LocalStation.Spot.SECURITY);
                placeUnder(g.x()+.18,g.y(),g.z());when(146);
            }
            case 146 -> {
                giveFare();command("h380 buy "+(ORIGIN+1));
                var g=fleet.route.layout(UNDER).anchor(LocalStation.Spot.SECURITY);
                placeUnder(g.x()-.16,g.y(),g.z());when(147);
            }
            case 147 -> {
                must(checked()&&ticket(),"second trip security after exit");
                if(!ready(UNDER+1)){waitFor("intermediate station fixture",1600);break;}
                if(!validate(UNDER,1))break;
                placeUnder(31,mark(LocalStation.Spot.SECURITY).y(),0);command("h380 platform 2");command("h380 coach 4");confirmMounted();
                phase(phaseAtStop(UNDER+1,1,206));when(148);
            }
            case 148 -> {
                if(!boarding(UNDER+1,1)){waitFor("intermediate station doors",100);break;}
                command("h380 leave");
                must(!mounted()&&ticket()&&checked()&&where(UNDER+1).lane()==1,"midway platform did not preserve original paid trip");
                var e=ExitGate.small(fleet.route.layout(UNDER+1));
                place(UNDER+1,e.x()-.36,e.y(),e.z());when(149);
            }
            case 149 -> {
                var e=ExitGate.small(fleet.route.layout(UNDER+1));
                place(UNDER+1,e.x()+.36,e.y(),e.z());when(150);
            }
            case 150 -> {
                must(ticket()&&!checked()&&balance()==0,"midway gate sold, refunded or silently voided real fare");
                var g=fleet.route.layout(UNDER+1).anchor(LocalStation.Spot.SECURITY);
                place(UNDER+1,g.x()+.18,g.y(),g.z());when(151);
            }
            case 151 -> {
                var g=fleet.route.layout(UNDER+1).anchor(LocalStation.Spot.SECURITY);
                place(UNDER+1,g.x()-.16,g.y(),g.z());when(152);
            }
            case 152 -> {
                must(ticket()&&checked(),"same-ticket correct station re-screen was denied");
                if(!validate(UNDER+1,1))break;
                phase(phaseAtStop(UNDER+1,0,206));
                command("h380 platform 1");when(153);
            }
            case 153 -> {
                command("h380 coach 4",false);must(!mounted()&&ticket(),"OD ticket accepted opposite platform");
                phase(phaseAtStop(UNDER+1,1,206));
                place(UNDER+1,23,0);command("h380 platform 2");when(154);
            }
            case 154 -> {
                if(!boarding(UNDER+1,1)){waitFor("continuing train",160);break;}
                command("h380 coach 4");confirmMounted();command("h380 leave");
                out("MIDWAY PASS: actually stopped and alighted at a different station; prematurely crossing outlet retained fare; re-screen there + wrong platform denial + same-direction later ride without charging");
                for(long k:forced)world.method_17988((int)(k>>32),(int)k,false);
                out("PASS ALL TICKETS: Emerald, portal, boarding, jump, selected seat, walk sensor, voluntary passenger exit and opposite paid boarding");
                ctx.method_36036();return;
            }
        }
        ctx.method_36003(1,this::step);
    }
}
