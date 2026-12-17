package rail380.server;

import net.minecraft.*;
import rail380.mixin.PoolTemplateSource;
import java.util.Set;

/** Identify a generated house shell, not just a material or a village area.
 * Even this cannot distinguish a player replacing an identical original block:
 * an operator must explicitly opt in for the current construction session. */
final class VillageShell {
    private VillageShell(){}
    private static final Set<String> WALL=Set.of(("cobblestone mossy_cobblestone stone_bricks glass glass_pane white_stained_glass_pane "+
        "cobblestone_stairs cobblestone_slab cobblestone_wall sandstone_stairs sandstone_slab cut_sandstone smooth_sandstone "+
        "smooth_sandstone_stairs smooth_sandstone_slab brick_slab bricks").split(" "));
    static boolean material(String id){
        if(!id.startsWith("minecraft:"))return false;
        String key=id.substring(10);
        return WALL.contains(key)||key.matches("(oak|spruce|acacia|jungle|dark_oak|birch)_(planks|stairs|slab|fence)")
            ||key.matches("stripped_(oak|spruce|acacia|birch)_(log|wood)");
    }
    static boolean matches(class_3218 world,class_2338 pos,class_2680 state){
        if(state.method_31709()||!material(class_7923.field_41175.method_10221(state.method_26204()).toString()))return false;
        if(!world.method_37116(class_1923.method_8331(pos.method_10263()>>4,pos.method_10260()>>4)))return false;
        var data=world.method_27056();
        var refs=data.method_41037(pos);
        if(refs.isEmpty())return false;
        // StructureAccessor can otherwise synchronously load the start chunk.
        for(var ids:refs.values())for(long id:ids)if(!world.method_37116(id))return false;
        var start=data.method_57560(pos,class_7045.field_37045);
        if(start==null||!start.method_16657())return false;
        for(var part:start.method_14963()){
            if(!(part instanceof class_3790 piece)||!piece.method_14935().method_14662(pos))continue;
            if(!(piece.method_16644() instanceof PoolTemplateSource pool))continue;
            var key=pool.h380$template().left().orElse(null);
            if(key==null||!key.toString().matches("minecraft:village/(plains|savanna|taiga|desert|snowy)/houses/[a-z0-9_]+"))continue;
            var template=world.method_14183().method_15094(key).orElse(null);
            if(template==null)continue;
            var placement=new class_3492().method_15123(piece.method_16888());
            for(var info:template.method_16445(piece.method_16648(),placement,state.method_26204()))
                if(pos.equals(info.comp_1341())&&info.comp_1343()==null&&state.equals(info.comp_1342()))return true;
        }
        return false;
    }
}
