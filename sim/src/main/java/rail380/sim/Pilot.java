package rail380.sim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.TreeMap;

/**
 * One-way, flat-track control for an eight-car CRH380A. One step per game tick.
 * All public kinematic quantities use metres and seconds; speed inputs use km/h.
 * The immutable motion plan contains phases, never an entry per block or tick.
 */
public final class Pilot {
    private static final double MASS = 452_000, INERTIA = 1.06;
    private static final double THRUST = 213_000, POWER = 9_600_000;
    private static final double BRAKE = 0.67, WINDOW = 4, BIN = 0.25;
    private static final double SPEED_EPS = 1e-9;
    private static final int TPS = 20;
    private final double length, width, duration;
    private final Phase[] phases;
    private long tick;
    private double fraction, s, v, a;

    public Pilot(double lengthMeters, double maxKmh, double[] limitStarts, double[] limitKmh) {
        this(lengthMeters, maxKmh, limitStarts, limitKmh, 1);
    }

    /** compression C runs the same trajectory in 1/C the distance and time. */
    public Pilot(double lengthMeters, double maxKmh, double[] limitStarts, double[] limitKmh,
                 double compression) {
        this(lengthMeters,maxKmh,limitStarts,limitKmh,compression,false);
    }

    /** Normal-time, level, eight-car service. Calibrated to the public 350 km/h benchmark. */
    public static Pilot shuttle(double distance){
        return new Pilot(distance,350,new double[]{0},new double[]{350},1,true);
    }
    private Pilot(double lengthMeters,double maxKmh,double[] limitStarts,double[] limitKmh,double compression,boolean shuttle){
        if (!(lengthMeters > 0 && lengthMeters <= 100_000_000)
                || !(maxKmh >= 1 && maxKmh <= 380)
                || !(compression >= 1 && compression <= 16)
                || limitStarts == null || limitKmh == null || limitStarts.length == 0
                || limitStarts.length != limitKmh.length || limitStarts[0] != 0)
            throw new IllegalArgumentException("Invalid line, speed, limits or compression");
        length = lengthMeters;
        width = WINDOW / compression;
        var plan = new Planner(length, maxKmh / 3.6, compression,shuttle);
        plan.build(limitStarts, limitKmh);
        phases = plan.motion.toArray(Phase[]::new);
        duration = plan.time + width;
    }

    public double s() { return s; }
    public double v() { return v; }
    public double a() { return a; }
    public boolean arrived() { return tick + fraction >= duration * TPS; }
    public long ticks() { return tick; }
    public long durationTicks() { return (long) Math.ceil(duration * TPS); }

    private Pilot(Pilot plan) {
        length = plan.length;
        width = plan.width;
        duration = plan.duration;
        phases = plan.phases;
    }

    /** Fresh departure on the same immutable plan, independent clock, O(1) storage. */
    public Pilot fork() { return new Pilot(this); }

    /** Read-only fractional game tick, clamped to rest outside the trip. */
    public double positionAt(double tickTime) {
        if (!Double.isFinite(tickTime)) throw new IllegalArgumentException("Invalid time");
        if (tickTime <= 0) return 0;
        if (tickTime >= duration * TPS) return length;
        return sample(tickTime / TPS, false);
    }

    public void step() {
        if (!arrived()) {
            tick++;
            evaluate();
        }
    }

    /** Deterministic save/load for normal trips. Recreate with identical line parameters. */
    public void restoreTicks(long ticks) {
        if (ticks < 0 || ticks > durationTicks()) throw new IllegalArgumentException("Invalid tick");
        tick = ticks;
        fraction = 0;
        evaluate();
    }

    /** Resume at the planned velocity for a position, including between two ticks.
     *  After a fractional seek persist s() and seek again to retain the fractional tick. */
    public void seek(double meters) {
        if (!(meters >= 0 && meters <= length)) throw new IllegalArgumentException("Invalid distance");
        if (meters == 0 || meters == length) {
            restoreTicks(meters == 0 ? 0 : durationTicks());
            return;
        }
        double lo = 0, hi = duration * TPS;
        for (int i = 0; i < 64; i++) {
            double mid = (lo + hi) * .5;
            if (positionAt(mid) < meters) lo = mid; else hi = mid;
        }
        tick = (long) lo;
        fraction = lo - tick;
        evaluate();
    }

    private void evaluate() {
        if (arrived()) {
            tick = durationTicks();
            fraction = 0;
            s = length;
            v = a = 0;
        } else s = sample((tick + fraction) / TPS, true);
    }

    private record Phase(double t, double x, double u, double acceleration) {}

    // Average an exact piecewise quadratic trajectory over [now - width, now].
    // The train rests before departure and after the last braking phase.
    private double sample(double now, boolean updateMotion) {
        int i = 0, hi = phases.length;
        while (i + 1 < hi) {
            int mid = (i + hi) >>> 1;
            if (phases[mid].t - now <= -width) i = mid; else hi = mid;
        }
        double xSum = 0, vSum = 0, aSum = 0;
        while (i < phases.length && phases[i].t < now) {
            Phase p = phases[i++];
            // Subtract the clock first. A non-binary window such as 4/3 s must
            // retain its width even many hours into a journey.
            double left = Math.max(p.t - now, -width);
            double right = i == phases.length ? 0 : Math.min(0, phases[i].t - now);
            double dt = right - left, m = now - p.t + (left + right) * .5;
            // Exact interval mean of a quadratic is midpoint + a * dt² / 24.
            xSum += dt * (p.x + p.u * m + p.acceleration * (.5 * m * m + dt * dt / 24));
            if (updateMotion) {
                vSum += dt * (p.u + p.acceleration * m);
                aSum += dt * p.acceleration;
            }
        }
        if (updateMotion) {
            v = Math.max(0, vSum / width);
            a = aSum / width;
        }
        return Math.max(0, Math.min(length, xSum / width));
    }

