package rail380.app;

import java.util.BitSet;
import rail380.geometry.Route;
import static rail380.app.Earthworks.Kind.*;

/** Non-generating bounded construction using the same decreasing chainage as the circuit trains. */
public final class LoopWorks {
    private static final double AXIAL = .50004; // Arc/chord sagitta over half a metre at R>4000 m.
    private static final int SWATH=5, DEPTH=205, WIDTH=101;
    private static final int MAX_TRAIN_BODY=(int)Line.LENGTH;
    private final Circuit circuit;
    private final Earthworks works;
    private final Earthworks.World world;
    private final int y,dx,dz;
    private final BitSet curved=new BitSet(Circuit.LENGTH);
    private final StationPatch[] stations=new StationPatch[Circuit.STOPS];
    private final Train[] trains=new Train[Circuit.TRAINS];
    private final Marker[] balloons=new Marker[2*(Circuit.TURN/64+1)];
    private long epoch=0;
    private Fault fault;
    private int checking=-1, lastTrain=-1;
    private String reason="";
    private record Marker(double x,double z,int g){}
    private record Fault(int rank,int d,boolean aboard,String text){}
    private static final class Train {
        int cursor;
        int sweep=Earthworks.GUARD+1;
        long last=-9;
        double previous=Double.NaN;
    }
    public LoopWorks(Circuit circuit,Earthworks works,Earthworks.World world){
        this.circuit=circuit;this.works=works;this.world=world;
        works.useCircuitYards();
        var start=circuit.line.points().getFirst();var end=circuit.line.points().getLast();
        y=(int)Math.floor(start.y());dx=(int)Math.signum(end.x()-start.x());dz=(int)Math.signum(end.z()-start.z());
        for(int i=0;i<trains.length;i++)trains[i]=new Train();
        int i=0;
        for(int e:new int[]{Circuit.L,Circuit.HALF+Circuit.L})for(int d=0;d<=Circuit.TURN;d+=64){
            Route.Pose p=circuit.path.at(e+d);
            balloons[i++]=new Marker(p.x(),p.z(),e+d);
        }
    }
    public void beginTick(){
        epoch++;checking=-1;lastTrain=-1;reason="";fault=null;
        works.beginTick();
    }
    public String reason(){return reason;}
    boolean curveDone(int g){return g>=0&&g<Circuit.LENGTH&&curved.get(g);}
    private Marker nearestTurn(double x,double z){
        double along=circuit.path.along(x,z);
        if(along>CubeCut.RIGHT||along<CubeCut.LEFT){
            Marker near=null;double best=385*385;
            for(Marker m:balloons){
                double dx=x-m.x,dz=z-m.z,d=dx*dx+dz*dz;
                if(d<best){best=d;near=m;}
            }
            return near;
        }
        return null;
    }
    int nearestArc(double x,double z){
        var near=nearestTurn(x,z);
        return near==null?-1:near.g();
    }

