package rail380.app;

import java.util.*;

/** Integer sections of a straight two-bore alignment. No access to non-resident chunks. */
public final class Earthworks {
    public enum Kind { AIR, ROCK, PLANT, TRUNK, LEAVES, FLUID, PROTECTED, WALL, RIB, LIGHT, BASE }
    public interface World {
        boolean loaded(int x,int z);
        Kind get(int x,int y,int z);
        boolean set(int x,int y,int z,Kind material);
        // Fail closed if a world adapter has no rolling-stock geometry.
        // An occupied voxel can still have no collision. This never grants
        // excavation or write permission. Unknown adapters fail closed.
        default boolean emptyShape(int x,int y,int z){return false;}
        default boolean inPath(int lane,int u,int h){return true;}
        /** Continuous transverse safety interval at a curve, in local track metres. */
        default double curveLeft(int h){return h>=0&&h<=5?-1.83:Double.POSITIVE_INFINITY;}
        default double curveRight(int h){return h>=0&&h<=5?1.83:Double.NEGATIVE_INFINITY;}
        /** Keep the conservative old cell result for adapters with no shape geometry. */
        default boolean straightOverlap(int lane,int u,int h,int x,int y,int z){
            return h>=-1&&u>=-4&&u<=4&&inPath(lane,u,h)&&!emptyShape(x,y,z);
        }
        default boolean curveOverlap(double px,double pz,double c,double s,double along,int h,int x,int y,int z){
            return h>=-1&&LoopWorks.intersectsBox(px,pz,c,s,x,z,x+1,z+1,along,curveLeft(h),curveRight(h))&&!emptyShape(x,y,z);
        }
        /** Any vanilla protected shape whose anchor lies just beyond the swept row. */
        default boolean curveNeighbour(double px,double pz,double c,double s,double along,int x,int z){return false;}
        /** Only a confirmed, authorised house-shell cell inside a real train sweep. */
        default boolean clearShell(int x,int y,int z){return false;}
        default String blockId(int x,int y,int z){return "";}
    }
    public static final int LENGTH=2*Line.SPACING+204;
    private final World world;
    private final int originX,originZ,dx,dz,y;
    private final BitSet complete=new BitSet(LENGTH*2),lined=new BitSet(LENGTH*2),stationDone=new BitSet();
    // Renderer-only proof that a metre was constructed during this line's
    // lifetime. Re-checking clearance may invalidate complete, never laid.
    private final BitSet laid=new BitSet(LENGTH*2);
    private final Map<Integer,Long> blocked=new HashMap<>();
    private final Kind[][] original=new Kind[11][12];
    private final int[] X=new int[11],Z=new int[11];
    private int reads,writes,completed,tubes,changes,trees;
    private long tick;
    private boolean circuitYards;
    void useCircuitYards(){circuitYards=true;}
    void resetHold(){hold=null;}
    int holdSeverity(){return hold==null?-1:hold.issue.cause.ordinal();}
    String holdDetail(){return hold==null?"":hold.issue.describe();}
    boolean rowBudget(int cells){return reads+cells<=MAX_READS && writes<MAX_WRITES;}
    Kind inspect(int x,int y,int z){
        if(!world.loaded(x,z))throw new IllegalStateException("construction attempted unloaded read");
        reads++;return world.get(x,y,z);
    }
    boolean excavate(int x,int y,int z,Kind target){
        if(!world.loaded(x,z)||writes>=MAX_WRITES)return false;
        if(!world.set(x,y,z,target))return false;
        writes++;changes++;return true;
    }
    boolean clearTree(int x,int z,int bottom,int top){
        return world.loaded(x,z)&&prune(Integer.MIN_VALUE,x,z,bottom,top);
    }
    private enum Cause { BUDGET, CHUNK, WRITE, PROTECTED }
    private record Issue(Cause cause,int x,int y,int z,String block) {
        String describe(){
            return switch(cause){
                case BUDGET -> "分段施工中";
                case CHUNK -> "等待区块加载 ["+(x>>4)+", "+(z>>4)+"]";
                case WRITE,PROTECTED -> (cause==Cause.WRITE?"方块更新未完成":"保护方块")
                        +(block.isEmpty()?"":" "+block)+" ("+x+" "+y+" "+z+")";
            };
        }
    }
    private static final Issue BUDGET=new Issue(Cause.BUDGET,0,0,0,"");
    // A background (station, observer or long-lead) issue must never masquerade
    // as the reason that the current pair is stopped. Reset both every tick.
    private Issue issue,last;
    private boolean checkingTrain;
    private record Hold(int lane,int distance,boolean occupied,Issue issue){}
    private Hold hold;
    private static final int MAX_READS=36000,MAX_WRITES=2048;
    public Earthworks(Line line,World world){
        if(!line.shuttle())throw new IllegalArgumentException("Straight shuttle required");
        this.world=world;
        var a=line.points().getFirst();var b=line.points().getLast();
        originX=(int)Math.floor(a.x());originZ=(int)Math.floor(a.z());y=(int)Math.floor(a.y());
        dx=(int)Math.signum(b.x()-a.x());dz=(int)Math.signum(b.z()-a.z());
    }
    public void beginTick(){
        tick++;reads=writes=0;hold=null;last=null;
        if(tick%200==0)blocked.values().removeIf(expiry->expiry<=tick);
        trimCrowns();
    }
    public int chainage(double x,double z){
        return (int)Math.round((x-originX-.5)*dx+(z-originZ-.5)*dz);
    }
    public int lateral(double x,double z){
        return (int)Math.round((x-originX-.5)*dz-(z-originZ-.5)*dx);
    }
    private int x(int u,int s){return originX+dx*s+dz*u;}
    private int z(int u,int s){return originZ+dz*s-dx*u;}
    public boolean space(){return reads+132<=MAX_READS && writes+132<=MAX_WRITES;}
    public String status(){
        return "本次已检查双线合计 "+completed+" 米 · 有衬砌 "+tubes+" 米 · 已修改 "+changes+" 格 · 清理树木 "+trees+" 格";
    }
    public String warning(){return last==null||hold!=null?"":" · 其他施工记录（非停车原因）"+last.describe();}
    public String holdReason(){
        if(hold==null)return "";
        String location=hold.occupied?"载客车厢附近":hold.distance<=0?"车头附近":"车头前约 "+hold.distance+" 格";
        return "C380"+(hold.lane+1)+" "+location+" · "+hold.issue.describe();
    }
    private boolean resident(int x,int z){
        if(world.loaded(x,z))return true;
        if(checkingTrain)issue=new Issue(Cause.CHUNK,x,0,z,"");
        return false;
    }
    private boolean straightOverlap(int lane,int u,int h,int x,int z){
        reads++;
        return world.straightOverlap(lane,u,h,x,y+h,z);
    }
    boolean curveOverlap(double px,double pz,double c,double s,double along,int h,int x,int y,int z){
        reads++;
        return world.curveOverlap(px,pz,c,s,along,h,x,y,z);
    }
    boolean shell(int x,int y,int z){
        if(writes>=MAX_WRITES||reads+2>MAX_READS)return false;
        reads+=2;
        if(!world.clearShell(x,y,z))return false;
        writes++;changes++;return true;
    }
    private boolean stop(int key,int x,int y,int z,Cause cause){
        // Keep the metadata read inside the same cap as construction.
        String block="";
        if(reads<MAX_READS&&world.loaded(x,z)){reads++;block=world.blockId(x,y,z);}
        last=issue=new Issue(cause,x,y,z,block);
        blocked.put(key,tick+40);return false;
    }
    private boolean change(int key,int x,int y,int z,Kind material){
        if(!world.set(x,y,z,material))return stop(key,x,y,z,Cause.WRITE);
        changes++;writes++;return true;
    }
    private static int roof(int distance){return 9-Math.max(0,Math.abs(distance)-2);}
    public static boolean natural(Kind k){return k==Kind.ROCK || k==Kind.PLANT || k==Kind.FLUID || tree(k);}
    private static boolean tree(Kind k){return k==Kind.TRUNK || k==Kind.LEAVES;}
    private static boolean lining(Kind k){return k==Kind.RIB || k==Kind.WALL || k==Kind.LIGHT;}
    boolean drawn(int lane,int s){
        return s<0||s>=LENGTH||laid.get(lane*LENGTH+s);
    }
    public boolean done(int lane,int s){
        return s<0 || s>=LENGTH || complete.get(lane*LENGTH+s);
    }
    // Removing a long spruce pole can strand a cap of leaves well above the
    // clearance envelope. Leaf decay does not run outside simulation distance.
    // Scan only above severed trunks, never follow crowns out across the forest.
    private static final class Crown {
        final int x,z,bottom,top;
        int cell,misses;
        Crown(int x,int z,int bottom,int top){
            this.x=x;this.z=z;this.bottom=bottom;this.top=Math.min(319,top);
        }
    }
    private final ArrayDeque<Crown> crowns=new ArrayDeque<>();
    private void trimCrowns(){
        int batch=Math.min(32,crowns.size());
        while(batch-->0 && reads<4200 && writes<260){
            var c=crowns.removeFirst();
            while(c.cell<121 && reads<4200 && writes<260){
                int i=c.cell%11-5,j=c.cell/11-5;
                if(i*i+j*j>26){c.cell++;continue;}
                int xx=c.x+i,zz=c.z+j;
                if(!world.loaded(xx,zz)){
                    if(++c.misses<=40)break;
                    c.cell++;continue;
                }
                c.cell++;
                for(int h=c.bottom;h<=c.top;h++){
                    reads++;
                    if(world.get(xx,h,zz)==Kind.LEAVES && world.set(xx,h,zz,Kind.AIR)){
                        trees++;writes++;changes++;
                    }
                }
            }
            if(c.cell<121)crowns.addLast(c);
        }
    }
    // Only follow wood and non-persistent leaves through the same vertical column.
    // Stop at soil, air, another structure or the build height. This also reaches
    // the stumps and detached upper halves left at the edges of an old cut.
    private boolean prune(int key,int xx,int zz,int bottom,int top){
        if(!space() || reads+192>MAX_READS)return false;
        long mask=0;
        for(int h=bottom;h<=top;h++){
            reads++;
            if(tree(world.get(xx,y+h,zz)))mask|=1L<<(h-bottom);
        }
        if(mask==0)return true;
        int lo=bottom,hi=top;
        if((mask&1)!=0)while(lo> -40&&y+lo> -64){
            reads++;
            if(!tree(world.get(xx,y+lo-1,zz)))break;
            lo--;
        }
        if((mask&(1L<<(top-bottom)))!=0)while(hi<48&&y+hi<319){
            reads++;
            if(!tree(world.get(xx,y+hi+1,zz)))break;
            hi++;
        }
        int stem=Integer.MIN_VALUE;
        for(int h=hi;h>=lo;h--){
            if(h>=bottom&&h<=top&&(mask&(1L<<(h-bottom)))==0)continue;
            if(h>=top-4&&stem==Integer.MIN_VALUE){
                reads++;
                if(world.get(xx,y+h,zz)==Kind.TRUNK)stem=h;
            }
            if(!change(key,xx,y+h,zz,Kind.AIR))return false;
            trees++;
        }
        if(stem>=top-4&&crowns.size()<1024)
            crowns.addLast(new Crown(xx,zz,y+top-1,y+stem+5));
        return true;
    }
    private boolean pruneRow(int lane,int s){
        // Include the strip between the tracks. Never excavate rock there.
        int key=lane*LENGTH+s;
        for(int u=lane==0?-7:-19;u<=(lane==0?4:-8);u++){
            int a=x(u,s),b=z(u,s);
            if(!resident(a,b))return false;
        }
        for(int u=lane==0?-7:-19;u<=(lane==0?4:-8);u++)
            if(!prune(key,x(u,s),z(u,s),-2,9))return false;
        return true;
    }
    /** Re-read the whole bore, even for cached rows. A new cliff, tree, fluid
     * or building must not be hidden by yesterday's completion bit. */
    public boolean passable(int lane,int s){
        if(s<0 || s>=LENGTH)return true;
        if(!done(lane,s))return section(lane,s);
        if(!rowBudget(240))return false;
        for(int u=-4;u<=4;u++){
            int a=x(u-15*lane,s),b=z(u-15*lane,s);
            if(!resident(a,b))return false;
            for(int h=-2;h<roof(u);h++){
                reads++;
                Kind k=world.get(a,y+h,b);
                if(k==Kind.PROTECTED?straightOverlap(lane,u,h,a,b):
                        h==-2?tree(k):k!=Kind.AIR&&(natural(k)||world.inPath(lane,u,h))){
                    complete.clear(lane*LENGTH+s);completed--;
                    return section(lane,s);
                }
            }
        }
        return true;
    }
    // Max speed is 4.87 blocks/tick; the client may extrapolate six ticks.
    // A missing section anywhere in the guard band holds BOTH trains.
    public static final int GUARD=36, LEAD=128, VIEW=352;
    public boolean front(int lane,int nose,int direction){
        boolean clear=true;
        for(int d=-2;d<=GUARD;d++)clear&=guard(lane,nose+direction*d,d,false);
        return clear;
    }
    public boolean guard(int lane,int s,int distance,boolean occupied){
        if(s<0||s>=LENGTH)return true;
        // The 40-tick backoff is only for background work. An active train
        // must resume on the very next clear observation, never on a timer.
        checkingTrain=true;
        issue=BUDGET;
        try{if(passable(lane,s))return true;}
        finally{checkingTrain=false;}
        if(hold==null || issue.cause.ordinal()>hold.issue.cause.ordinal()
                || issue.cause==hold.issue.cause&&Math.abs(distance)<Math.abs(hold.distance))
            hold=new Hold(lane,distance,occupied,issue);
        return false;
    }
    private final int[] sweep={GUARD+1,GUARD+1};
    public void advance(int lane,int nose,int direction){
        // First build the reserved approach. Then recheck already generated
        // sections ahead, even beyond the tickets. Never request a chunk here.
        for(int d=GUARD+1;d<=LEAD && space();d++)section(lane,nose+direction*d);
        for(int n=0;n<24 && space();n++){
            int d=sweep[lane];
            sweep[lane]=d>=528?GUARD+1:d+1;
            int s=nose+direction*d;
            if(s>=0&&s<LENGTH&&world.loaded(x(-15*lane,s),z(-15*lane,s)))
                passable(lane,s);
        }
    }
    public void around(int s,int u,int direction){
        if(s< -VIEW || s>LENGTH+VIEW || u< -VIEW-15 || u>VIEW+177)return;
        int st=Math.clamp(Math.round((s-102)/(float)Line.SPACING),0,2);
        int v=s-102-st*Line.SPACING;
        if(direction!=0){
            int lane=u< -7?1:0;
            for(int k=0;k<=64 && space();k++)section(lane,s+k*direction);
        }
        // Fill from the observer out in both directions. Do not let the large
        // station excavation consume the rail budget for dozens of ticks.
        if(u<=VIEW)for(int k=0;k<=2*VIEW && space();k++){
            int a=s+((k&1)==0?k/2:-(k+1)/2);
            section(0,a);section(1,a);
        }
        if(Math.abs(v)<=256&&space())station(st,u,v);
    }
    /** A chunk visited by the optional pre-generator. A protected row is
     * reported and left intact, and never stalls the remainder of the pass. */
    public boolean prepare(int cx,int cz){
        int start=chainage(cx*16+.5,cz*16+.5);
        if(dx+dz<0)start-=15;
        for(int s=start;s<start+16;s++)for(int lane=0;lane<=1;lane++){
            if(done(lane,s))continue;
            if(!space())return false;
            if(!section(lane,s) && !blocked.containsKey(lane*LENGTH+s))return false;
        }
        return true;
    }
    /** Defer this metre if a protected voxel intersects the moving car profile.
     * Outside it, preserve protected cells while excavating natural ground. */
    public boolean section(int lane,int s){
        if(done(lane,s))return true;
        int key=lane*LENGTH+s;
        if(!space()||(!checkingTrain&&blocked.getOrDefault(key,0L)>tick))return false;
        int at=Math.floorMod(s,Line.SPACING);
        boolean station=circuitYards?Circuit.yard(s):at<=204;
        for(int i=0;i<=10;i++){
            int u=i-5-15*lane;
            X[i]=x(u,s);Z[i]=z(u,s);
            if(!resident(X[i],Z[i]))return false;
        }
        if(!pruneRow(lane,s)||!rowBudget(290))return false;
        boolean bore=false;
        for(int i=0;i<=10;i++){
            int top=roof(i-5);
            for(int h=-2;h<=9;h++){
                Kind k=world.get(X[i],y+h,Z[i]);reads++;
                original[i][h+2]=k;
                boolean edge=i==0||i==10||h==-2;
                if(edge){
                    if(!station && (k==Kind.FLUID || (h==2 && lining(k))))bore=true;
                }else if((h>=6 && k==Kind.ROCK) || k==Kind.FLUID || (h==top && lining(k)))bore=true;
                // Inspect non-air protected collision even at the foot of the
                // bore: fences and walls can enter the train one layer up.
                if(h<top&&k!=Kind.AIR&&!natural(k)&&(k==Kind.PROTECTED?
                        straightOverlap(lane,i-5,h,X[i],Z[i]):!edge&&world.inPath(lane,i-5,h))){
                    if(!edge&&checkingTrain&&k==Kind.PROTECTED&&shell(X[i],y+h,Z[i]))original[i][h+2]=Kind.AIR;
                    else return stop(key,X[i],y+h,Z[i],Cause.PROTECTED);
                }
            }
        }
        bore&=!station;
        if(bore){
            Kind wall=s%12==0?Kind.RIB:Kind.WALL;
            for(int i=0;i<=10;i++){
                boolean side=i==0||i==10;
                for(int h=-2;h<=(side?7:roof(i-5));h++){
                    if(!side && h!=-2 && h!=roof(i-5))continue;
                    Kind k=original[i][h+2];
                    if(!natural(k)&&k!=Kind.AIR)continue; // Existing hard borders are preserved.
                    Kind material=h==-2?Kind.BASE:side && h==3 && s%8==0?Kind.LIGHT:wall;
                    if(!change(key,X[i],y+h,Z[i],material))return false;
                }
            }
            if(!lined.get(key)){lined.set(key);tubes++;}
        }
        for(int i=1;i<10;i++){
            for(int h=roof(i-5)-1;h>=-1;h--){
                Kind k=original[i][h+2];
                if(natural(k)&&!change(key,X[i],y+h,Z[i],Kind.AIR))return false;
            }
        }
        completed++;complete.set(key);laid.set(key);blocked.remove(key);return true;
    }
    // The concourse extends only on the positive side of track 1. Preserve the
    // ground below the exit passage. No trackside tunnel wall across a platform.
    private static final int WIDTH=206,DEPTH=225;
    private boolean column(int st,int u,int v){
        if(u< -28 || u>177 || Math.abs(v)>(u>=83?112:102))return true;
        int id=(st*DEPTH+v+112)*WIDTH+u+28,key=2*LENGTH+id;
        if(stationDone.get(id))return true;
        if(!space()||blocked.getOrDefault(key,0L)>tick)return false;
        int s=102+st*Line.SPACING+v,xx=x(u,s),zz=z(u,s);
        if(!world.loaded(xx,zz))return false;
        int top=u>=108?6:u>=84?12:u>=16?26:Math.abs(v)<=7?15:9;
        int base=-5;
        long mask=0;
        boolean woody=false;
        for(int h=base;h<=top;h++){
            Kind k=world.get(xx,y+h,zz);reads++;
            if(k==Kind.AIR)continue;
            if(!natural(k))return stop(key,xx,y+h,zz,Cause.PROTECTED);
            if(tree(k))woody=true;
            else mask|=1L<<(h-base);
        }
        if(woody&&(!prune(key,xx,zz,base,top)||!space()))return false;
        for(int h=top;h>=base;h--)
            if((mask&(1L<<(h-base)))!=0&&!change(key,xx,y+h,zz,Kind.AIR))return false;
        stationDone.set(id);blocked.remove(key);return true;
    }
    private final int[] cursors=new int[3];
    private final long[] resume=new long[3];
    public void station(int st,int u,int v){
        if(st<0||st>2||Math.abs(v)>260||u< -176||u>330)return;
        // Clear the landing, ticket hall and the immediate path first.
        for(int[] focus:new int[][]{{u,v},{76,0},{167,6},{45,0},{4,0},{-18,0}}){
            for(int i=-3;i<=3 && space();i++)for(int j=-3;j<=3;j++)
                column(st,focus[0]+i,focus[1]+j);
        }
        if(tick<resume[st])return;
        for(int n=0;n<2500 && space();n++){
            int idx=cursors[st]++;
            if(cursors[st]==WIDTH*DEPTH){cursors[st]=0;resume[st]=tick+20;}
            int a=idx%WIDTH,b=idx/WIDTH;
            column(st,a-28,(b%2==0?1:-1)*((b+1)/2));
        }
    }
}
