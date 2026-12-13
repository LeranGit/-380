package rail380.geometry;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Immutable, chord-parameterised natural cubic through waypoints. Public distances
 * are 3D arc lengths in blocks. No chunk or block access on any query.
 */
public final class Route {
    public static final double TRAIN_LENGTH = 204.0;
    public static final double NORMAL_ACCEL = 1.0; // gameplay target, m/s^2
    private static final int PIECE_LIMIT = 131072;

    public record Point(double x, double y, double z) {
        private Point plus(Point q) { return new Point(x + q.x, y + q.y, z + q.z); }
        private Point minus(Point q) { return new Point(x - q.x, y - q.y, z - q.z); }
        private Point scale(double r) { return new Point(r * x, r * y, r * z); }
        private Point cross(Point q) {
            return new Point(y*q.z - z*q.y, z*q.x - x*q.z, x*q.y - y*q.x);
        }
        private double dot(Point q) { return x*q.x + y*q.y + z*q.z; }
        private double norm() { return Math.sqrt(dot(this)); }
        private boolean finite() {
            return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z);
        }
    }

    /** Minecraft degrees: yaw 0 is +Z, +90 is -X, pitch is negative uphill.
     * Curvature is unsigned, in inverse metres, and includes vertical curves. */
    public record Pose(double x, double y, double z, double yaw, double pitch, double curvature) {}

    private final Piece[] pieces;
    private final double length;
    private final double minRadius;

    public final boolean shuttle;
    public Route(List<Point> points) {this(points,false);}
    public Route(List<Point> points,boolean shuttle) {
        this.shuttle=shuttle;
        List<Point> p = List.copyOf(points);
        int n = p.size();
        if (n < 2) throw new IllegalArgumentException("Need at least two waypoints");
        double[] h = new double[n - 1];
        Point[] dir = new Point[n - 1];
        for (int i = 0; i < n - 1; i++) {
            Point delta = p.get(i + 1).minus(p.get(i));
            h[i] = delta.norm();
            if (!delta.finite() || !Double.isFinite(h[i]) || h[i] < .01)
                throw new IllegalArgumentException("Invalid or repeated waypoint " + (i+1));
            dir[i] = delta.scale(1 / h[i]);
        }
        Point[] m = slopes(h, dir);
        List<Piece> table = new ArrayList<>();
        for (int i = 0; i < n - 1; i++) {
            // P(t) = origin + h * (a t + b t² + c t³), 0 <= t <= 1.
            Point b = dir[i].scale(3).minus(m[i].scale(2)).minus(m[i+1]);
            Point c = m[i].plus(m[i+1]).minus(dir[i].scale(2));
            Cubic arc = new Cubic(p.get(i), h[i], m[i], b, c);
            if (!arc.forward(dir[i]))
                throw new IllegalArgumentException("Vertical or reversing section near waypoint " + i);
            subdivide(table, arc, 0, 1, 0);
        }
        pieces = table.toArray(Piece[]::new);
        length = pieces[pieces.length - 1].end;
        double k = 0;
        for (Piece pc : pieces) k = Math.max(k, pc.kBound);
        minRadius = 1 / k; // positive infinity on a straight
    }

    /** Solve the tridiagonal C2 system, natural endpoints (zero second derivative). */
    private static Point[] slopes(double[] h, Point[] d) {
        int last = h.length;
        Point[] m = new Point[last + 1];
        double[] upper = new double[last];
        upper[0] = .5;
        m[0] = d[0].scale(1.5);
        for (int i = 1; i < last; i++) {
            double left = h[i] / (h[i-1] + h[i]);
            double right = 1 - left;
            double pivot = 2 - left * upper[i-1];
            upper[i] = right / pivot;
            m[i] = d[i-1].scale(3 * left).plus(d[i].scale(3 * right))
                    .minus(m[i-1].scale(left)).scale(1 / pivot);
        }
        m[last] = d[last-1].scale(3).minus(m[last-1]).scale(1 / (2 - upper[last-1]));
        for (int i = last - 1; i >= 0; i--) m[i] = m[i].minus(m[i+1].scale(upper[i]));
        return m;
    }

    private record Cubic(Point origin, double h, Point a, Point b, Point c) {
        Point pos(double t) {
            return origin.plus(a.plus(b.plus(c.scale(t)).scale(t)).scale(t * h));
        }
        Point d(double t) { return a.plus(b.scale(2*t)).plus(c.scale(3*t*t)); }
        Point dd(double t) { return b.scale(2).plus(c.scale(6*t)); }
        double speed(double t) {
            double x = a.x + t * (2*b.x + t*3*c.x);
            double y = a.y + t * (2*b.y + t*3*c.y);
            double z = a.z + t * (2*b.z + t*3*c.z);
            return h * Math.sqrt(x*x + y*y + z*z);
        }
        boolean forward(Point dir) {
            // Minimum horizontal tangent projection is at an endpoint or a quadratic vertex.
            Point q = new Point(dir.x, 0, dir.z);
            double min = Math.min(a.dot(q), d(1).dot(q));
            double u = 3 * c.dot(q);
            if (u > 0) {
                double t = -b.dot(q) / u;
                if (t > 0 && t < 1) min = Math.min(min, d(t).dot(q));
            }
            return min > 1e-7;
        }
        double integrate(double lo, double hi) {
            // Five-point Gauss-Legendre quadrature on a bounded-variation piece.
            double mid = .5 * (lo + hi), half = .5 * (hi - lo);
            double q1 = .5384693101056831 * half, q2 = .9061798459386640 * half;
            return half * (.5688888888888889 * speed(mid)
                    + .4786286704993665 * (speed(mid-q1) + speed(mid+q1))
                    + .2369268850561891 * (speed(mid-q2) + speed(mid+q2)));
        }
    }

    private record Piece(Cubic arc, double lo, double hi, double start, double end, double kBound) {
        double parameter(double s) {
            if (s <= start) return lo;
            if (s >= end) return hi;
            double t = lo + (hi-lo) * ((s-start) / (end-start));
            for (int i = 0; i < 4; i++) {
                double err = arc.integrate(lo, t) - (s - start);
                if (Math.abs(err) < 1e-9) break;
                t = Math.max(lo, Math.min(hi, t - err / arc.speed(t)));
            }
            return t;
        }
    }

    private static void subdivide(List<Piece> out, Cubic arc, double lo, double hi, int depth) {
        double mid = .5 * (lo + hi);
        Point v0 = arc.d(lo), vm = arc.d(mid), v2 = arc.d(hi);
        // Both d and d x dd are quadratic. Their Bezier control hulls bound
        // the tangent projection from below and cross-product norm from above.
        Point v1 = vm.scale(2).minus(v0.plus(v2).scale(.5));
        Point n0 = v0.cross(arc.dd(lo)), n2 = v2.cross(arc.dd(hi));
        Point n1 = vm.cross(arc.dd(mid)).scale(2).minus(n0.plus(n2).scale(.5));
        double nMax = Math.max(n0.norm(), Math.max(n1.norm(), n2.norm()));
        double norm = vm.norm();
        double deviation = Math.max(v0.minus(vm).norm(),
                Math.max(v1.minus(vm).norm(), v2.minus(vm).norm()));
        double vMin = Math.min(vm.dot(v0), Math.min(vm.dot(v1), vm.dot(v2))) / norm;
        double bound = nMax / (arc.h * vMin * vMin * vMin);
        if (deviation > .06 * norm || (bound > 1e-8 && arc.h * (hi-lo) > 32)) {
            if (depth >= 28) throw new IllegalArgumentException("Curve needs more waypoints");
            subdivide(out, arc, lo, mid, depth + 1);
            subdivide(out, arc, mid, hi, depth + 1);
            return;
        }
        double start = out.isEmpty() ? 0 : out.get(out.size() - 1).end;
        double end = start + arc.integrate(lo, hi);
        if (out.size() >= PIECE_LIMIT || !(end > start) || !Double.isFinite(end)
                || !Double.isFinite(bound) || bound < 0)
            throw new IllegalArgumentException("Route too large or ill-conditioned");
        out.add(new Piece(arc, lo, hi, start, end, bound));
    }

    public double length() { return length; }
    /** Conservative lower bound in metres. */
    public double minRadius() { return minRadius; }

    private Piece find(double s) {
        int lo = 0, hi = pieces.length - 1;
        while (lo < hi) {
            int m = (lo + hi) >>> 1;
            if (s > pieces[m].end) lo = m + 1;
            else hi = m;
        }
        return pieces[lo];
    }

    private static Pose pose(Point p, Point d, double curvature) {
        return new Pose(p.x, p.y, p.z, Math.toDegrees(Math.atan2(-d.x, d.z)),
                Math.toDegrees(Math.atan2(-d.y, Math.hypot(d.x, d.z))), curvature);
    }

    /** Exact spline position at numerical arc length s, tangent extension at both ends. */
    public Pose at(double s) {
        if (!Double.isFinite(s)) throw new IllegalArgumentException("Non-finite distance");
        Piece pc = find(s);
        Cubic arc = pc.arc;
        double t = pc.parameter(s);
        Point p = arc.pos(t), v = arc.d(t);
        double speed = v.norm();
        if (s < 0 || s > length) {
            double extra = s < 0 ? s : s - length;
            return pose(p.plus(v.scale(extra / speed)), v, 0);
        }
        return pose(p, v, v.cross(arc.dd(t)).norm() / (arc.h * speed * speed * speed));
    }

    /** Rigid body centred on a chord between the two bogies. */
    public Pose car(double centerS, double bogieSpacing) {
        if (!(bogieSpacing > 0 && Double.isFinite(bogieSpacing)))
            throw new IllegalArgumentException("Invalid bogie spacing");
        Pose back = at(centerS - .5 * bogieSpacing), front = at(centerS + .5 * bogieSpacing);
        Point a = new Point(back.x, back.y, back.z), b = new Point(front.x, front.y, front.z);
        return pose(a.plus(b).scale(.5), b.minus(a), Math.max(back.curvature, front.curvature));
    }

    public double[][] speedLimits(double capKmh) { return speedLimits(capKmh, false); }

    private record Restriction(double release, double kmh) {}

    /**
     * Returns {starts, kmh}, for nose distance from the selected departure end.
     * Sweep intervals extended by the full consist length. The minimum remains
     * active until the last car has cleared the curve. No brake lead is added here.
     */
    public double[][] speedLimits(double capKmh, boolean reverse) {
        if (!(capKmh >= 1 && Double.isFinite(capKmh)))
            throw new IllegalArgumentException("Invalid speed cap");
        int n = pieces.length, used = 0, next = 0;
        double[] starts = new double[2*n], kmh = new double[2*n];
        ArrayDeque<Restriction> active = new ArrayDeque<>();
        while (true) {
            Piece pc = next < n ? pieces[reverse ? n - 1 - next : next] : null;
            double entry = pc == null ? length : (reverse ? length - pc.end : pc.start);
            double release = active.isEmpty() ? length : active.getFirst().release;
            double s = Math.min(entry, release);
            if (s >= length) break;
            while (!active.isEmpty() && active.getFirst().release <= s) active.removeFirst();
            if (pc != null && entry <= s) {
                double limit = Math.min(capKmh, Math.floor(3.6 * Math.sqrt(NORMAL_ACCEL / pc.kBound)));
                if (limit < 1) throw new IllegalArgumentException("Curve too tight for 1 km/h");
                double end = reverse ? length - pc.start : pc.end;
                while (!active.isEmpty() && active.getLast().kmh >= limit) active.removeLast();
                active.addLast(new Restriction(end + TRAIN_LENGTH, limit));
                next++;
            }
            double k = active.getFirst().kmh;
            if (used == 0 || k != kmh[used-1]) {
                starts[used] = s;
                kmh[used++] = k;
            }
        }
        return new double[][] { Arrays.copyOf(starts, used), Arrays.copyOf(kmh, used) };
    }
}
