package rail380.app;

import java.util.BitSet;
import rail380.geometry.Route;
import static rail380.app.Earthworks.Kind.*;

/** Non-generating bounded construction using the same decreasing chainage as the circuit trains. */
public final class LoopWorks {
    private static final double AXIAL = .50004; // Arc/chord sagitta over half a metre at R>4000 m.
    private static final int SWATH=5;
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
            if(Math.abs(v)<=200&&u>=-82&&u<=StationAccess.FRONT){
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

    /**
     * Rasterise the architect's actual union of volumes. A single min/max
     * height per column would dig out hills below overhangs and footbridges.
     * Coordinates are transformed about the exact, possibly fractional site
     * origin; the computational grid is centred on world voxels instead.
     */
    private final class StationPatch {
        // One or more 64-cell slices per column. A low station, a tall tower
        // or both in the same building need not share a fixed rail-relative cap.
        private static final double EPS=1e-7;
        final int ox,oz,x0,z0,width,depth,entrance,entryZ,forecourt,plazaZ,base,layers;
        final double du,dv,height;
        final long[] mask;
        final BitSet pending;
        int cursor;
        int left(double x){return (int)Math.floor(x+.5+EPS);}
        int right(double x){return (int)Math.ceil(x+.5-EPS);}
        StationPatch(int st){
            var site=circuit.site(st);
            ox=(int)Math.floor(site.x());oz=(int)Math.floor(site.z());
            du=dz*(ox+.5-site.x())-dx*(oz+.5-site.z());
            dv=dx*(ox+.5-site.x())+dz*(oz+.5-site.z());
            height=site.y()-y;
            var layout=circuit.layout(st);
            var entry=layout.anchor(LocalStation.Spot.ENTRY);
            var plaza=layout.anchor(LocalStation.Spot.FORECOURT);
            entrance=(int)Math.round(entry.x()-du);entryZ=(int)Math.round(entry.z()-dv);
            forecourt=(int)Math.round(plaza.x()-du);plazaZ=(int)Math.round(plaza.z()-dv);
            int lo=Integer.MAX_VALUE,hi=Integer.MIN_VALUE,back=lo,front=hi;
            int bottom=320-y,top=-64-y;
            for(var p:layout.clearances()){
                lo=Math.min(lo,left(p.x0()-du));hi=Math.max(hi,right(p.x1()-du));
                back=Math.min(back,left(p.z0()-dv));front=Math.max(front,right(p.z1()-dv));
                bottom=Math.min(bottom,(int)Math.floor(height+p.floor()+EPS));
                top=Math.max(top,(int)Math.ceil(height+p.top()-EPS));
            }
            x0=lo;z0=back;width=hi-lo;depth=front-back;
            base=Math.max(bottom,-64-y);top=Math.min(top,320-y);
            layers=Math.max(1,(top-base+63)/64);
            int area=Math.multiplyExact(width,depth);
            mask=new long[Math.multiplyExact(layers,area)];
            pending=new BitSet(area);
            for(var p:layout.clearances()){
                int first=Math.max(0,(int)Math.floor(height+p.floor()+EPS)-base);
                int last=Math.min(top,(int)Math.ceil(height+p.top()-EPS))-base;
                if(first>=last)continue;
                int u0=left(p.x0()-du)-x0,u1=right(p.x1()-du)-x0;
                int v0=left(p.z0()-dv)-z0,v1=right(p.z1()-dv)-z0;
                for(int layer=first/64;layer*64<last;layer++){
                    int low=Math.max(0,first-layer*64),high=Math.min(64,last-layer*64);
                    long bits=(-1L<<low)&(-1L>>>(64-high));
                    for(int v=v0;v<v1;v++){
                        int j=v*width;
                        pending.set(j+u0,j+u1);
                        for(int i=j+u0;i<j+u1;i++)mask[i*layers+layer]|=bits;
                    }
                }
            }
            cursor=Math.max(0,-z0*width);
        }
        int cell(int u,int h,int v){
            if(u<x0||u>=x0+width||v<z0||v>=z0+depth||h<base||h>=base+64*layers)return -1;
            int j=(v-z0)*width+u-x0,k=h-base;
            return (mask[j*layers+k/64]&(1L<<(k%64)))==0?-1:j;
        }
        void near(int u,int v){
            if(u<x0||u>=x0+width||v<z0||v>=z0+depth)return;
            int j=(v-z0)*width+u-x0;
            if(pending.get(j))column(j);
        }
        void column(int j){
            int u=j%width+x0,v=j/width+z0;
            int x=ox+dz*u+dx*v,z=oz-dx*u+dz*v;
            if(!world.loaded(x,z))return;
            for(int layer=0;layer<layers;layer++){
                long bits=mask[j*layers+layer];
                while(bits!=0){
                    int a=Long.numberOfTrailingZeros(bits);
                    int n=Long.numberOfTrailingZeros(~(bits>>>a));
                    if(!works.rowBudget(n))return;
                    int low=base+layer*64+a,high=low+n-1;
                    boolean prune=false;
                    for(int h=low;h<=high;h++){
                        var k=works.inspect(x,y+h,z);
                        if(k==TRUNK||k==LEAVES){prune=true;continue;}
                        if(Earthworks.natural(k)&&!works.excavate(x,y+h,z,AIR))return;
                    }
                    // Earthworks' tree mask is at most one slice wide.
                    if(prune&&!works.clearTree(x,z,low,high))return;
                    bits=a+n==64?0:bits&(-1L<<(a+n));
                }
            }
            // A missing chunk or incomplete write stays pending, not "finished".
            pending.clear(j);
        }
        void sweep(){
            int origin=cursor;
            boolean wrapped=false;
            for(int n=0;n<640&&works.space();n++){
                int next=pending.nextSetBit(cursor);
                if(next<0){
                    if(wrapped||origin==0){cursor=0;return;}
                    wrapped=true;cursor=0;next=pending.nextSetBit(0);
                }
                if(next<0||wrapped&&next>=origin){cursor=origin;return;}
                cursor=next+1;
                column(next);
            }
        }
    }
    /**
     * The custom architectural boxes participate in entity, not vanilla liquid,
     * collision. Seal just the exterior faces of a built below-grade district.
     * The voxel map is exactly the one used for excavation. Do not fill lakes,
     * touch neighbouring chunks, or affect a bucket poured inside a finished hall.
     */
    public boolean exteriorFlow(int fx,int fy,int fz,int tx,int ty,int tz){
        if(ty>=y||ty<y-32)return false;
        int u=works.lateral(tx+.5,tz+.5);
        if(u<=StationAccess.BACK||u>=StationAccess.FRONT)return false;
        int s=works.chainage(tx+.5,tz+.5);
        if(s<0||s>Circuit.L)return false;
        int i=circuit.nearest(tx+.5,tz+.5),v=s-Circuit.center(i);
        if(Circuit.main(i)||Math.abs(v)>=StationAccess.HALF||!StationAccess.below(circuit.layout(i)))return false;
        var patch=stations[i];
        if(patch==null)stations[i]=patch=new StationPatch(i);
        int into=patch.cell(u,ty-y,v);
        if(into<0)return false;
        int from=patch.cell(works.lateral(fx+.5,fz+.5),fy-y,works.chainage(fx+.5,fz+.5)-Circuit.center(i));
        return from<0||patch.pending.get(from)&&!patch.pending.get(into);
    }

    private void smallStation(int st,int u,int v){
        StationPatch p=stations[st];
        if(p==null)stations[st]=p=new StationPatch(st);
        // Prioritise the observer, the entrance and the plaza command landing.
        for(int d=0;d<=3&&works.space();d++)
            for(int i=-d;i<=d&&works.space();i++)for(int j=-d;j<=d&&works.space();j++){
                if(Math.max(Math.abs(i),Math.abs(j))!=d)continue;
                p.near(u+i,v+j);
                p.near(p.entrance+i,p.entryZ+j);
                p.near(p.forecourt+i,p.plazaZ+j);
            }
        p.sweep();
    }
}
