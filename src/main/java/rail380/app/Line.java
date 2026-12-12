package rail380.app;

import java.util.*;
import rail380.geometry.Route;
import rail380.geometry.Route.Point;
import rail380.sim.Pilot;

/** Waypoints refer to track ends. At departure the leading nose is 204 m into the track. */
public record Line(String variant, int cap, int compression, List<Point> points) {
    public static final int MAX_POINTS = 128;
    public static final double LENGTH = Route.TRAIN_LENGTH;
    public Line {
        points = List.copyOf(points);
        if (points.size()<2 || points.size()>MAX_POINTS || !variant.matches("[ABCD]")
                || cap<40 || cap>380 || compression<1 || compression>16)
            throw new IllegalArgumentException("车型 A/B/C/D，限速 40–380，压缩 1–16，控制点 2–128 个");
        double total=0;
        for(int i=0;i<points.size();i++){
            Point p=points.get(i);
            if (!(Math.abs(p.x())<29_990_000 && Math.abs(p.z())<29_990_000 && p.y()>=-50 && p.y()<=308))
                throw new IllegalArgumentException("控制点超出主世界范围");
            if(i>0) {
                Point q=points.get(i-1);
                double d=Math.hypot(p.x()-q.x(), p.z()-q.z());
                if (d<30 || Math.abs(p.y()-q.y())>d*.04) throw new IllegalArgumentException("点间至少 30 格，坡度不超过 4%");
                total+=d;
            }
        }
        if(total>120_000) throw new IllegalArgumentException("线路过长");
    }

    public static Line demo(String variant, double x, double y, double z, float yaw, boolean real, boolean curve) {
        double angle = Math.rint(yaw/90.0)*Math.PI/2;
        double dx = -Math.sin(angle), dz = Math.cos(angle);
        List<Point> points = new ArrayList<>();
        double run = real ? 44_000 : curve ? 9_000 : 8_000;
        for(int i=0; i<=8; i++){
            double s = (run + LENGTH)*i/8 - 191.25;
            double side = curve ? switch (i) {case 3 -> 160; case 4 -> 610; case 5 -> 840; case 6,7,8 -> 860;default -> 0;} : 0;
            points.add(new Point(x + s*dx + (side+7)*dz, Math.min(300,y+7), z + s*dz - (side+7)*dx));
        }
        return new Line(variant,real||curve?350:380,real?1:16,points);
    }

    public Route route() {
        var r = new Route(points);
        if (r.minRadius()<250 || r.length()<300 || r.length()>125000)
            throw new IllegalArgumentException("线路长度需 300–125000 米且最小半径至少 250 米");
        for (int i=0; i<=Math.ceil(r.length()/32);i++) {
            var pose = r.at(Math.min(i*32,r.length()));
            if (pose.y() < -55 || pose.y()>312 || Math.abs(pose.pitch())>3
                || Math.abs(pose.x())>=29_999_000 || Math.abs(pose.z())>=29_999_000)
                throw new IllegalArgumentException("平滑后线路超界或坡角超过 3°");
        }
        return r;
    }

    public Pilot plan(Route r, boolean reverse) {
        double[][] zones = r.speedLimits(cap,reverse);
        int at=0;
        while (at+1<zones[0].length && zones[0][at+1]<=LENGTH) at++;
        double[] starts=Arrays.copyOfRange(zones[0],at,zones[0].length);
        double[] limits=Arrays.copyOfRange(zones[1],at,zones[1].length);
        starts[0]=0;
        for(int i=1;i<starts.length;i++)starts[i]-=LENGTH;
        return new Pilot(r.length()-LENGTH,cap,starts,limits,compression);
    }
}
