package rail380.server;

import java.util.*;
import net.minecraft.*;
import rail380.app.*;
import rail380.app.Earthworks.Kind;
import rail380.client.StockGeometry;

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
        "small_dripleaf big_dripleaf big_dripleaf_stem azalea flowering_azalea mangrove_propagule cocoa wildflowers").split(" "));
    private final class_3218 level;
    private final Map<class_2248,Kind> types=new IdentityHashMap<>();
    private final Map<Kind,class_2680> materials=new EnumMap<>(Kind.class);
    private final class_2338.class_2339 pos=new class_2338.class_2339();
    final Earthworks works;
    final LoopWorks loop;
    private final double[] curveLeft=new double[10],curveRight=new double[10];
    @Override public double curveLeft(int h){return h< -1||h>8?Double.POSITIVE_INFINITY:curveLeft[h+1];}
    @Override public double curveRight(int h){return h< -1||h>8?Double.NEGATIVE_INFINITY:curveRight[h+1];}
    private final int[][] swept;
    public boolean inPath(int lane,int u,int h){return (swept[lane][u+4]&(1<<(h+1)))!=0;}
    public String blockId(int x,int y,int z){
        return class_7923.field_41175.method_10221(level.method_8320(pos.method_10103(x,y,z)).method_26204()).toString();
    }
    Construction(class_3218 level,Line line){this(level,line,null);}
    Construction(class_3218 level,Circuit circuit){this(level,circuit.line,circuit);}
    Construction(class_3218 level,rail380.geometry.Route route){
        this(level,(Circuit.Path)route);
    }
    private Construction(class_3218 level,Circuit.Path path){this(level,path.circuit());}
    private Construction(class_3218 level,Line line,Circuit circuit){
        this.level=level;
        swept=TrainCollision.sweptProfile(line);
        works=new Earthworks(line,this);
        loop=circuit==null?null:new LoopWorks(circuit,works,this);
        if(loop!=null){
            // The train type is per departure, not per line. Existing straight
            // construction uses the union of the real geometry, never width 4.5.
            for(String type:List.of("A","B","C","D"))if(!type.equals(line.variant())){
                int[][] shape=TrainCollision.sweptProfile(new Line(type,line.cap(),line.compression(),line.points(),true));
                for(int lane=0;lane<2;lane++)for(int u=0;u<9;u++)swept[lane][u]|=shape[lane][u];
            }
            Arrays.fill(curveLeft,Double.POSITIVE_INFINITY);
            Arrays.fill(curveRight,Double.NEGATIVE_INFINITY);
            double rail=line.points().getFirst().y()%1;
            if(rail<0)rail++;
            final double grade=rail;
            StockGeometry.Boxes project=(x,y,z,X,Y,Z)->{
                int bottom=Math.max(-1,(int)Math.floor(grade+y)),top=Math.min(9,(int)Math.ceil(grade+Y));
                for(int h=bottom;h<top;h++){
                    // A rigid 17.5 m bogie chord at the minimum circuit radius
                    // departs the reference arc by <0.03 m across a full coach.
                    curveLeft[h+1]=Math.min(curveLeft[h+1],x-.031);
                    curveRight[h+1]=Math.max(curveRight[h+1],X+.031);
                }
            };
            StockGeometry.read((family,i)->project);
            StockGeometry.gangway(project);
            double[] passage=new double[Gangway.COUNT];
            for(int i=0;i<8;i++){
                StockGeometry.doors(project,i,0,passage);
                StockGeometry.tables(project,i,0,0,-13,13);
            }
        }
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
        if(key.endsWith("_leaves"))return Kind.LEAVES;
        if(key.endsWith("_log")&&!key.startsWith("stripped_") || key.equals("mangrove_roots")
                || key.equals("muddy_mangrove_roots"))return Kind.TRUNK;
        if(GROWTH.contains(key)||key.endsWith("_tulip")||key.endsWith("_sapling"))return Kind.PLANT;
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
        if(old!=Kind.AIR && !Earthworks.natural(old))return false;
        // The bounded crown pass handles leaves without thousands of cascading
        // neighbour updates. Always notify clients and suppress item drops.
        int flags=class_2248.field_31028|class_2248.field_31032|class_2248.field_31031;
        return level.method_8652(new class_2338(x,y,z),materials.get(k),flags);
    }
    boolean survey(int lane,Service service,boolean guard){
        int dir=LeadChunks.direction(service)*(lane==0?1:-1);
        double at=LeadChunks.nose(service);
        int s=(int)Math.floor(lane==0?at:Earthworks.LENGTH-at);
        if(guard)return works.front(lane,s,dir);
        works.advance(lane,s,dir);
        return true;
    }
    boolean clearAhead(int lane,Service service,boolean highEnd){
        var current=service.seatPose(highEnd,service.seatS(highEnd));
        var next=service.nextSeat(highEnd);
        int s=works.chainage(current.x(),current.z()),end=works.chainage(next.x(),next.z());
        int dir=service.reverse()^(lane==1)?-1:1;
        boolean pass=true;
        for(int d=-2;d<=Math.abs(end-s)+6;d++)pass&=works.guard(lane,s+d*dir,d,true);
        return pass;
    }
    void around(class_3222 p,int direction){
        works.around(works.chainage(p.method_23317(),p.method_23321()),
                     works.lateral(p.method_23317(),p.method_23321()),direction);
    }
}
