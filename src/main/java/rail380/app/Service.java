package rail380.app;

import rail380.geometry.Route;
import rail380.sim.Pilot;

/** Each consist runs in its own local track coordinates. Changing the active cab never moves the physical carriages. */
public final class Service {
    public static final int DWELL=300, LONG_DWELL=1200;
    public int stopTime(){return line.shuttle()?LONG_DWELL:DWELL;}
    public enum State { READY, RUNNING, DWELLING, PAUSED, BUFFERING }
    public final Line line;
    public final Route route;
    private final Pilot out, back;
    private boolean reverse, enabled, waiting;
    private int dwell;
    private boolean second;
    public boolean second(){return second;}
    public int station(int lane){return Stations.stop(second,reverse,lane);}
    public double remaining(){return (line.shuttle()?Line.SPACING:route.length()-Line.LENGTH)-pilot().s();}
    public boolean leavingReverse(){return dwell>0&&(!line.shuttle()||second)?!reverse:reverse;}
    public double base(){return line.shuttle()&&second?(reverse?-Line.SPACING:Line.SPACING):0;}
    private int coach;
    // A table belongs to one occupied seat on this physical train. It is never
    // saved after dismount, carried to another coach or copied to its opposite.
    public static final int TABLE_STROKE=12;
    private int tableStep,tableCoach;
    private boolean tableOpen;
    public int tableStep(){return tableStep;}
    public int tableCoach(){return tableStep==0?0:tableCoach;}
    public int tableCode(){return (tableCoach()<<4)|tableStep;}
    public boolean toggleTable(){
        if(coach==0||walking())return false;
        if(tableCoach!=coach)tableStep=0;
        tableCoach=coach;tableOpen=!tableOpen;
        return true;
    }
    public boolean tickTable(){
        if(walking()||coach!=tableCoach)tableOpen=false;
        int old=tableStep;
        tableStep=Math.clamp(old+(tableOpen?1:-1),0,TABLE_STROKE);
        if(tableStep==0)tableCoach=0;
        return old!=tableStep;
    }
    private final Gangway passage=new Gangway();
    private double walk=-1;
    private boolean waitForRelease;
    public Gangway passage(){return passage;}
    public boolean walking(){return walk>=0;}
    public double along(){return walking()?walk:Gangway.seated(coach);}
    public void sit(){walk=-1;waitForRelease=true;}
    /** Vanilla mount input is expressed in the passenger's view coordinates. */
    public boolean walk(double forward,double viewYaw,java.util.function.Predicate<Route.Pose> loaded){
        if(coach==0||!Double.isFinite(forward)||!Double.isFinite(viewYaw))return false;
        if(Math.abs(forward)<.2){waitForRelease=false;return false;}
        if(waitForRelease)return false;
        double yaw=route.car(seatS(false),17.5).yaw();
        double axis=Math.signum(forward)*Math.cos(Math.toRadians(viewYaw-yaw));
        if(Math.abs(axis)<.2)return false;
        double from=along(),to=passage.move(from,from+axis*Gangway.STEP);
        if(Math.abs(to-from)<1e-8)return false;
        int car=Gangway.coachAt(to);
        if(!loaded.test(coachPose(route,car,nose()-(reverse?0:Line.LENGTH)+coachOffset(car),to)))return false;
        walk=to;
        coach=car;
        return true;
    }
    public int coach(){return coach;}
    public void coach(int number){
        if(number<0||number>8)throw new IllegalArgumentException("车厢应为 1 至 8");
        coach=number;walk=-1;waitForRelease=false;tableStep=tableCoach=0;tableOpen=false;
    }
    public void initialStop(){
        if(line.shuttle())restore(false,out.durationTicks()-1800,0,true,false);
        else if(Stations.valid(route))restore(true,back.durationTicks(),65,false);
    }
    public Service(Line line) {
        this.line=line;
        route=line.route();
        out=line.plan(route,false); back=line.plan(route,true);
    }
    public Pilot pilot(){return reverse?back:out;}
    public boolean reverse(){return reverse;}
    public boolean enabled(){return enabled;}
    public int dwell(){return dwell;}
    public double nose(){return base()+(reverse ? route.length()-Line.LENGTH-pilot().s() : Line.LENGTH+pilot().s());}
    public double speed(){return state()==State.RUNNING?pilot().v()*3.6:0;}
    public boolean atStop(){return dwell>0 || pilot().ticks()==0;}
    public State state(){
        if(!enabled) return pilot().ticks()==0?State.READY:State.PAUSED;
        if(dwell>0)return State.DWELLING;
        return waiting?State.BUFFERING:State.RUNNING;
    }
    public void run(boolean active){enabled=active;waiting=false;}
    public void restore(boolean rev,long ticks,int stop,boolean active){
        restore(rev,ticks,stop,active,false);
    }
    public void restore(boolean rev,long ticks,int stop,boolean active,boolean leg2){
        if(leg2&&!line.shuttle())throw new IllegalArgumentException("Invalid leg");
        Pilot p=rev?back:out;
        if(stop<0||stop>stopTime()||((ticks==p.durationTicks())!=(stop>0)))throw new IllegalArgumentException("Invalid dwell");
        p.restoreTicks(ticks);reverse=rev;second=leg2;dwell=stop;enabled=active;waiting=false;
    }
    public void tick(boolean ready){
        if(!enabled)return;
        if(dwell>0) {
            if(--dwell==0) {
                if(!line.shuttle()||second)reverse=!reverse;
                if(line.shuttle())second=!second;
                pilot().restoreTicks(0);
                waiting=!ready;
            }
            return;
        }
        waiting=!ready;
        if(waiting)return;
        pilot().step();
        if(pilot().arrived())dwell=stopTime();
    }
    /** Which physical end of the train the rider occupies, independent of direction. */
    public double seatS(boolean highEnd) {
        double left=nose()-(reverse?0:Line.LENGTH);
        if(coach!=0)return left+coachOffset(coach);
        return left+(highEnd?Line.LENGTH-8.35:8.35);
    }
    public Route.Pose seatPose(boolean high, double s) {
        return coach!=0?coachPose(route,coach,s,walk):seatPose(route,high,s);
    }
    public static double coachOffset(int coach){
        return (8.5-coach)*Stations.PITCH;
    }
    /** Eye in the aisle seat of a saloon, at the same longitudinal position on every trip. */
    public static Route.Pose coachPose(Route route,int coach,double s){
        return coachPose(route,coach,s,-1);
    }
    /** s remains the car centre so the same transform applies on grades and in curves. */
    public static Route.Pose coachPose(Route route,int coach,double s,double walk){
        Route.Pose p=route.car(s,17.5);
        double yaw=Math.toRadians(p.yaw()),pitch=Math.toRadians(p.pitch());
        boolean head=coach==1||coach==8;
        int face=coach<=4?1:-1;
        double z=(walk>=0?walk:Gangway.seated(coach))-coachOffset(coach);
        double x=walk>=0?Gangway.lateral(coach,z):(head?-.71:-.815)*face;
        double f=z*Math.cos(pitch)+2.55*Math.sin(pitch);
        return new Route.Pose(p.x()+x*Math.cos(yaw)-f*Math.sin(yaw),
                p.y()+2.55*(Math.cos(pitch)-1)-z*Math.sin(pitch),
                p.z()+x*Math.sin(yaw)+f*Math.cos(yaw),p.yaw()+(face==1?0:180),
                p.pitch()*face,p.curvature());
    }
    public static Route.Pose seatPose(Route route,boolean high, double s) {
        double center=s+(high?-4.4:4.4);
        Route.Pose car=route.car(center,17.5);
        double yaw=Math.toRadians(car.yaw()), pitch=Math.toRadians(car.pitch());
        double dir=high?4.4:-4.4;
        double f=dir*Math.cos(pitch)+2.55*Math.sin(pitch);
        return new Route.Pose(car.x()-f*Math.sin(yaw),
            car.y()+2.55*(Math.cos(pitch)-1)-dir*Math.sin(pitch),car.z()+f*Math.cos(yaw),
            car.yaw()+(high?0:180), high?car.pitch():-car.pitch(),car.curvature());
    }
    public Route.Pose nextSeat(boolean highEnd) {
        double ahead=pilot().positionAt(pilot().ticks()+1)-pilot().s();
        return seatPose(highEnd,seatS(highEnd)+(reverse?-ahead:ahead));
    }
    public Sample sample(int revision,long seq,boolean onboard, boolean highEnd) {
        return sample(revision,seq,onboard?1:0,highEnd);
    }
    public Sample sample(int revision, long seq, int mount, boolean highEnd){
        return new Sample(revision,seq,reverse,pilot().ticks(),dwell,state(),mount,highEnd,mount==0?0:coach,second,0,mount==0?-1:walk);
    }
    public record Sample(int revision,long sequence,boolean reverse,long tick,int dwell,State state,
                         int mount,boolean highEnd,int coach,boolean second,int lane,double walk) {
        public Sample(int revision,long sequence,boolean reverse,long tick,int dwell,State state,
                int mount,boolean highEnd,int coach,boolean second,int lane){
            this(revision,sequence,reverse,tick,dwell,state,mount,highEnd,coach,second,lane,-1);
        }
        public double along(){return walk>=0?walk:Gangway.seated(coach);}
        public Sample(int r,long seq,boolean rev,long t,int d,State st,int m,boolean high,int c){
            this(r,seq,rev,t,d,st,m,high,c,false,0);
        }
        public Sample atLane(int i){return new Sample(revision,sequence,reverse,tick,dwell,state,mount,highEnd,coach,second,i,walk);}
        public boolean onboard(){return mount!=0;} }
}
