package rail380.app;

import java.util.*;

/** Integer sections of a straight two-bore alignment. No access to non-resident chunks. */
public final class Earthworks {
    public enum Kind { AIR, ROCK, PLANT, FLUID, PROTECTED, WALL, RIB, LIGHT, BASE }
    public interface World {
        boolean loaded(int x,int z);
        Kind get(int x,int y,int z);
        boolean set(int x,int y,int z,Kind material);
    }
    public static final int LENGTH=2*Line.SPACING+204;
    private final World world;
    private final int originX,originZ,dx,dz,y;
    private final BitSet complete=new BitSet(LENGTH*2),stationDone=new BitSet();
    private final Map<Integer,Long> blocked=new HashMap<>();
    private final Kind[][] original=new Kind[11][12];
    private final int[] X=new int[11],Z=new int[11];
    private int reads,writes,completed,tubes,changes;
    private long tick;
    private String last="";
    private long warning;
    private static final int MAX_READS=36000,MAX_WRITES=2048;
    public Earthworks(Line line,World world){
        if(!line.shuttle())throw new IllegalArgumentException("Straight shuttle required");
        this.world=world;
        var a=line.points().getFirst();var b=line.points().getLast();
        originX=(int)Math.floor(a.x());originZ=(int)Math.floor(a.z());y=(int)Math.floor(a.y());
        dx=(int)Math.signum(b.x()-a.x());dz=(int)Math.signum(b.z()-a.z());
    }
    public void beginTick(){
        tick++;reads=writes=0;
        if(tick%200==0)blocked.values().removeIf(expiry->expiry<=tick);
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
        return "本次已检查双线合计 "+completed+" 米 · 有衬砌 "+tubes+" 米 · 已修改 "+changes+" 格"+warning();
    }
    public String warning(){return tick<warning?last:"";}
    private boolean stop(int key,int x,int y,int z){
        last=" · 施工受阻 "+x+" "+y+" "+z+"，请检查保护方块或建筑";
        warning=tick+80;blocked.put(key,tick+40);return false;
    }
    private boolean change(int key,int x,int y,int z,Kind material){
        if(!world.set(x,y,z,material))return stop(key,x,y,z);
        changes++;writes++;return true;
    }
    private static int roof(int distance){return 9-Math.max(0,Math.abs(distance)-2);}
    private static boolean natural(Kind k){return k==Kind.ROCK || k==Kind.PLANT || k==Kind.FLUID;}
    private static boolean lining(Kind k){return k==Kind.RIB || k==Kind.WALL || k==Kind.LIGHT;}
    public boolean done(int lane,int s){
        return s<0 || s>=LENGTH || complete.get(lane*LENGTH+s);
    }
    /** A player may have built something since the first pass. Check the actual
     * passenger swept volume, including the end of the aisle, on every trip. */
    public boolean passable(int lane,int s){
        if(s<0 || s>=LENGTH)return true;
        if(!done(lane,s))return section(lane,s);
        if(!space())return false;
        for(int u=-2;u<=2;u++){
            int a=x(u-15*lane,s),b=z(u-15*lane,s);
            if(!world.loaded(a,b))return false;
            for(int h=-1;h<=5;h++){
                reads++;
                if(world.get(a,y+h,b)!=Kind.AIR){
                    complete.clear(lane*LENGTH+s);completed--;
                    return section(lane,s);
                }
            }
        }
        return true;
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
    /** Survey the entire section before changing it. A single protected voxel in the
     * clearance envelope defers this metre. Roof, side lights and invert go in first. */
    public boolean section(int lane,int s){
        if(done(lane,s))return true;
        int key=lane*LENGTH+s;
        if(!space()||blocked.getOrDefault(key,0L)>tick)return false;
        int at=Math.floorMod(s,Line.SPACING);
        boolean station=at<=204;
        for(int i=0;i<=10;i++){
            int u=i-5-15*lane;
            X[i]=x(u,s);Z[i]=z(u,s);
            if(!world.loaded(X[i],Z[i]))return false;
        }
        boolean bore=false;
        for(int i=0;i<=10;i++){
            int top=roof(i-5);
            for(int h=-2;h<=9;h++){
                Kind k=world.get(X[i],y+h,Z[i]);reads++;
                original[i][h+2]=k;
                if(i==0||i==10||h==-2){
                    if(!station && (k==Kind.FLUID || (h==2 && lining(k))))bore=true;
                    continue;
                }
                if((h>=6 && k==Kind.ROCK) || k==Kind.FLUID || (h==top && lining(k)))bore=true;
                if(h<top && !natural(k) && k!=Kind.AIR)
                    return stop(key,X[i],y+h,Z[i]);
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
            tubes++;
        }
        for(int i=1;i<10;i++){
            for(int h=roof(i-5)-1;h>=-1;h--){
                Kind k=original[i][h+2];
                if(natural(k)&&!change(key,X[i],y+h,Z[i],Kind.AIR))return false;
            }
        }
        completed++;complete.set(key);blocked.remove(key);return true;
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
        for(int h=base;h<=top;h++){
            Kind k=world.get(xx,y+h,zz);reads++;
            if(k==Kind.AIR)continue;
            if(!natural(k))return stop(key,xx,y+h,zz);
            mask|=1L<<(h-base);
        }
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