    private record Edge(double x, double speed, int delta) {}
    private record Zone(double x, double end, double cap) {}

    private static final class Planner {
        final double length, top, scale, brake;
        final ArrayList<Phase> motion = new ArrayList<>();
        double x, u, time;

        final boolean shuttle;
        Planner(double length, double top, double scale,boolean shuttle) {
            this.shuttle=shuttle;
            this.length = length;
            this.top = top;
            this.scale = scale;
            brake = BRAKE * scale;
        }

        void build(double[] starts, double[] caps) {
            // Widen low speed zones so that the time average cannot straddle a
            // limit transition while still carrying velocity from outside it.
            var edges = new ArrayList<Edge>();
            for (int i = 0; i < starts.length; i++) {
                if (!(starts[i] >= 0 && starts[i] <= length && (i == 0 || starts[i] > starts[i - 1]))
                        || !(caps[i] >= 1 && Double.isFinite(caps[i])))
                    throw new IllegalArgumentException("Invalid speed zone " + i);
                if (starts[i] == length) continue;
                double cap = Math.min(top, caps[i] / 3.6);
                double end = i + 1 < starts.length ? starts[i + 1] : length;
                double pad = (cap * WINDOW / 2 + BRAKE * WINDOW * WINDOW / 6) / scale;
                edges.add(new Edge(Math.max(0, starts[i] - pad), cap, 1));
                edges.add(new Edge(Math.min(length, end + pad), cap, -1));
            }
            edges.sort(Comparator.comparingDouble(Edge::x));
            var active = new TreeMap<Double, Integer>();
            var zones = new ArrayList<Zone>();
            double from = 0;
            for (Edge e : edges) {
                if (e.x > from) {
                    double cap = active.firstKey();
                    if (!zones.isEmpty() && zones.get(zones.size() - 1).cap == cap)
                        from = zones.remove(zones.size() - 1).x;
                    zones.add(new Zone(from, e.x, cap));
                    from = e.x;
                }
                if (active.merge(e.speed, e.delta, Integer::sum) == 0) active.remove(e.speed);
            }
            // Propagate each downstream constraint all the way back to the start.
            double[] entry = new double[zones.size() + 1];
            for (int i = zones.size() - 1; i >= 0; i--) {
                Zone z = zones.get(i);
                entry[i] = Math.min(z.cap, Math.sqrt(entry[i+1] * entry[i+1] + 2 * brake * (z.end - z.x)));
            }
            for (int i = 0; i < zones.size(); i++) {
                Zone z = zones.get(i);
                advance(z.end, z.cap, Math.min(z.cap, entry[i + 1]));
            }
            motion.add(new Phase(time, length, 0, 0));
        }

        private double traction(double upper) {
            // Upper sample speed bounds the force needed by the smoothed state.
            double v = Math.min(top, upper + BRAKE * WINDOW / 2);
            double k = 3.6 * v;
            // Effective load and rolling resistance are simulator parameters, not measured vehicle constants.
            if(shuttle){
                double mass=435000, drag=(5.6+.036*k+.00099*k*k)*(mass/1000);
                return (Math.min(200000,POWER/v)-drag)/(mass*INERTIA);
            }
            double resistance = (5.6 + .036 * k + .00121 * k * k) * (MASS / 1000);
            return scale * (Math.min(THRUST, POWER / v) - resistance) / (MASS * INERTIA);
        }

        private void advance(double end, double cap, double target) {
            while (x < end) {
                double d = end - x;
                double braking = (u * u - target * target) / (2 * brake);
                if (u > target && d - braking <= Math.max(1e-8, 8 * Math.ulp(end))) {
                    emit(end, target);
                } else if (u >= cap - SPEED_EPS) {
                    emit(end - Math.max(0, braking), u);
                } else {
                    // Nearly identical caps can otherwise imply an acceleration
                    // segment shorter than the spacing of representable positions.
                    double upper = Math.min(cap, (Math.floor((u + SPEED_EPS) / BIN) + 1) * BIN);
                    double drive = traction(upper);
                    double toBin = (upper * upper - u * u) / (2 * drive);
                    // Solve u² + 2 a y = target² + 2 b (d - y) for switching point y.
                    double toBrake = (d - braking) * brake / (drive + brake);
                    double run = Math.min(d, Math.min(toBin, toBrake));
                    double nextU = run == toBin ? upper : Math.sqrt(u * u + 2 * drive * run);
                    emit(run == d ? end : x + run, nextU);
                }
            }
        }

        private void emit(double nextX, double nextU) {
            if (!(nextX > x && nextU + u > 0)) throw new IllegalArgumentException("Unresolvable speed zone");
            double dt = 2 * (nextX - x) / (u + nextU);
            motion.add(new Phase(time, x, u, (nextU - u) / dt));
            time += dt;
            x = nextX;
            u = nextU;
        }
    }
}
