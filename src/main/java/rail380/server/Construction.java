package rail380.server;

import java.util.*;
import net.minecraft.*;
import rail380.app.*;
import rail380.app.Earthworks.Kind;

/** Server-side construction, scoped to an explicitly created or opted-in shuttle. */
final class Construction implements Earthworks.World {
    private static final Set<String> GROUND=Set.of(("stone granite diorite andesite tuff calcite dripstone_block pointed_dripstone "+
        "deepslate dirt coarse_dirt rooted_dirt grass_block mud clay mycelium podzol moss_block moss_carpet sand red_sand gravel "+
        "sandstone red_sandstone terracotta snow snow_block powder_snow ice packed_ice blue_ice amethyst_block smooth_basalt "+
        "coal_ore copper_ore iron_ore gold_ore diamond_ore emerald_ore lapis_ore redstone_ore").split(" "));
    private static final Set<String> GROWTH=Set.of(("short_grass tall_grass fern large_fern short_dry_grass dead_bush cactus bamboo bamboo_sapling "+
        "vine lily_pad kelp kelp_plant seagrass tall_seagrass sugar_cane sweet_berry_bush pink_petals glow_lichen spore_blossom "+
        "dandelion poppy blue_orchid allium azure_bluet oxeye_daisy cornflower lily_of_the_valley sunflower lilac rose_bush peony "+
        "brown_mushroom red_mushroom red_mushroom_block brown_mushroom_block mushroom_stem hanging_roots cave_vines cave_vines_plant "+
        "small_dripleaf big_dripleaf big_dripleaf_stem azalea flowering_azalea mangrove_roots muddy_mangrove_roots").split(" "));
    private final class_3218 level;
    private final Map<class_2248,Kind> types=new IdentityHashMap<>();
    private final Map<Kind,class_2680> materials=new EnumMap<>(Kind.class);
    private final class_2338.class_2339 pos=new class_2338.class_2339();
    final Earthworks works;
    Construction(class_3218 level,Line line){
        this.level=level;
        works=new Earthworks(line,this);
        material("air",Kind.AIR);material("smooth_stone",Kind.WALL);
        material("polished_andesite",Kind.RIB);material("sea_lantern",Kind.LIGHT);
        material("deepslate_tiles",Kind.BASE);
    }
    private void material(String id,Kind k){
        class_2248 block=class_7923.field_41175.method_10223(class_2960.method_60655("minecraft",id));
        materials.put(k,block.method_9564());types.put(block,k);
    }
    private static Kind type(class_2248 block){
        String id=class_7923.field_41175.method_10221(block).toString();
        if(!id.startsWith("minecraft:"))return Kind.PROTECTED;
        String key=id.substring(10);
        if(key.equals("water")||key.equals("lava")||key.equals("bubble_column"))return Kind.FLUID;
        if(GROUND.contains(key)||key.endsWith("_terracotta")&&!key.endsWith("_glazed_terracotta")
                ||key.startsWith("deepslate_")&&key.endsWith("_ore"))return Kind.ROCK;
        if(GROWTH.contains(key)||key.endsWith("_leaves")||key.endsWith("_tulip")
                ||key.endsWith("_log")&&!key.startsWith("stripped_"))return Kind.PLANT;
        return Kind.PROTECTED;
    }
    public boolean loaded(int x,int z){return level.method_37116(class_1923.method_8331(x>>4,z>>4));}
    public Kind get(int x,int y,int z){
        var state=level.method_8320(pos.method_10103(x,y,z));
        if(state.method_26215())return Kind.AIR;
        if(state.method_31709() || state.method_28498(class_2741.field_12514)
                && state.method_11654(class_2741.field_12514))return Kind.PROTECTED;
        return types.computeIfAbsent(state.method_26204(),Construction::type);
    }
    public boolean set(int x,int y,int z,Kind k){
        var old=get(x,y,z);
        if(old==k)return true;
        if(old!=Kind.AIR && old!=Kind.ROCK && old!=Kind.PLANT && old!=Kind.FLUID)return false;
        // Notify clients. Do not drop resources or cascade neighbour updates along an unfinished cut.
        return level.method_8652(new class_2338(x,y,z),materials.get(k),class_2248.field_31028|class_2248.field_31031|class_2248.field_31032);
    }
    boolean clearAhead(int lane,Service service,boolean highEnd){
        var current=service.seatPose(highEnd,service.seatS(highEnd));
        var next=service.nextSeat(highEnd);
        int s=works.chainage(current.x(),current.z()),end=works.chainage(next.x(),next.z());
        int dir=service.reverse()^(lane==1)?-1:1;
        boolean pass=true;
        for(int d=-2;d<=Math.abs(end-s)+6;d++)pass&=works.passable(lane,s+d*dir);
        return pass;
    }
    void around(class_3222 p,int direction){
        int s=works.chainage(p.method_23317(),p.method_23321());
        int u=works.lateral(p.method_23317(),p.method_23321());
        if(s< -256 || s>Earthworks.LENGTH+256 || u< -220 || u>350)return;
        int st=Math.clamp(Math.round((s-102)/(float)Line.SPACING),0,2);
        int v=s-102-st*Line.SPACING;
        if(direction!=0){
            int lane=u< -7?1:0;
            for(int k=0;k<=192 && works.space();k++)works.section(lane,s+k*direction);
        }
        if(Math.abs(v)<=256)works.station(st,u,v);
        if(u< -187 || u>172)return;
        for(int k=0;k<=384 && works.space();k++){
            int a=s+((k&1)==0?k/2:-(k+1)/2);
            works.section(0,a);works.section(1,a);
        }
    }
}
