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
    private Circuit.Motion motion;
    public Service(Circuit c,int index) {
        line=new Line(c.variant(index),350,1,c.line.points(),true);
        route=c.path; out=back=null; reverse=true;
        sync(Circuit.at(0),true,false);
    }
    public void sync(Circuit.Motion position,boolean running,boolean blocked){
        if(!(route instanceof Circuit.Path))throw new IllegalStateException("not a ring train");
        motion=position; enabled=running; waiting=blocked; dwell=motion.door();
    }
    public Circuit.Motion motion(){return motion;}
    private boolean reverse, enabled, waiting;
    private int dwell;
    private boolean second;
    public boolean second(){return second;}
    public int station(int lane){return motion!=null?motion.station():Stations.stop(second,reverse,lane);}
    public double remaining(){return motion!=null?motion.remaining():(line.shuttle()?Line.SPACING:route.length()-Line.LENGTH)-pilot().s();}
    public boolean leavingReverse(){return dwell>0&&(!line.shuttle()||second)?!reverse:reverse;}
    public double base(){return line.shuttle()&&second?(reverse?-Line.SPACING:Line.SPACING):0;}
    private int coach,seat;
    // A table belongs to one occupied seat on this physical train. It is never
    // saved after dismount, carried to another coach or copied to its opposite.
    public static final int TABLE_STROKE=12;
    private int tableStep,tableCoach,tableSeat;
    private boolean tableOpen;
    public int tableStep(){return tableStep;}
    public int tableCoach(){return tableStep==0?0:tableCoach;}
    public int tableSeat(){return tableStep==0?0:tableSeat;}
    public int tableCode(){return (tableSeat()<<8)|(tableCoach()<<4)|tableStep;}
    public boolean toggleTable(){
        if(coach==0||walking())return false;
        if(tableCoach!=coach||tableSeat!=seat)tableStep=0;
        tableCoach=coach;tableSeat=seat;tableOpen=!tableOpen;
        return true;
    }
    public boolean tickTable(){
        if(walking()||coach!=tableCoach||seat!=tableSeat)tableOpen=false;
        int old=tableStep;
        tableStep=Math.clamp(old+(tableOpen?1:-1),0,TABLE_STROKE);
        if(tableStep==0)tableCoach=0;
        return old!=tableStep;
    }
    private final Gangway passage=new Gangway();
    private double walk=-1,lateral;
    private boolean waitForRelease;
    public Gangway passage(){return passage;}
    public boolean walking(){return walk>=0;}
    public int seat(){return seat;}
    public double along(){return walking()?walk:Seating.along(coach,seat,reverse);}
    public double side(){return walking()?lateral:Seating.side(coach,seat);}
    public Route.Pose selectedPose(int code){
        checkSeat(code);
        return seatedPose(route,coach,seatS(false),code,reverse);
    }
    private void checkSeat(int code){
        if(coach==0||!Seating.valid(coach,code))throw new IllegalArgumentException("本车没有这个座位");
    }
    public void sit(){sit(Seating.nearest(coach,along(),side(),reverse));}
    public void sit(int code){
        checkSeat(code);
        if(walking()||code!=seat)resetTable();
        seat=code;walk=-1;waitForRelease=true;
    }
    public void foldTable(){tableOpen=false;}
    public boolean footstep(Gangway.Position p,java.util.function.Predicate<Route.Pose> loaded){
        if(!walking()||Gangway.coachAt(p.along())!=coach||
                Math.hypot(p.along()-walk,p.side()-lateral)>.21||
                Math.abs(Gangway.bound(p.along(),p.side(),reverse)-p.side())>1e-6)return false;
        return enter(p.along(),p.side(),loaded);
    }
    public boolean rise(java.util.function.Predicate<Route.Pose> loaded){
        if(walking()||coach==0||tableStep!=0)return false;
        double gap=SeatSteps.gap(coach,seat,reverse);
        if(!enter(gap,side(),loaded))return false;
        waitForRelease=false;return true;
    }
    private void resetTable(){
        tableStep=tableCoach=tableSeat=0;tableOpen=false;
    }
    /** Server movement may supply a swept collision predicate as well as
     * chunk availability. A rejected step must not commit a ghost position. */
    @FunctionalInterface public interface Footpath extends java.util.function.Predicate<Route.Pose> {
        boolean clear(Route.Pose pos,double foot);
        @Override default boolean test(Route.Pose pos){return clear(pos,sole(0));}
    }
    private boolean enter(double to,double x,java.util.function.Predicate<Route.Pose> loaded){
        int car=Gangway.coachAt(to);
        var pose=coachPose(route,car,nose()-(reverse?0:Line.LENGTH)+coachOffset(car),to,x);
        if(!(loaded instanceof Footpath path?path.clear(pose,sole(x)):loaded.test(pose)))return false;
        walk=to;lateral=x;coach=car;seat=0;tableOpen=false;
        return true;
    }
    /** Stand in the aisle next to the selected row, never in a seat back. */
    public boolean stand(java.util.function.Predicate<Route.Pose> loaded){
        if(coach==0||walking())return false;
        double s=along();
        if(!enter(s,Gangway.lateral(coach,s-coachOffset(coach)),loaded))return false;
        waitForRelease=false;return true;
    }
    // The live door is a short, continuous path between the vestibule wall
    // and ordinary vanilla foot movement. Never snap to the centre of the car.
    // Centre of a standard player stopped against the open-gate seam =
    // 1.905 + 0.30. Keep their whole box OUTSIDE the train (outer side 1.83)
    // until permission and the moving frame are both acquired. Disembark on
    // the platform side, clear of both seam and boarding interval.
    public static final double DOCK=1.905,SILL=2.46;
    /** Vanilla eye is 1.62 m above standing feet. The coach camera is lower
     * than the station, but detaching at that height would embed the player
     * 18 cm INSIDE the platform on a real client. Rise to the boarding ramp
     * before release. The centimetres of clearance cover tracker quantisation. */
    public static double sole(double side){return 1.11+Math.clamp((side-1.30)/.59,0,1)*.035;}
    public static double eyeAt(double side){
        double u=Math.clamp((side-1.30)/.59,0.0,1.0);
        return Seating.EYE+(1.11+1.62+.035-Seating.EYE)*u*u*(3.-2.*u);
    }
    public static boolean atDock(double x){return x>DOCK+.24&&x<DOCK+.34;}
    private static final double VESTIBULE=1.26;
    /** Sitting near a closed door or flying into range is not a request.
     * The last stride must point inwards through the same door. */
    public static boolean towardDock(int lane,Passenger.Place before,Passenger.Place now){
        if(lane!=0&&lane!=1||before==null||now==null)return false;
        double dx=(before.x()-now.x())*(lane==0?1:-1);
        double dz=before.z()-now.z();
        return dx>1e-5&&dx*dx+dz*dz<=4&&Math.abs(before.y()-now.y())<.50;
    }
    public static boolean atPortal(int car,double along){
        if(car<1||car>8||!Double.isFinite(along))return false;
        double z=along-coachOffset(car);
        return Math.abs(Math.abs(z)-Stations.GAP)<=.435001&&Stations.gate(8-car,z<0?-1:1);
    }
    public boolean green(){
        return dwell()>0&&Stations.boarding(motion!=null?dwell():Stations.doors(dwell(),route.shuttle));
    }
    /** Test the actual world foot position, not just its assigned bay.
     * Call before creating a mount; callers commit only after a successful join. */
    public Passenger.Place threshold(int car,double x,double y,double z){
        if(!green()||car<1||car>8)return null;
        var at=Passenger.local(route.car(carCentre(car),17.5),x,y,z);
        if(!atDock(at.x())||Math.abs(at.y()-1.11)>=.18||
                !atPortal(car,coachOffset(car)+at.z()))return null;
        return at;
    }
    public void boardOnFoot(int car,Passenger.Place at){
        if(!green()||at==null||!atDock(at.x())||Math.abs(at.y()-1.11)>=.18
                ||!atPortal(car,coachOffset(car)+at.z()))throw new IllegalArgumentException("请从已开启的车门上车");
        coach(car);walk=coachOffset(car)+at.z();lateral=at.x();
    }
    /** Only an intentional step across a live door threshold can dismount.
     * The outward local axis reverses in world space on the return line. */
    public boolean exits(double forward,double sideways,double yaw){
        if(!walking()||coach==0||waitForRelease||lateral<SILL-1e-6||!green())return false;
        if(!atPortal(coach,along()))return false;
        double norm=Math.hypot(forward,sideways);
        if(!Double.isFinite(yaw)||!Double.isFinite(norm)||norm<.2)return false;
        double a=Math.toRadians(yaw-route.car(seatS(false),17.5).yaw());
        return sideways*Math.cos(a)-forward*Math.sin(a)>norm*.50;
    }

    public boolean walk(double forward,double viewYaw,java.util.function.Predicate<Route.Pose> loaded){
        return walk(forward,0,viewYaw,loaded);
    }
    /** Relative WASD input from the vanilla mount. Positive sideways is left.
     * The walking speed cap also applies to diagonal input and diagonal yaw. */
    public boolean walk(double forward,double sideways,double viewYaw,java.util.function.Predicate<Route.Pose> loaded){
        if(coach==0||!Double.isFinite(forward)||!Double.isFinite(sideways)||!Double.isFinite(viewYaw))return false;
        if(walking()&&lateral>VESTIBULE&&atPortal(coach,walk)&&!green())
            return enter(walk,Math.max(VESTIBULE,lateral-Gangway.STEP),loaded);
        double length=Math.hypot(forward,sideways);
        if(length<.2){waitForRelease=false;return false;}
        if(waitForRelease||!Double.isFinite(length))return false;
        double angle=Math.toRadians(viewYaw-route.car(seatS(false),17.5).yaw());
        double c=Math.cos(angle),s=Math.sin(angle);
        double dz=(forward/length*c+sideways/length*s)*Gangway.STEP;
        double dx=(sideways/length*c-forward/length*s)*Gangway.STEP;
        double from=along(),x=walking()?lateral:Gangway.lateral(coach,from-coachOffset(coach));
        if(walking()&&green()&&atPortal(coach,from)&&(x>VESTIBULE||x+dx>VESTIBULE)){
            double centre=coachOffset(coach)+Math.copySign(Stations.GAP,from-coachOffset(coach));
            double to=Math.clamp(from+dz,centre-.435,centre+.435);
            return enter(to,Math.min(SILL,x+dx),loaded);
        }
        var next=passage.step(from,x,dz,dx,reverse);
        if(walking()&&Math.abs(next.along()-from)<1e-8&&Math.abs(next.side()-x)<1e-8)return false;
        return enter(next.along(),next.side(),loaded);
    }
    public int coach(){return coach;}
    public void coach(int number){
        if(number<0||number>8)throw new IllegalArgumentException("车厢应为 1 至 8");
        coach=number;seat=0;walk=-1;waitForRelease=false;resetTable();
    }
    private double carCentre(int car){return nose()-(reverse?0:Line.LENGTH)+coachOffset(car);}
    private int doorEnd(int car,double x,double z){
        if(car<1||car>8)throw new IllegalArgumentException("车厢应为 1 至 8");
        if(car==1)return -1;
        if(car==8)return 1;
        var centre=route.car(carCentre(car),17.5);
        double angle=Math.toRadians(centre.yaw());
        double localZ=(z-centre.z())*Math.cos(angle)-(x-centre.x())*Math.sin(angle);
        return localZ>0?1:-1;
    }
    /** The arriving passenger faces into the saloon through the nearer portal. */
    public Route.Pose doorPose(int car,double x,double z){
        int end=doorEnd(car,x,z);
        var p=coachPose(route,car,carCentre(car),coachOffset(car)+end*Stations.GAP,0);
        if(end*Seating.face(car)<0)return p;
        return new Route.Pose(p.x(),p.y(),p.z(),p.yaw()+180,-p.pitch(),p.curvature());
    }
    public void boardAtDoor(int car){
        restorePlace(car,coachOffset(car)-Seating.face(car)*Stations.GAP,0,0);
    }
    public void boardAtDoor(int car,double x,double z){
        restorePlace(car,coachOffset(car)+doorEnd(car,x,z)*Stations.GAP,0,0);
    }
    /** For a return after teleportation keep a local position, never stale
     * world coordinates. A negative distance denotes a seated passenger. */
    public Route.Pose placePose(int car,double distance,double side,int code){
        if(car<1||car>8||!Seating.valid(car,code))throw new IllegalArgumentException("无效的车厢或座位");
        if(distance==-1)return seatedPose(route,car,carCentre(car),code,reverse);
        if(code!=0||!Double.isFinite(distance)||!Double.isFinite(side)||distance<Gangway.END
                ||distance>Line.LENGTH-Gangway.END||Gangway.coachAt(distance)!=car
                ||Math.abs(Gangway.bound(distance,side,reverse)-side)>1e-6)
            throw new IllegalArgumentException("无效的车内位置");
        return coachPose(route,car,carCentre(car),distance,side);
    }
    public void restorePlace(int car,double distance,double side,int code){
        placePose(car,distance,side,code);
        coach(car);
        if(distance<0)sit(code);
        else {walk=distance;lateral=side;}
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
    public double nose(){return motion!=null?motion.nose():base()+(reverse ? route.length()-Line.LENGTH-pilot().s() : Line.LENGTH+pilot().s());}
    public double speed(){return state()==State.RUNNING?(motion!=null?motion.kmh():pilot().v()*3.6):0;}
    public boolean atStop(){return dwell>0 || (motion!=null?motion.tick():pilot().ticks())==0;}
    public State state(){
        if(!enabled) return (motion!=null?motion.tick():pilot().ticks())==0?State.READY:State.PAUSED;
        // A held clock must never advertise a countdown to departure.
        if(waiting)return State.BUFFERING;
        return dwell>0?State.DWELLING:State.RUNNING;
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
                if(!line.shuttle()||second){
                    reverse=!reverse;
                    resetTable();
                    // A rotating row can occupy the old footwell. For a walker
                    // in that gap use the unobstructed aisle instead.
                    if(walking()&&Gangway.bound(walk,lateral,reverse)!=lateral)
                        lateral=Gangway.lateral(coach,walk-coachOffset(coach));
                }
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
        return coach==0?seatPose(route,high,s)
                :walking()?coachPose(route,coach,s,along(),side()):seatedPose(route,coach,s,seat,reverse);
    }
    public static Route.Pose seatedPose(Route route,int coach,double s,int code,boolean reverse){
        var p=coachPose(route,coach,s,Seating.along(coach,code,reverse),Seating.side(coach,code));
        if(Seating.facing(coach,reverse)>0)return p;
        return new Route.Pose(p.x(),p.y(),p.z(),p.yaw()+180,-p.pitch(),p.curvature());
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
        double along=walk>=0?walk:Seating.along(coach,0);
        double x=walk>=0?Gangway.lateral(coach,along-coachOffset(coach)):Seating.side(coach,0);
        return coachPose(route,coach,s,along,x);
    }
    public static Route.Pose coachPose(Route route,int coach,double s,double along,double x){
        Route.Pose p=route.car(s,17.5);
        double yaw=Math.toRadians(p.yaw()),pitch=Math.toRadians(p.pitch());
        int face=Seating.face(coach);
        double z=along-coachOffset(coach);
        double f=z*Math.cos(pitch)+Seating.EYE*Math.sin(pitch);
        return new Route.Pose(p.x()+x*Math.cos(yaw)-f*Math.sin(yaw),
                p.y()+Seating.EYE*(Math.cos(pitch)-1)-z*Math.sin(pitch),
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
        double ahead=motion!=null?motion.step():pilot().positionAt(pilot().ticks()+1)-pilot().s();
        return seatPose(highEnd,seatS(highEnd)+(reverse?-ahead:ahead));
    }
    public Sample sample(int revision,long seq,boolean onboard, boolean highEnd) {
        return sample(revision,seq,onboard?1:0,highEnd);
    }
    public Sample sample(int revision, long seq, int mount, boolean highEnd){
        return new Sample(revision,seq,reverse,motion!=null?motion.tick():pilot().ticks(),dwell,state(),mount,highEnd,mount==0?0:coach,second,0,mount==0?-1:walk,mount==0?0:side(),mount==0?0:seat);
    }
    public record Sample(int revision,long sequence,boolean reverse,long tick,int dwell,State state,
                         int mount,boolean highEnd,int coach,boolean second,int lane,double walk,double side,int seat) {
        public Sample(int revision,long sequence,boolean reverse,long tick,int dwell,State state,
                int mount,boolean highEnd,int coach,boolean second,int lane,double walk){
            this(revision,sequence,reverse,tick,dwell,state,mount,highEnd,coach,second,lane,walk,
                walk<0?Seating.side(coach,0):Gangway.lateral(coach,walk-coachOffset(coach)),0);
        }
        public Sample(int revision,long sequence,boolean reverse,long tick,int dwell,State state,
                int mount,boolean highEnd,int coach,boolean second,int lane){
            this(revision,sequence,reverse,tick,dwell,state,mount,highEnd,coach,second,lane,-1);
        }
        public double along(){return walk>=0?walk:Seating.along(coach,seat,reverse);}
        public Sample(int r,long seq,boolean rev,long t,int d,State st,int m,boolean high,int c){
            this(r,seq,rev,t,d,st,m,high,c,false,0);
        }
        public Sample atLane(int i){return new Sample(revision,sequence,reverse,tick,dwell,state,mount,highEnd,coach,second,i,walk,side,seat);}
        public boolean onboard(){return mount!=0;} }
}
