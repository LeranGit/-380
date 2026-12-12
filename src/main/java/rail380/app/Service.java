package rail380.app;

import rail380.geometry.Route;
import rail380.sim.Pilot;

/** A single-track shuttle. Changing the active cab never moves the physical carriages. */
public final class Service {
    public static final int DWELL=300;
    public enum State { READY, RUNNING, DWELLING, PAUSED, BUFFERING }
    public final Line line;
    public final Route route;
    private final Pilot out, back;
    private boolean reverse, enabled, waiting;
    private int dwell;
    public Service(Line line) {
        this.line=line;
        route=line.route();
        out=line.plan(route,false); back=line.plan(route,true);
    }
    public Pilot pilot(){return reverse?back:out;}
    public boolean reverse(){return reverse;}
    public boolean enabled(){return enabled;}
    public int dwell(){return dwell;}
    public double nose(){return reverse ? route.length()-Line.LENGTH-pilot().s() : Line.LENGTH+pilot().s();}
    public double speed(){return state()==State.RUNNING?pilot().v()*3.6:0;}
    public boolean atStop(){return dwell>0 || pilot().ticks()==0;}
    public State state(){
        if(!enabled) return pilot().ticks()==0?State.READY:State.PAUSED;
        if(dwell>0)return State.DWELLING;
        return waiting?State.BUFFERING:State.RUNNING;
    }
    public void run(boolean active){enabled=active;waiting=false;}
    public void restore(boolean rev,long ticks,int stop,boolean active){
        Pilot p=rev?back:out;
        if(stop<0||stop>DWELL||((ticks==p.durationTicks())!=(stop>0)))throw new IllegalArgumentException("Invalid dwell");
        p.restoreTicks(ticks);reverse=rev;dwell=stop;enabled=active;waiting=false;
    }
    public void tick(boolean ready){
        if(!enabled)return;
        if(dwell>0) {
            if(--dwell==0) {
                reverse=!reverse;
                pilot().restoreTicks(0);
                waiting=!ready;
            }
            return;
        }
        waiting=!ready;
        if(waiting)return;
        pilot().step();
        if(pilot().arrived())dwell=DWELL;
    }
    /** Which physical end of the train the rider occupies, independent of direction. */
    public double seatS(boolean highEnd) {
        double left=nose()-(reverse?0:Line.LENGTH);
        return left+(highEnd?Line.LENGTH-8.35:8.35);
    }
    public Route.Pose seatPose(boolean high, double s) {
        return seatPose(route,high,s);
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
        return new Sample(revision,seq,reverse,pilot().ticks(),dwell,state(),mount,highEnd);
    }
    public record Sample(int revision,long sequence,boolean reverse,long tick,int dwell,State state,
                         int mount,boolean highEnd) { public boolean onboard(){return mount!=0;} }
}
