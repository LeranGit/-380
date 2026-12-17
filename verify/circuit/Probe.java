package circuitcheck;

import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.*;
import net.minecraft.server.MinecraftServer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import rail380.app.*;
import rail380.geometry.Route;
import rail380.server.Harmony;

/** Disposable server GameTest only. Reflection may move the test schedule, never builds or clears blocks. */
public final class Probe implements FabricGameTest,class_2165 {
    private Harmony mod;
    private class_4516 ctx;
    private class_3218 world;
    private class_3222 p;
    private MinecraftServer server;
    private class_2168 src;
    private Fleet fleet;
    private Service train;
    private int stage,entered,scenario;
    private double still, playerHolding=Double.NaN;
    private final Set<Long> forced=new HashSet<>();
    private final StringBuilder reply=new StringBuilder();
    private class_2338 body,pan,side,rock,tree,hall;
    private final String[] scenarioNames={"SMALL 6.364km", "MAIN Anqing West", "BALLOON south", "BALLOON north"};
    @Override public void method_43496(class_2561 text){reply.append(text.getString());}
    @Override public boolean method_9200(){return true;}
    @Override public boolean method_9201(){return false;}
    @Override public boolean method_9202(){return true;}
    private void log(String text){System.out.println("H380CIRCUIT tick="+ctx.method_36045()+" "+text);}
    private static void require(boolean condition,String detail){if(!condition)throw new IllegalStateException(detail);}
    private static Object get(Object obj,String name){
        try {Field f=obj.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(obj);}
        catch(ReflectiveOperationException e){throw new IllegalStateException("test accessor "+name,e);}
    }
    private static void invoke(Object obj,String name){
        try {Method m=obj.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(obj);}
        catch(ReflectiveOperationException e){throw new IllegalStateException("test accessor "+name,e);}
    }
    private String command(String message){
        reply.setLength(0);
        try{
            int result=server.method_3734().method_9235().execute(message,src);
            log("/"+message+" => "+result+" "+reply);
            require(result==1,"command failed /"+message+": "+reply);
            return reply.toString();
        }catch(Exception ex){throw new IllegalStateException("/"+message,ex);}
    }
    private void refresh(){
        fleet=(Fleet)get(mod,"fleet");
        require(fleet!=null,"/h380 demo a did not select the circuit");
        train=fleet.train(0);
        require(train.route instanceof Circuit.Path&&train.motion()!=null,"not a real circuit service");
    }
    private void phase(int newPhase){
        int[] phases=(int[])get(fleet,"phases");
        int delta=newPhase-phases[0];
        for(int i=0;i<phases.length;i++)phases[i]=Circuit.phase(phases[i]+delta);
        invoke(fleet,"sync");
        require(fleet.clock(0)==Circuit.phase(newPhase),"test phase move failed");
    }
    private int timeAt(int call,double g){
        int best=0;
        double e=Double.POSITIVE_INFINITY;
        for(int k=0;k<Circuit.duration(call);k++){
            double d=Math.IEEEremainder(Circuit.nose(call,k)-g,Circuit.LENGTH);
            if(Math.abs(d)<e){e=Math.abs(d);best=k;}
        }
        require(e<4,"failed to initialize route curve scenario "+g+"/"+e);
        return Circuit.departure(call)+best;
    }
    private Route.Pose pose(double d){return train.route.at(train.nose()-d);}
    private class_2338 block(Route.Pose q,double lateral,int height){
        double a=Math.toRadians(q.yaw());
        return new class_2338((int)Math.floor(q.x()+Math.cos(a)*lateral),
             (int)Math.floor(q.y())+height,(int)Math.floor(q.z()+Math.sin(a)*lateral));
    }
    private static long key(int x,int z){return ((long)x<<32)|(z&0xffffffffL);}
    private void ensure(int x,int z){
        long k=key(x,z);
        if(!forced.contains(k)&&world.method_17988(x,z,true))forced.add(k);
    }
    private void finishForces(){
        for(long k:forced)world.method_17988((int)(k>>32),(int)k,false);
        forced.clear();
    }
    private void warm(){
        for(int d=-214;d<=142;d+=8){
            Route.Pose q=pose(d);
            for(double l:new double[]{-5,0,5}){
                var b=block(q,l,0);ensure(b.method_10263()>>4,b.method_10260()>>4);
            }
        }
    }
    private boolean loaded(class_2338 b){
        return world.method_37116(class_1923.method_8331(b.method_10263()>>4,b.method_10260()>>4));
    }
    private boolean terrainReady(){
        for(int d=-205;d<=137;d+=8)for(double l:new double[]{-5,0,5})
            if(!loaded(block(pose(d),l,0)))return false;
        return true;
    }
    private void set(class_2338 b,String material){
        require(loaded(b),"fixture tried to write unloaded block "+b);
        var type=class_7923.field_41175.method_10223(class_2960.method_60655("minecraft",material));
        if(!read(b).equals("minecraft:"+material))
            require(world.method_8652(b,type.method_9564(),2),"could not set "+material+" at "+b);
        require(read(b).equals("minecraft:"+material),"readback failed "+b);
    }
    private String read(class_2338 b){
        require(loaded(b),"fixture tried to read unloaded block "+b);
        return class_7923.field_41175.method_10221(world.method_8320(b).method_26204()).toString();
    }
    private void placePlayer(Route.Pose q,double lateral,double height){
        double a=Math.toRadians(q.yaw());
        p.method_5808(q.x()+Math.cos(a)*lateral,q.y()+height,q.z()+Math.sin(a)*lateral,0,0);
        p.field_6017=0;
    }
    private void waitStage(int next){stage=next;entered=(int)ctx.method_36045();}
    private double advanced(){return Math.IEEEremainder(still-train.nose(),Circuit.LENGTH);}
    private boolean running(){return train.state()==Service.State.RUNNING && !fleet.held(0);}
    private String why(){return String.valueOf(get(mod,"holdReason"));}
    private String coord(class_2338 b){return "("+b.method_10263()+" "+b.method_10264()+" "+b.method_10260()+")";}
    private void waitOrFail(int ticks,String label){
        if(ctx.method_36045()-entered>ticks)throw new IllegalStateException(
            scenarioNames[scenario]+" "+label+" state="+train.state()+" hold="+why()+" phase="+fleet.clock(0)+
            " nose="+train.nose()+" advancement="+advanced());
    }
    private int station(){return scenario==0?4:Circuit.STOPS-1;}
    private void prepare(){
        if(fleet.running())command("h380 pause");
        finishForces();
        if(scenario<=1) phase(Circuit.departure(Circuit.call(station(),0))+99);
        else {
            int call=scenario==2?Circuit.STOPS-1:Circuit.CALLS-1;
            double join=scenario==2?Circuit.HALF+Circuit.L:Circuit.L;
            // A front guard straddles the balloon / straight seam; the rear is still on the curve.
            phase(timeAt(call,join+26.4));
            require(Circuit.axisLane(train.nose())<0,"balloon fixture is on a straight");
        }
        log("SCENARIO "+scenarioNames[scenario]+" chainage="+train.nose()+" phase="+fleet.clock(0));
        still=train.nose();
        // Stay out of the station survey radius until its initial obstacle is installed.
        placePlayer(pose(0),scenario<=1?450:31,12);
        warm();
        if(scenario<=1){
            Route.Pose at=fleet.route.site(station());
            hall=block(at,scenario==0?28:42,3);
            ensure(hall.method_10263()>>4,hall.method_10260()>>4);
        }
        waitStage(0);
    }
    private boolean hold(class_2338 q,String name){
        if(!fleet.held(0)){waitOrFail(60,"expected protected "+name+" "+q);return false;}
        String why=why();
        if(!why.contains("保护方块")||!why.contains(coord(q))){
            waitOrFail(60,"expected precise protected "+name+" "+q);return false;
        }
        require(why.contains("C3801")&&why.contains("minecraft:chest"),"incorrect train/block reason "+why);
        require(Math.abs(advanced())<1e-6,"crossed protected voxel before holding");
        require(read(q).equals("minecraft:chest"),"protected fixture destroyed "+q);
        require(command("h380 status").contains(why),"status omitted concrete hold cause");
        require(command("h380 terrain status").contains(why),"terrain status omitted focused train hold");
        log("PROTECTED "+name+" "+why);
        return true;
    }
    @class_6302(method_35936=FabricGameTest.EMPTY_STRUCTURE,method_35932=1900)
    public void probe(class_4516 ctx){
        this.ctx=ctx;world=ctx.method_35943();server=world.method_8503();
        mod=FabricLoader.getInstance().getEntrypoints("main",ModInitializer.class).stream()
              .filter(Harmony.class::isInstance).map(Harmony.class::cast).findFirst().orElseThrow();
        p=ctx.method_51891();p.method_7336(class_1934.field_9220);p.method_5875(true);
        p.method_5808(40.5,82,40.5,0,0);
        src=p.method_5671().method_9206(2).method_36321(this);
        require(!command("h380 demo a").contains("等待前方区块"),"stale alarm before first survey");
        refresh();
        require(Circuit.STOPS==23&&Circuit.TRAINS==27&&get(mod,"site")!=null,"wrong circuit size or no earthworks");
        require(Circuit.center(4)-Circuit.center(3)==6364||Circuit.center(4)-Circuit.center(3)==6363,"wrong station spacing");
        prepare();
        ctx.method_36003(1,this::step);
    }
    // Register a real, rotated Mojang house piece in this throwaway flat world.
    // Its one wall block is placed on the sweep; the neighbouring cells remain
    // air so that the hold reason, restore and allowed edit are unambiguous.
    class_2338 house;
    void registerHouse(class_2338 cell){
        String id="village/plains/houses/plains_small_house_1";
        var manager=world.method_14183();
        var template=manager.method_15094(class_2960.method_60655("minecraft",id)).orElseThrow();
        var material=class_7923.field_41175.method_10223(class_2960.method_60655("minecraft","oak_planks"));
        var rotation=class_2470.field_11463;
        var o=new class_2338(0,0,0);
        var info=template.method_16445(o,new class_3492().method_15123(rotation),material).getFirst();
        var origin=cell.method_10059(info.comp_1341());
        var element=class_3784.method_30425("minecraft:"+id).apply(class_3785.class_3786.field_16687);
        var piece=new class_3790(manager,element,origin,1,rotation,element.method_16628(manager,origin,rotation),class_9822.field_52237);
        var village=world.method_30349().method_30530(class_7924.field_41246).method_31140(class_7058.field_37187);
        var pos=new class_1923(cell);
        var section=class_4076.method_18682(cell);
        var chunk=world.method_8497(cell.method_10263()>>4,cell.method_10260()>>4);
        var start=new class_3449(village,pos,0,new class_6624(List.of(piece)));
        var access=world.method_27056();
        access.method_26976(section,village,start,chunk);
        access.method_26973(section,village,pos.method_8324(),chunk);
        require(access.method_57560(cell,class_7045.field_37045)==start,"fixture not registered");
        log("REGISTER real rotated template "+id+" wall "+cell);
    }
    private void step(){
        switch(stage){
            case 0 -> {
                if(!terrainReady() || scenario<=1&&!loaded(hall)){waitOrFail(270,"fixture chunks not loaded");break;}
                if(scenario<=1){set(hall,"stone");placePlayer(pose(0),31,12);}
                command("h380 go");
                waitStage(1);
            }
            case 1 -> {
                if(!running()||advanced()<1.5){waitOrFail(180,"train failed cold start");break;}
                still=train.nose();
                rock=block(pose(6),0,2);tree=block(pose(9),-1,1);
                body=block(pose(19),0,2);side=block(pose(15),4.15,2);
                set(rock,"stone");set(tree,"oak_log");set(side,"chest");set(body,"chest");
                waitStage(2);
            }
            case 2 -> {
                if(!hold(body,"body"))break;
                require(read(rock).equals("minecraft:air")&&read(tree).equals("minecraft:air"),"did not remove natural rock/log in moving path");
                require(read(side).equals("minecraft:chest"),"off-path chest removed");
                house=body;
                set(house,"oak_planks");
                registerHouse(house);
                waitStage(21);
            }
            case 21 -> {
                require(!running()&&advanced()==0&&why().contains("oak_planks")&&read(house).equals("minecraft:oak_planks"),"default house protection: "+why());
                set(house,"spruce_planks");
                command("h380 terrain village");waitStage(22);
            }
            case 22 -> {
                require(!running()&&advanced()==0&&why().contains("spruce_planks")&&read(house).equals("minecraft:spruce_planks"),"substituted house block: "+why());
                set(house,"oak_planks");
                waitStage(3);
            }
            case 3 -> {
                if(!running()||advanced()<=0){waitOrFail(6,"cleared body chest did not resume");break;}
                still=train.nose();
                require(read(house).equals("minecraft:air"),"matching wall unchanged");
                log("VILLAGE RING PASS "+scenarioNames[scenario]+" "+coord(house));
                command("h380 terrain protect");
                if(scenario<=1){
                    pan=block(pose(11),0,5);set(pan,"chest");waitStage(4);
                } else {
                    waitStage(8);
                }
            }
            case 4 -> {
                if(!hold(pan,"pantograph"))break;
                set(pan,"air");waitStage(5);
            }
            case 5 -> {
                if(!running()||advanced()<=0){waitOrFail(6,"cleared pantograph did not resume");break;}
                still=train.nose();
                if(scenario==0){
                    placePlayer(pose(1.7),0,.19);waitStage(6);
                }else waitStage(8);
            }
            case 6 -> {
                if(!fleet.held(0)||!why().contains("等待玩家")){
                    require(!Double.isFinite(playerHolding),"train restarted despite player still in path");
                    waitOrFail(8,"mock player did not stop the train");break;
                }
                require(advanced()<=1.75&&why().contains("C3801"),"train crossed mock player's chainage: "+why());
                if(!Double.isFinite(playerHolding)){playerHolding=train.nose();break;}
                require(Math.abs(train.nose()-playerHolding)<1e-6,"not stationary while the player remains in the path");
                log("PLAYER stopped after "+String.format(Locale.ROOT,"%.2f m",advanced())+" of the 1.70 m approach: "+why());
                placePlayer(pose(0),31,12);waitStage(7);
            }
            case 7 -> {
                if(!running()||advanced()<=0){waitOrFail(6,"cleared player did not resume");break;}
                waitStage(8);
            }
            case 8 -> {
                double progress=Math.IEEEremainder(train.nose()-projection(side),Circuit.LENGTH);
                // Check actual passage past the protected edge, not merely one moving tick.
                if(progress>=-1.5){
                    waitOrFail(70,"did not physically pass off-path chest");break;
                }
                require(read(side).equals("minecraft:chest"),"off-path chest lost after passage");
                if(scenario<=1&&!read(hall).equals("minecraft:air")){
                    // Move observer to the exact approach and let normal observer-driven work see the spot.
                    p.method_5808(hall.method_10263()+.5,hall.method_10264()+7,hall.method_10260()+.5,0,0);
                    waitOrFail(120,"observer station did not clear natural block");break;
                }
                log("PASS SCENE "+scenarioNames[scenario]);
                if(++scenario<scenarioNames.length){prepare();break;}
                scenario=3;
                command("h380 pause");
                int savedPhase=fleet.clock(0);double savedNose=train.nose();
                invoke(mod,"save");
                try{
                    Path file=(Path)get(mod,"file");
                    byte[] bytes=Files.readAllBytes(file);
                    Fleet loaded=Fleet.restore(bytes);
                    require(!loaded.running()&&Fleet.earth(bytes)&&loaded.clock(0)==savedPhase&&
                          loaded.train(0).nose()==savedNose,"save did not preserve pause, terrain and phase");
                    invoke(mod,"load");refresh();
                    require(!fleet.running()&&fleet.clock(0)==savedPhase&&train.nose()==savedNose,"runtime reload mismatch");
                }catch(Exception e){throw new IllegalStateException("pause save/reload",e);}
                log("SAVE PAUSE AND FULL RELOAD at phase "+savedPhase);
                still=train.nose();
                waitStage(9);
            }
            case 9 -> {
                require(!fleet.running()&&Math.abs(advanced())<1e-9,"reload advanced a paused consist");
                if(ctx.method_36045()-entered<4)break;
                command("h380 go");waitStage(10);
            }
            case 10 -> {
                if(!running()||advanced()<=0){waitOrFail(200,"reloaded consist did not resume");break;}
                finishForces();
                log("PASS ALL: NEW DEMO, SMALL AND MAIN STATIONS, TWO BALLOON SEAMS, ROCK, TREE, BODY, PANTOGRAPH, SIDE, PLAYER, SAVE/RELOAD");
                ctx.method_36036();return;
            }
        }
        ctx.method_36003(1,this::step);
    }
    private double projection(class_2338 q){
        double best=Double.POSITIVE_INFINITY,g=train.nose();
        for(int d=-48;d<=48;d++){
            var a=pose(d);
            double dist=Math.hypot(a.x()-(q.method_10263()+.5),a.z()-(q.method_10260()+.5));
            if(dist<best){best=dist;g=train.nose()-d;}
        }
        return g;
    }
}