    /** At first sight, inspect the actual full 204 m consist before reporting ready.
     * Once warm, protect the cab and the occupied carriage every tick. */
    public boolean front(Service t,int train,boolean occupied){
        if(t.motion()==null || t.route!=circuit.path || train<0 || train>=trains.length)
            throw new IllegalArgumentException("invalid circuit train");
        checking=train;lastTrain=train;fault=null;reason="";
        Train state=trains[train];
        double nose=t.motion().nose();
        int at=(int)Math.floor(nose);
        if(epoch-state.last>1 || !Double.isFinite(state.previous)
            || Math.abs(circuitDelta(nose-state.previous))>7.5)state.cursor=0;
        state.last=epoch;state.previous=nose;
        // Continuous guard overlap includes the next interpolation frame and the fractional starting cell.
        for(int d=-2;d<=Earthworks.GUARD+1;d++)inspect(at-d,d,false,true);
        if(occupied){
            if(t.coach()>0){
                double place=t.seatS(false)+t.along()-Service.coachOffset(t.coach());
                passenger(place);
            }else{
                passenger(t.seatS(false));
                passenger(t.seatS(true));
            }
        }
        // Keep progress while a generated cliff or a missing chunk is being resolved.
        // Nose remains fixed until readiness returns; reset if the timeline jumps.
        while(state.cursor<=MAX_TRAIN_BODY+1){
            int k=state.cursor;
            if(!inspect(at+k,-k,occupied,true))break;
            state.cursor++;
        }
        checking=-1;
        if(fault==null)return true;
        String where=fault.aboard?"载客车厢附近":fault.d< -2?"整列初检 · 车头后约 "+(-fault.d)+" 格":fault.d<=0?"车头附近":"车头前约 "+fault.d+" 格";
        reason=Circuit.number(lastTrain)+" "+where+" · "+fault.text;
        return false;
    }
    private void passenger(double place){
        int at=(int)Math.floor(place);
        for(int d=-6;d<=8;d++)inspect(at-d,d,true,true);
    }
    private static double circuitDelta(double s){
        return s-Circuit.LENGTH*Math.rint(s/Circuit.LENGTH);
    }
    private void issue(int rank,int distance,boolean aboard,String text){
        if(checking<0)return;
        if(fault==null || rank>fault.rank ||
           rank==fault.rank && (aboard&&!fault.aboard || aboard==fault.aboard&&Math.abs(distance)<Math.abs(fault.d)))
            fault=new Fault(rank,distance,aboard,text);
    }
    private boolean inspect(int g,int distance,boolean aboard,boolean guard){
        g=Math.floorMod(g,Circuit.LENGTH);
        int lane=Circuit.axisLane(g);
        if(lane>=0){
            int s=(int)Circuit.chain(g);
            if(!guard)return works.section(lane,s);
            works.resetHold();
            if(works.guard(lane,s,distance,aboard))return true;
            issue(works.holdSeverity(),distance,aboard,works.holdDetail());return false;
        }
        return curve(g,distance,aboard,guard);
    }

    /** Long-range work only queries already resident columns. It never changes the current hold reason. */
    public void advance(Service t,int train){
        if(t.motion()==null||t.route!=circuit.path||train<0||train>=trains.length)return;
        int g=(int)Math.floor(t.motion().nose());
        for(int d=Earthworks.GUARD+2;d<=Earthworks.LEAD&&works.space();d++)inspect(g-d,d,false,false);
        Train state=trains[train];
        for(int i=0;i<16&&works.space();i++){
            int d=state.sweep;
            state.sweep=d>=528?Earthworks.GUARD+1:d+1;
            // Re-survey old straight and curved rows as newly generated scenery is revealed.
            int row=Math.floorMod(g-d,Circuit.LENGTH);
            int lane=Circuit.axisLane(row);
            if(lane>=0)works.passable(lane,(int)Circuit.chain(row));
            else curve(row,d,false,true);
        }
    }

