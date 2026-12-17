package districtcheck;

import java.lang.reflect.Field;
import java.util.*;
import net.minecraft.*;
import net.minecraft.server.MinecraftServer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import rail380.app.*;
import rail380.app.LocalStation.*;
import rail380.geometry.Route;
import rail380.server.Harmony;

/** Entry-point test of actual entity-move collision in a fresh Fabric world. */
public final class Probe implements FabricGameTest,class_2165 {
    private static final int[] SUITE=java.util.stream.IntStream.range(0,Circuit.STOPS)
        .filter(st->!Circuit.main(st)).toArray();
    private static final double STEP=.147, EPS=.00005;
    private class_4516 ctx;
    private MinecraftServer server;
    private class_3218 world;
    private class_3222 player;
    private class_2168 source;
    private Circuit circuit;
    private Fleet fleet;
    private Harmony harmony;
    private boolean hasGuide,planted;
    private Vec headroom,roofstone,below,preserved;
    private Point watchRoof;
    private int scenario,waitSince,totalSteps,blocked,maxParts,fixtureCount,regionalExits;
    private final Set<Long> forced=new HashSet<>(),required=new HashSet<>();
    private final StringBuilder reply=new StringBuilder();
    private record Vec(double x,double y,double z){}
    private record Trip(Walk walk,List<Point> points){}
    @Override public void method_43496(class_2561 msg){reply.append(msg.getString());}
    @Override public boolean method_9200(){return true;}
    @Override public boolean method_9201(){return false;}
    @Override public boolean method_9202(){return true;}
    private void log(String text){System.out.println("H380DISTRICT tick="+ctx.method_36045()+" "+text);}
    private static void need(boolean yes,String detail){if(!yes)throw new IllegalStateException(detail);}
    private static Object get(Object target,String member){
        try{
            Field f=target.getClass().getDeclaredField(member);f.setAccessible(true);
            return f.get(target);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    private String cmd(String in){return cmd(in,true);}
    private String cmd(String in,boolean expected){
        reply.setLength(0);
        try{
            int r=server.method_3734().method_9235().execute(in,source);
            log("/"+in+" => "+r+" "+reply);
            need((r==1)==expected,"wrong command result: "+in+" "+reply);
            return reply.toString();
        }catch(Exception e){throw new IllegalStateException("/"+in,e);}
    }
    private Vec vec(Route.Pose site,Point p){
        double a=Math.toRadians(site.yaw()),c=Math.cos(a),s=Math.sin(a);
        return new Vec(site.x()+p.x()*c-p.z()*s,site.y()+p.y(),site.z()+p.x()*s+p.z()*c);
    }
    private Point local(Route.Pose site){
        var v=Passenger.local(site,player.method_23317(),player.method_23318(),player.method_23321());
        return new Point(v.x(),v.y(),v.z());
    }
    private void teleport(Route.Pose site,Point p){
        Vec v=vec(site,p);
        player.method_5808(v.x(),v.y()+.0001,v.z(),(float)site.yaw(),0f);
        player.method_24830(true);
        player.field_6017=0;
    }
    private boolean move(Vec target){
        double dx=target.x()-player.method_23317(),dz=target.z()-player.method_23321();
        ++totalSteps;
        // Genuine Entity.move, including the production Fabric mixin and
        // Vanilla step selection. Repeated calls accelerate this headless fixture.
        player.method_5784(class_1313.values()[0],new class_243(dx,-.49,dz));
        return Math.abs(player.method_23317()-target.x())<EPS&&Math.abs(player.method_23321()-target.z())<EPS;
    }
    private void route(Route.Pose site,Trip trip){
        var pts=trip.points();
        teleport(site,pts.getFirst());
        need(move(vec(site,pts.getFirst())),"invalid fixture starting cell");
        Point old=pts.getFirst();
        for(Point p:pts.subList(1,pts.size())){
            int n=(int)Math.ceil(Math.hypot(p.x()-old.x(),p.z()-old.z())/STEP);
            double y0=player.method_23318();
            for(int k=1;k<=n;k++){
                double f=k/(double)n;
                Vec v=vec(site,new Point(old.x()+f*(p.x()-old.x()),p.y(),old.z()+f*(p.z()-old.z())));
                need(move(v),"player hit "+trip.walk()+" at "+local(site)+" while approaching "+p);
                double y=player.method_23318();
                need(Math.abs(y-y0)<.505,"lost floor or exceeded natural riser on "+trip.walk()+" at "+local(site));
                y0=y;
            }
            // Vanilla clips Y before moving horizontally. At a descending
            // tread it settles on the next input, just as gravity does in play.
            need(move(vec(site,p)),trip.walk()+" cannot settle at "+p);
            need(Math.abs(local(site).y()-p.y())<=.015,trip.walk()+" wrong real level "+local(site)+" expected "+p);
            old=p;
        }
    }
    private void belowGroundTicket(Route.Pose site,Layout layout){
        Point ticket=layout.anchor(Spot.TICKET), gate=layout.anchor(Spot.SECURITY);
        var inv=player.method_31548();
        inv.method_5447(0,new class_1799(class_1802.field_8687,1));
        var steps=new ArrayList<Point>(layout.walk(Walk.ACCESS));
        steps.add(new Point(ticket.x(),gate.y(),0));
        steps.add(new Point(ticket.x(),gate.y(),ticket.z()));
        steps.add(ticket);
        route(site,new Trip(Walk.ACCESS,steps));
        cmd("h380 buy 7");
        need(inv.method_5438(0).method_7947()==0&&player.method_5752().contains("h380.fare"),
             "underground kiosk did not issue real emerald fare");
        // Exact same gate x/z, on the street surface. The legitimate chat
        // purchase is global within this station; *validation* is level-specific.
        teleport(site,new Point(gate.x()-.17,-7,gate.z()));
        ticketTick();
        need(!player.method_5752().contains("h380.validated"),"wrong storey validated the fare");
        route(site,new Trip(Walk.ENTRY_TO_HALL,List.of(ticket,new Point(ticket.x(),gate.y(),ticket.z()),
                                                            new Point(ticket.x(),gate.y(),gate.z()),
                                                            new Point(gate.x()+.12,gate.y(),gate.z()))));
        ticketTick();
        route(site,new Trip(Walk.ENTRY_TO_HALL,List.of(new Point(gate.x()+.12,gate.y(),gate.z()),new Point(gate.x()-.17,gate.y(),gate.z()))));
        ticketTick();
        need(player.method_5752().contains("h380.validated"),"walking through underground gate did not validate fare");
        for(String tag:List.copyOf(player.method_5752()))if(tag.startsWith("h380."))player.method_5738(tag);
        log("UNDERGROUND FARE PASS street never validated, one emerald at actual kiosk charged, underground line validated");
    }
    private long simulatedSequence;
    private void ticketTick(){
        try{
            var booking=get(harmony,"booking");
            var tick=booking.getClass().getDeclaredMethod("tick",class_3222.class,class_3218.class,long.class,Service.class);
            tick.setAccessible(true);
            tick.invoke(booking,player,world,++simulatedSequence,fleet.train(0));
        }catch(ReflectiveOperationException e){throw new IllegalStateException("mock player's production ticket tick",e);}
    }

    private void physicalScreenNegative(Route.Pose site,Layout layout){
        // Exactly in the gap-free mid-section of the wall. This is a permanent
        // partition independent of a parked train or powered gate state.
        Point p=layout.anchor(Spot.PLATFORM_0);
        teleport(site,new Point(4.9,p.y(),0));
        boolean clear=true;
        for(int i=1;i<=25;i++){
            if(!move(vec(site,new Point(4.9-.145*i,p.y(),0)))){clear=false;break;}
        }
        need(!clear&&local(site).x()>2.14&&local(site).x()<2.65,
                "could pass through solid track safety partition "+local(site));
        blocked++;
    }
    private static long key(int x,int z){return ((long)x<<32)|(z&0xffffffffL);}
    private void reserve(Vec v){
        int x=((int)Math.floor(v.x()))>>4,z=((int)Math.floor(v.z()))>>4;
        long k=key(x,z);
        if(required.add(k)&&world.method_17988(x,z,true))forced.add(k);
    }
    private void release(){
        for(long k:forced)world.method_17988((int)(k>>32),(int)k,false);
        forced.clear();required.clear();
    }
    private void warm(Route.Pose site,List<Point> points){
        var a=points.getFirst();reserve(vec(site,a));
        for(var b:points.subList(1,points.size())){
            int n=Math.max(1,(int)Math.ceil(Math.hypot(b.x()-a.x(),b.z()-a.z())/3.0));
            for(int k=1;k<=n;k++){
                double f=k/(double)n;
                reserve(vec(site,new Point(a.x()+(b.x()-a.x())*f,b.y(),a.z()+(b.z()-a.z())*f)));
            }
            a=b;
        }
    }
    private boolean loaded(){
        for(long k:required)if(!world.method_37116(class_1923.method_8331((int)(k>>32),(int)k)))return false;
        return true;
    }
    private class_2338 block(Vec v){
        return new class_2338((int)Math.floor(v.x()),(int)Math.floor(v.y()),(int)Math.floor(v.z()));
    }
    private String material(Vec v){
        return class_7923.field_41175.method_10221(world.method_8320(block(v)).method_26204()).toString();
    }
    private void set(Vec v,String id){
        var k=class_7923.field_41175.method_10223(class_2960.method_60655("minecraft",id));
        need(world.method_8652(block(v),k.method_9564(),2),"could not prepare "+id+" at "+block(v));
        need(material(v).equals("minecraft:"+id),"fixture voxel did not materialize");
    }
    private void designTerrainFixture(Route.Pose site,Layout l){
        Point a=l.anchor(Spot.FORECOURT);
        headroom=vec(site,new Point(a.x(),a.y()+.84,0));
        below=vec(site,new Point(a.x(),l.anchor(Spot.SECURITY).y()<-7?-14.4:-3.10,0));
        preserved=vec(site,new Point(a.x(),1.89,l.bounds().z1()+8.5));
        var roof=l.clearances().stream().filter(v->v.x0()>57 && v.top()-v.floor()>.55)
            .max(Comparator.comparingDouble(Clearance::top)).orElseThrow();
        double x=(roof.x0()+roof.x1())*.5,z=(roof.z0()+roof.z1())*.5;
        watchRoof=new Point(x,Math.min(a.y(),roof.top()-3.6),z);
        roofstone=vec(site,new Point(x,roof.top()-.28,z));
        if(l.index()==6&&l.walk(Walk.PUBLIC_GALLERY).stream().anyMatch(w->w.x()<0&&w.y()>13)){
            // The rail-pavilion floor is several chunks from the former
            // forecourt fixture. Verify real access where it crosses the line.
            headroom=vec(site,new Point(-25.4,14.92,11.05));
            preserved=vec(site,new Point(-32.2,14.92,11.05));
            watchRoof=new Point(-25.4,13.91,6.05);
        }
        for(Vec v:List.of(headroom,below,preserved,roofstone))reserve(v);
    }
    static List<List<Point>> visits(int station){
        return switch(station){
            case 6->List.of(List.of(new Point(112.99,-7,0),new Point(112.99,-7,22.54)));
            case 13->List.of(List.of(town(145,0),town(145,-11.45)));
            case 14->List.of(List.of(town(126.5,0),town(126.5,-7.33)));
            case 15->List.of(List.of(town(63.9,0),town(63.9,8),town(66.63,8)));
            case 17->List.of(List.of(town(64,0),town(83.41,0),town(83.41,5.31)));
            case 18->List.of(List.of(town(111.22,14.3),town(99,14.3),town(99,16.88)));
            case 20->List.of(List.of(town(111.39,0),town(119.42,0),town(119.42,-7.81)));
            case 21->List.of(List.of(town(104,1.24),town(114,1.24),town(114,5.12)), List.of(town(111,-14),town(111,-23.61)));
            case 22->List.of(List.of(town(177.3,0),town(177.3,8.42)));
            default->List.of();
        };
    }
    private static Point town(double x,double z){return new Point(x,1.11,z);}
    private List<List<Point>> ornamentalTrails(Layout l){
        var gallery=l.walk(Walk.PUBLIC_GALLERY);
        return switch(l.index()+1){
            case 7,16,19->List.of(gallery);
            default->visits(l.index()+1);
        };
    }
    private void prepare(){
        release();
        int st=SUITE[scenario];var site=circuit.site(st);var l=circuit.layout(st);
        for(Walk w:Walk.values())warm(site,l.walk(w));
        for(var osm:ornamentalTrails(l))warm(site,osm);
        for(var room:l.rooms())warm(site,List.of(room.threshold(),room.inside()));
        reserve(vec(site,new Point(5,1.11,0)));
        reserve(vec(site,l.anchor(Spot.ENTRY)));
        designTerrainFixture(site,l);
        // No observer near the new station until its voxel assertions are
        // planted, otherwise one could create artificial edits to finished work.
        planted=false;
        waitSince=(int)ctx.method_36045();
    }
    private void step(){
        if(!loaded()){
            need(ctx.method_36045()-waitSince<1050,"fixture chunks did not become resident");
            ctx.method_36003(1,this::step);return;
        }
        int st=SUITE[scenario];var site=circuit.site(st);var l=circuit.layout(st);
        if(!planted){
            set(headroom,"stone");set(roofstone,"stone");set(below,"stone");set(preserved,"oak_log");
            planted=true;teleport(site,watchRoof);
            waitSince=(int)ctx.method_36045();
            ctx.method_36003(1,this::step);return;
        }
        if(!material(headroom).equals("minecraft:air")||!material(roofstone).equals("minecraft:air")){
            need(ctx.method_36045()-waitSince<195,"unremoved station rocks "+circuit.name(st)+
                 " headroom "+material(headroom)+" roof peak "+material(roofstone));
            ctx.method_36003(1,this::step);return;
        }
        need(material(below).equals("minecraft:stone")&&material(preserved).equals("minecraft:oak_log"),
             "district excavated outside its intended useful volume "+circuit.name(st));
        log("TERRAIN PASS high eave and public headroom cleared, below-grade rock and off-footprint oak retained");
        int was=totalSteps;
        for(Walk w:Walk.values()){
            route(site,new Trip(w,l.walk(w)));
            if(w==Walk.PUBLIC_GALLERY){
                var gift=new StationPrint();
                double x=player.method_23317(),y=player.method_23318(),z=player.method_23321();
                for(int k=0;k<20;k++)gift.tick(circuit,x,y,z,true,false);
                need(gift.glint()&&gift.card()==null,"no optional local print on this real landing "+st+" "+local(site));
                for(int k=0;k<10;k++)gift.tick(circuit,x,y,z,true,true);
                need(gift.card()!=null&&gift.card().number()==st+1,"wrong souvenir for actual route "+st);
                gift.tick(circuit,x,y,z,true,false);
                need(gift.card()==null,"souvenir did not dismiss");
                log("PRINT PASS "+(st+1)+" real landing, optional client state dismissed");
            }
        }
        for(Walk w:List.of(Walk.ACCESS,Walk.PUBLIC_GALLERY,Walk.STREET_TERRACE))
            route(site,new Trip(w,l.walk(w).reversed()));
        for(var osm:ornamentalTrails(l)){
            route(site,new Trip(Walk.PUBLIC_GALLERY,osm));
            route(site,new Trip(Walk.PUBLIC_GALLERY,osm.reversed()));
            log("ORNAMENT PASS "+(st+1)+" "+osm.getLast());
        }
        need(l.rooms().size()==2,"missing walk-in rooms");
        for(int i=0;i<2;i++){
            var room=l.rooms().get(i);
            Point start=i==0?l.anchor(Spot.WAITING):st==5?l.anchor(Spot.EXIT):new Point(21,1.11,-11.1);
            route(site,new Trip(i==0?Walk.ENTRY_TO_HALL:Walk.WEST_TO_EXIT,List.of(start,room.threshold(),room.inside(),room.threshold(),start)));
            log("OCCUPIED ROOM "+(st+1)+" "+room.use()+" round trip");
        }
        for(var device:StationInteriors.devices(l)){
            var a=device.approach();var t=device.center();
            // Eye direction targets a real opaque fixture face from the
            // position just reached by a regular Vanilla player body.
            var r=l.rooms().get(device.wing());
            var start=device.wing()==0?l.anchor(Spot.WAITING):StationAccess.below(l)?l.anchor(Spot.EXIT):new Point(21,1.11,-11.1);
            route(site,new Trip(Walk.ENTRY_TO_HALL,List.of(start,r.threshold(),a)));
            var actor=local(site);
            var f=new Passenger.Place(actor.x(),actor.y(),actor.z());
            double y=f.y()+1.62,dx=t.x()-f.x(),dy=t.y()-y,dz=t.z()-f.z();
            var hit=StationInteriors.pick(l,f,y,dx,dy,dz);
            need(hit!=null&&hit.device().equals(device),"fixture could not be used "+device);
            need(StationInteriors.response(hit,fleet,st).contains(device.service().label()),"wrong fixture result");
            need(StationInteriors.pick(l,new Passenger.Place(f.x(),f.y()+3,f.z()),y+3,dx,dy,dz)==null,"wrong floor fixture");
            need(StationInteriors.pick(l,f,y,dx,dy,-dz)==null,"wrong facing fixture");
            fixtureCount++;
        }
        var e=ExitGate.small(l);
        route(site,new Trip(Walk.WEST_TO_EXIT,List.of(new Point(e.x()-1.5,e.y(),e.z()),new Point(e.x()+1.5,e.y(),e.z()))));
        for(int s:new int[]{-1,1}){
            double z=e.z()+s*(e.width()+.21);
            var q=new Point(e.x()-(StationAccess.below(l)?3.8:1.6),e.y(),z);
            teleport(site,q);
            boolean stopped=false;
            for(double x=q.x();x<=e.x()+.1;x+=STEP){
                if(!move(vec(site,new Point(x,e.y(),z)))){stopped=true;break;}
            }
            need(stopped,"no physical exit jamb "+st+" / "+s);
        }
        regionalExits++;
        log("ROOM FIXTURE + EXIT GATE PASS "+(st+1)+" "+StationInteriors.devices(l).stream().map(d->d.service().label()).toList());
        if(st==5)belowGroundTicket(site,l);
        physicalScreenNegative(site,l);
        teleport(site,l.anchor(Spot.FORECOURT));
        cmd("h380 hall");
        need(Math.abs(local(site).x()-l.anchor(Spot.ENTRY).x())<.004&&
             Math.abs(local(site).y()-l.anchor(Spot.ENTRY).y())<.012&&
             Math.abs(local(site).z()-l.anchor(Spot.ENTRY).z())<.004,"hall didn't reach new station's real entry");
        cmd("h380 plaza");
        need(Math.abs(local(site).x()-l.anchor(Spot.FORECOURT).x())<.004&&
             Math.abs(local(site).y()-l.anchor(Spot.FORECOURT).y())<.012&&
             Math.abs(local(site).z()-l.anchor(Spot.FORECOURT).z())<.004,"plaza didn't reach new station's real yard");
        maxParts=Math.max(maxParts,l.boxes().size());
        if(hasGuide){
            Point before=local(site);
            int clock=fleet.clock(0),ticketTags=player.method_5752().size();
            for(String name:new String[]{"h380 guide", "h380 guide "+(st+1)}){
                String guide=cmd(name);
                need(guide.contains(l.design().title())&&guide.contains(l.design().description())&&
                     guide.contains("1 站台")&&guide.contains("2 站台"),"guide missed this real station design "+st);
            }
            need(before.equals(local(site))&&clock==fleet.clock(0)&&ticketTags==player.method_5752().size(),
                    "information-only guide moved the player, changed phase, or touched ticket tags");
        }
        log("WALK PASS "+circuit.name(st)+" / "+l.design().title()+" "+(totalSteps-was)+" actual moves; solid screen blocked; official hall/plaza anchors");
        if(++scenario<SUITE.length){prepare();ctx.method_36003(1,this::step);return;}
        release();
        need(fixtureCount==40&&regionalExits==20,"branch fixture/gate coverage");
        log("PASS ALL: ROOM DEVICES "+fixtureCount+" and "+regionalExits+" physical exit gates");
        log("PASS ALL: DISTRICTS "+SUITE.length+" stations, "+totalSteps+" actual moves, "+blocked+" solid safety partitions, "+maxParts+" peak tested boxes");
        ctx.method_36036();
    }
    @class_6302(method_35936=FabricGameTest.EMPTY_STRUCTURE,method_35932=7300)
    public void probe(class_4516 c){
        ctx=c;world=c.method_35943();server=world.method_8503();
        Harmony mod=FabricLoader.getInstance().getEntrypoints("main",ModInitializer.class).stream()
             .filter(Harmony.class::isInstance).map(Harmony.class::cast).findFirst().orElseThrow();
        player=c.method_51891();player.method_7336(class_1934.field_9220);player.method_5875(true);
        player.method_5808(40.5,82,40.5,0,0);
        source=player.method_5671().method_9206(2).method_36321(this);
        cmd("h380 demo a");cmd("h380 pause");
        harmony=mod;fleet=(Fleet)get(mod,"fleet");
        circuit=fleet.route;
        hasGuide=server.method_3734().method_9235().getRoot().getChild("h380").getChild("guide")!=null;
        need(hasGuide,"missing station guide command");
        if(hasGuide){
            String list=cmd("h380 guide all");
            for(int i=0;i<Circuit.STOPS;i++)
                need(list.contains((i+1)+" "+circuit.name(i)),"guide all missed fare code "+(i+1));
            log("GUIDE index verified all 23 physical stations");
        }
        need(circuit.layout(5).anchor(Spot.SECURITY).y()<-7
             &&circuit.layout(6).bounds().y1()>55,"not the spatial station integration build");
        prepare();c.method_36003(1,this::step);
    }
}
