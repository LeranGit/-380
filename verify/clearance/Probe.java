package check;
import java.lang.reflect.Field;
import java.util.*;
import net.minecraft.*;
import net.minecraft.server.MinecraftServer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import rail380.server.Harmony;
import rail380.app.Service;
import rail380.app.Line;
import rail380.app.Earthworks;
public final class Probe implements FabricGameTest, class_2165 {
    Harmony mod; class_4516 ctx; class_3218 world; class_3222 p; MinecraftServer server; class_2168 src;
    Service t,u; double initial; int t0=-1; StringBuilder reply=new StringBuilder();
    class_2338 corner,far,main,rival,stone,tree;
    public void method_43496(class_2561 text){reply.append(text.getString());}
    public boolean method_9200(){return true;} public boolean method_9201(){return false;} public boolean method_9202(){return true;}
    void note(String s){System.out.println("H380CHECK tick="+ctx.method_36045()+" "+s);}
    void must(boolean v,String why){if(!v)throw new IllegalStateException(why);}
    Object member(String name){
        try{Field f=Harmony.class.getDeclaredField(name); f.setAccessible(true);return f.get(mod);}catch(Exception e){throw new RuntimeException(e);}
    }
    String command(String s){
        reply.setLength(0);
        try{int n=server.method_3734().method_9235().execute(s,src); note("/"+s+" => "+n+" "+reply);must(n==1,"Command failed: /"+s+" "+reply);return reply.toString();}
        catch(Exception e){throw new RuntimeException(e);}
    }
    class_2338 ahead(Service service,int d,int offset,int height){
        var pose=service.route.at(service.nose()+d);
        return new class_2338((int)Math.floor(pose.x())+offset,(int)Math.floor(pose.y())+height,(int)Math.floor(pose.z()));
    }
    void place(class_2338 pos,String id){
       must(world.method_37116(class_1923.method_8331(pos.method_10263()>>4,pos.method_10260()>>4)), "target chunk not loaded "+pos);
       boolean ok=world.method_8652(pos,class_7923.field_41175.method_10223(class_2960.method_60655("minecraft",id)).method_9564(),2);
       note("put "+id+" @ "+pos+" ok="+ok);
       must(ok,"set failed "+id+" "+pos);
    }
    String read(class_2338 pos){return class_7923.field_41175.method_10221(world.method_8320(pos).method_26204()).toString();}
    void status(){
       note("nose="+t.nose()+" mate="+u.nose()+" state="+t.state()+" pilot="+t.pilot().ticks()+" hold="+member("holdReason"));
       command("h380 status");
    }
    @class_6302(method_35936=FabricGameTest.EMPTY_STRUCTURE,method_35932=2800)
    public void probe(class_4516 ctx){
        this.ctx=ctx; world=ctx.method_35943();server=world.method_8503();
        mod=FabricLoader.getInstance().getEntrypoints("main",ModInitializer.class).stream().filter(Harmony.class::isInstance).map(Harmony.class::cast).findFirst().orElseThrow();
        note("worldReady="+(member("world")!=null)+" mod="+mod);
        p=ctx.method_51891(); p.method_7336(class_1934.field_9220);
        p.method_5875(true);p.method_5808(40.5,82.0,40.5,0,0);
        src=p.method_5671().method_9206(2).method_36321(this);
        command(Boolean.getBoolean("h380.original")?"h380 demo a":"h380 classic a");t=(Service)member("train");u=(Service)member("mate");initial=t.nose();
        note("start="+initial+" player="+p.method_23317()+","+p.method_23318()+","+p.method_23321()+" route="+t.line);
        ctx.method_36003(1,this::step);
    }
    int stage=0,mark=-1;
    class_2338 high,roof,other;
    final List<int[]> forced=new ArrayList<>();
    double before;
    void warm(){
        // The test, never the shipping mod, warms an extra stretch so that
        // the removal check is independent of asynchronous terrain creation.
        for(var tr:List.of(t,u))for(int d=-16;d<=144;d+=8){
            var b=ahead(tr,d,0,0);
            int cx=b.method_10263()>>4,cz=b.method_10260()>>4;
            if(world.method_17988(cx,cz,true))forced.add(new int[]{cx,cz});
        }
    }
    boolean warmEnough(){
        for(var tr:List.of(t,u))for(int d=-6;d<=120;d+=4)for(int side:new int[]{-7,0,7}){
            var b=ahead(tr,d,side,0);
            if(!world.method_37116(class_1923.method_8331(b.method_10263()>>4,b.method_10260()>>4)))return false;
        }
        return true;
    }
    void checkHold(String label,class_2338 b,String block){
        String reason=String.valueOf(member("holdReason"));
        String where="("+b.method_10263()+" "+b.method_10264()+" "+b.method_10260()+")";
        must(t.state()==Service.State.BUFFERING&&u.state()==Service.State.BUFFERING,"both trains must wait");
        must(t.nose()==before && u.nose()==before,"an occupied row was crossed");
        must(read(b).equals("minecraft:"+block),"protected block was modified");
        must(reason.startsWith(label+" ") && reason.contains("minecraft:"+block) && reason.contains(where),"bad reason: "+reason);
        String status=command("h380 status");
        must(status.contains(reason) && !status.contains("施工受阻"),"status dropped reason or mixed in other work");
        must(command("h380 terrain status").contains(reason),"terrain status dropped reason");
    }
    void moved(String what){
        must(t.state()==Service.State.RUNNING&&u.state()==Service.State.RUNNING&&t.nose()>before
                && t.nose()==u.nose()&&member("holdReason").equals(""),what+" "+member("holdReason"));
        before=t.nose();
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
        must(access.method_57560(cell,class_7045.field_37045)==start,"fixture not registered");
        note("REGISTER real rotated template "+id+" wall "+cell);
    }
    void step(){
        int k=(int)ctx.method_36045();
        switch(stage){
            case 0 -> {
                if(k==1){
                    status();
                    if(t.state()==Service.State.BUFFERING)must(String.valueOf(member("holdReason")).contains("等待区块加载"),"empty cold world blamed on obstacle");
                }
                if(t.nose()>initial+18&&t.state()==Service.State.RUNNING){
                    note("EMPTY MOVED");status();warm();
                    before=t.nose();main=ahead(t,18,0,2);place(main,"chest");stage=1;
                }
            }
            case 1 -> {
                if(mark<0){checkHold("C3801",main,"chest");mark=k;}
                if(warmEnough()){
                    checkHold("C3801",main,"chest");place(main,"air");stage=2;
                }
            }
            case 2 -> {
                moved("primary should resume immediately");status();
                // A tall tree, a piece of mountain, an off-profile chest,
                // and an over-height nest. Keep both protected objects.
                stone=ahead(t,12,0,2);tree=ahead(t,13,-1,1);
                place(stone,"stone");place(tree,"oak_log");
                corner=ahead(t,18,4,2);place(corner,"chest");
                roof=ahead(t,20,0,8);place(roof,"bee_nest");
                mark=k;stage=3;
            }
            case 3 -> {
                moved("an unrelated cell stopped the train");
                must(read(stone).equals("minecraft:air")&&read(tree).equals("minecraft:air"),"tree or rock left in path");
                must(read(corner).equals("minecraft:chest")&&read(roof).equals("minecraft:bee_nest"),"off-axis block damaged");
                if(k-mark==8){
                    must(t.route.at(t.nose()).z()>roof.method_10260()+1,"did not actually pass the protected cells");
                    note("BOTH MARGINS PASSED INTACT; STONE AND LOG CLEARED");status();
                    rival=ahead(u,18,0,1);place(rival,"chest");stage=4;
                }
            }
            case 4 -> {
                checkHold("C3802",rival,"chest");place(rival,"air");stage=5;
            }
            case 5 -> {
                moved("opposing lane cleared but train did not resume");status();
                high=ahead(t,18,0,5);place(high,"bee_nest");stage=6;
            }
            case 6 -> {
                checkHold("C3801",high,"bee_nest");place(high,"air");stage=7;
            }
            case 7 -> {
                moved("pantograph clearance should resume");
                var pose=t.route.at(t.nose()+1.5);
                p.method_5808(pose.x(),pose.y()+.15,pose.z(),0,0);stage=8;
            }
            case 8 -> {
                status();
                must(t.state()==Service.State.BUFFERING && String.valueOf(member("holdReason")).startsWith("C3801 等待玩家")
                        && t.nose()==before,"player blocking not recognized at "+p.method_5829());
                p.method_5808(40.5,82,40.5,0,0);stage=9;
            }
            case 9 -> {
                moved("departed player should not block");
                String now=command("h380 status");
                must(!now.contains("等待")&&!now.contains("保护方块")&&!now.contains("施工受阻"),"stale blocker");
                house=ahead(t,18,0,2);place(house,"oak_planks");command("h380 terrain village");stage=10;
            }
            case 10 -> {
                checkHold("C3801",house,"oak_planks");
                registerHouse(house);command("h380 terrain protect");stage=11;
            }
            case 11 -> {
                checkHold("C3801",house,"oak_planks");
                place(house,"spruce_planks");command("h380 terrain village");stage=12;
            }
            case 12 -> {
                checkHold("C3801",house,"spruce_planks");
                place(house,"oak_planks");stage=13;
            }
            case 13 -> {
                moved("did not resume after matching village-wall authorization");
                must(read(house).equals("minecraft:air"),"original house shell not opened");
                note("VILLAGE PASS: non-house preserved, opt-out preserved, mismatched material preserved, original opened");
                command("h380 terrain protect");
                for(var pair:forced)world.method_17988(pair[0],pair[1],false);
                note("PASS: AIR + STONE + LOG + SIDE + HIGH MARGIN + BOTH LANES + PANTOGRAPH + PLAYER + IMMEDIATE RELEASE");
                ctx.method_36036();return;
            }
        }
        ctx.method_36003(1,this::step);
    }
}