    /** Separating-axis test for a unit horizontal world voxel and a swept rail rectangle.
     * No radial disk, nor axis-aligned expansion of the diagonal tunnel. */
    public static boolean intersects(Route.Pose p,int x,int z,double halfAlong,double lateralLo,double lateralHi){
        if(lateralLo>=lateralHi)return false;
        double a=Math.toRadians(p.yaw()),c=Math.cos(a),s=Math.sin(a);
        return intersects(p.x(),p.z(),c,s,x,z,halfAlong,lateralLo,lateralHi);
    }
    private static boolean intersects(double px,double pz,double c,double s,int x,int z,double halfAlong,double lo,double hi){
        if(lo>=hi)return false;
        double center=(hi+lo)*.5,w=(hi-lo)*.5;
        double vx=x+.5-px-c*center,vz=z+.5-pz-s*center;
        double ac=Math.abs(c),as=Math.abs(s),eps=1e-8;
        if(Math.abs(vx)>=.5+ac*w+as*halfAlong-eps || Math.abs(vz)>=.5+as*w+ac*halfAlong-eps)return false;
        double r=.5*(ac+as);
        return Math.abs(vx*c+vz*s)<w+r-eps && Math.abs(-vx*s+vz*c)<halfAlong+r-eps;
    }
    private boolean curve(int g,int distance,boolean aboard,boolean guard){
        if(!guard&&curved.get(g))return true;
        if(!works.rowBudget(270)){issue(0,distance,aboard,"分段施工中");return false;}
        var p=circuit.path.at(g+.5);
        double a=Math.toRadians(p.yaw()),c=Math.cos(a),s=Math.sin(a);
        int minX=(int)Math.floor(p.x()-Math.abs(c)*SWATH-Math.abs(s)*AXIAL);
        int maxX=(int)Math.floor(p.x()+Math.abs(c)*SWATH+Math.abs(s)*AXIAL);
        int minZ=(int)Math.floor(p.z()-Math.abs(s)*SWATH-Math.abs(c)*AXIAL);
        int maxZ=(int)Math.floor(p.z()+Math.abs(s)*SWATH+Math.abs(c)*AXIAL);
        boolean clear=true;
        for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++){
            if(!intersects(p.x(),p.z(),c,s,x,z,AXIAL,-SWATH+.5,SWATH-.5))continue;
            if(!world.loaded(x,z)){
                issue(1,distance,aboard,"等待区块加载 ["+(x>>4)+", "+(z>>4)+"]");
                clear=false;continue;
            }
            boolean narrow=intersects(p.x(),p.z(),c,s,x,z,AXIAL,-2.5,2.5);
            int top=narrow?9:8;
            boolean prune=false;
            for(int h=-2;h<top;h++){
                if(!works.rowBudget(1)){issue(0,distance,aboard,"分段施工中");return false;}
                var k=works.inspect(x,y+h,z);
                if(k==AIR)continue;
                if(k==TRUNK||k==LEAVES){prune=true;continue;}
                if(h==-2)continue;
                if(Earthworks.natural(k)){
                    if(!works.excavate(x,y+h,z,AIR)){
                        issue(2,distance,aboard,"方块更新未完成 ("+x+" "+(y+h)+" "+z+")");clear=false;
                    }
                }else if(intersects(p.x(),p.z(),c,s,x,z,AXIAL,world.curveLeft(h),world.curveRight(h))){
                    String id=world.blockId(x,y+h,z);
                    issue(3,distance,aboard,"保护方块"+(id.isEmpty()?"":" "+id)+" ("+x+" "+(y+h)+" "+z+")");
                    clear=false;
                }
            }
            if(prune&&!works.clearTree(x,z,-2,top-1)){
                issue(0,distance,aboard,"分段清理树木中");clear=false;
            }
        }
        curved.set(g,clear);
        return clear;
    }

    /** Observer-driven natural terrain work. Does not issue chunk tickets. */
    public void around(double worldX,double worldZ,int direction){
        double along=circuit.path.along(worldX,worldZ),across=circuit.path.across(worldX,worldZ);
        if(along>=-24 && along<=Circuit.L+24 && across>=-385 && across<=400){
            int s=works.chainage(worldX,worldZ),u=works.lateral(worldX,worldZ);
            int st=circuit.nearest(worldX,worldZ),v=s-Circuit.center(st);
            if(Math.abs(v)<=200&&u>=-82&&u<=224){
                if(Circuit.main(st))works.station(st/Circuit.MID,u,v);
                else smallStation(st,u,v);
            }
            if(works.space())works.around(s,u,direction);
        }
        if(along>CubeCut.RIGHT || along<CubeCut.LEFT){
            Marker near=nearestTurn(worldX,worldZ);
            if(near!=null)for(int k=0;k<=2*Earthworks.VIEW&&works.space();k++){
                int d=(k%2==0?k/2:-(k+1)/2);
                inspect(near.g+d,0,false,false);
            }
        }
    }
    private static final class CubeCut { static final int LEFT=16,RIGHT=Circuit.L-16; }

    private final class StationPatch {
        final int ox,oz;
        final byte[] top=new byte[WIDTH*DEPTH],bottom=new byte[WIDTH*DEPTH];
        final BitSet done=new BitSet(top.length);
        int cursor;
        StationPatch(int st){
            var site=circuit.site(st);
            ox=(int)Math.floor(site.x());oz=(int)Math.floor(site.z());
            java.util.Arrays.fill(bottom,Byte.MAX_VALUE);
            java.util.Arrays.fill(top,Byte.MIN_VALUE);
            var layout=circuit.layout(st);
            // Clear platform corridors and the open-air forecourt, not a deep
            // rectangular pit over the entire 204 m site.
            mark(-24,-16,-102,102,6);mark(1,9,-102,102,6);
            mark(9,56,-20,20,3);
            for(var b:layout.boxes()){
                if(b.part()==LocalStation.Part.STAIR&&b.x0()>=56){
                    // Remove only the headroom over the twenty-one risers.
                    // Below the deck, leave the hillside and foundations intact.
                    double foot=site.y()-y+b.y1();
                    int low=Math.max(-7,(int)Math.floor(foot+1e-6));
                    int high=(int)Math.floor(foot+1.90);
                    double frac=(dz!=0?site.x()-ox:site.z()-oz);
                    int sign=dz!=0?dz:-dx;
                    int start=sign>0?(int)Math.floor(frac+b.x0()):1-(int)Math.ceil(frac-b.x0());
                    int end=sign>0?(int)Math.ceil(frac+b.x1())-1:-(int)Math.floor(frac-b.x1());
                    mark(start,end,-7,7,low,high);
                }else if(b.part()==LocalStation.Part.ROOF||b.part()==LocalStation.Part.WALKABLE||b.part()==LocalStation.Part.STAIR){
                    double over=b.part()==LocalStation.Part.ROOF?.62:1.91;
                    mark((int)Math.floor(b.x0()),(int)Math.ceil(b.x1()),(int)Math.floor(b.z0()),
                         (int)Math.ceil(b.z1()),Math.min(21,(int)Math.ceil(b.y1()+over)));
                }
            }
        }
        void mark(int a,int b,int c,int d,int height){
            mark(a,b,c,d,0,height);
        }
        void mark(int a,int b,int c,int d,int low,int height){
            for(int u=Math.max(-30,a);u<=Math.min(70,b);u++)
                for(int v=Math.max(-102,c);v<=Math.min(102,d);v++){
                    int j=(v+102)*WIDTH+u+30;
                    if(top[j]<height)top[j]=(byte)height;
                    if(bottom[j]>low)bottom[j]=(byte)low;
                }
        }
        boolean column(int u,int v){
            if(u< -30||u>70||v< -102||v>102)return true;
            int j=(v+102)*WIDTH+u+30;
            if(top[j]<bottom[j]||done.get(j))return true;
            int x=ox+dz*u+dx*v,z=oz-dx*u+dz*v;
            if(!works.rowBudget(30)||!world.loaded(x,z))return false;
            boolean prune=false;
            for(int h=bottom[j];h<=top[j];h++){
                var k=works.inspect(x,y+h,z);
                if(k==TRUNK||k==LEAVES){prune=true;continue;}
                if(Earthworks.natural(k)&&!works.excavate(x,y+h,z,AIR))return false;
            }
            // Protected materials are never broken on the approaches or in the hall.
            if(prune&&!works.clearTree(x,z,bottom[j],top[j]))return false;
            done.set(j);return true;
        }
    }
    private void smallStation(int st,int u,int v){
        StationPatch p=stations[st];
        if(p==null)stations[st]=p=new StationPatch(st);
        // The observed footpath and station entrance take precedence over empty far platform.
        for(int i=-3;i<=3&&works.space();i++)for(int j=-3;j<=3&&works.space();j++){
            p.column(u+i,v+j);
            p.column(42+i,j);
        }
        for(int i=0;i<384&&works.space();i++){
            int index=p.cursor++ % p.top.length;
            int row=index/WIDTH,localV=row%2==0?row/2:-(row+1)/2;
            p.column(index%WIDTH-30,localV);
            if(p.cursor>=p.top.length)p.cursor=0;
        }
    }
}
