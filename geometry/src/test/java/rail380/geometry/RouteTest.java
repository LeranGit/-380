package rail380.geometry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import rail380.geometry.Route.Point;
import rail380.geometry.Route.Pose;

/** Run with plain Java. Tests throw even if the JVM assertion flag is missing. */
public final class RouteTest {
    private static void check(boolean test, String why) {
        if (!test) throw new AssertionError(why);
    }
    private static void close(double x, double y, double eps, String why) {
        check(Math.abs(x-y) <= eps, why + ": " + x + " vs " + y);
    }
    private static double distance(Pose a, Pose b) {
        return Math.hypot(a.x() - b.x(), Math.hypot(a.y() - b.y(), a.z() - b.z()));
    }
    private static void verifyInput() {
        Point p = new Point(0, 70, 0);
        List<List<Point>> broken = List.of(List.of(p), List.of(p,p),
                List.of(p, new Point(0, 71, 0)), List.of(p,new Point(Double.NaN, 0, 1)),
                List.of(p, new Point(0,70,800), p));
        for (List<Point> points : broken) {
            boolean rejected = false;
            try { new Route(points); } catch (IllegalArgumentException ex) { rejected = true; }
            check(rejected, "Must reject " + points);
        }
    }
    private static void straight() {
        List<Point> p = new ArrayList<>();
        for (int i = 0; i <= 10; i++) p.add(new Point(20,64,8000*i));
        Route longLine = new Route(p);
        close(longLine.length(), 80000, 1e-8, "80 km");
        for (double s : new double[]{-204,0,.05,204,8000,79999.95,80000,80204}) {
            Pose q = longLine.at(s);
            close(q.z(),s,1e-8,"linear position");
            close(q.yaw(),0,1e-8,"+Z");
            close(q.pitch(),0,1e-8,"level");
            close(q.curvature(),0,1e-12,"straight");
        }
        for (boolean rev : new boolean[]{false,true}) {
            double[][] lim = longLine.speedLimits(380,rev);
            check(lim[0].length == 1 && lim[0][0] == 0 && lim[1][0] == 380,"long straight cap");
        }
        Route hill = new Route(List.of(new Point(0,0,0), new Point(-300,400,0)));
        close(hill.length(),500,1e-8,"hill length");
        close(hill.at(-50).x(),30,1e-8,"hill tangent before start");
        close(hill.at(550).y(),440,1e-8,"hill tangent beyond end");
        close(hill.at(400).yaw(),90,1e-8,"-X");
        close(hill.at(400).pitch(),-53.13010235415598,1e-8,"uphill pitch");
        System.out.println("straight 80 km, extension, orientation, invalid inputs: PASS");
    }

    // Analytic natural spline on first half has z=L(t-1), x=W(3t-t³)/2.
    private static final double W = 450, L = 1200;
    private static final Route ARC = new Route(List.of(new Point(0,70,-L),
            new Point(W,70,0), new Point(0,70,L)));
    private static double speed(double t) { return Math.hypot(L, 1.5*W*(1-t*t)); }
    private static void analytic() {
        int n = 20000;
        double half = 0, err = 0, kErr = 0, naive = 0;
        for (int i = 1; i <= n; i++) {
            double t = (double)i/n;
            half += (speed(t-1.0/n) + 4*speed(t-.5/n) + speed(t))/(6*n);
            double exactX = W*t*(3-t*t)/2;
            Pose current = ARC.at(half);
            err = Math.max(err, Math.hypot(current.x()-exactX, current.z()-L*(t-1)));
            kErr = Math.max(kErr, Math.abs(current.curvature() - 3*L*W*t/Math.pow(speed(t),3)));
            naive = Math.max(naive, Math.abs(.5*ARC.length()*t - half));
        }
        double lengthErr = Math.abs(ARC.length()-2*half);
        System.out.printf("linear-parameter baseline %.4f m | arc inversion %.3g m | length %.3g m | curvature %.3g /m%n",
                naive, err, lengthErr, kErr);
        check(err < 1e-6 && lengthErr < 1e-6 && kErr < 1e-10,"analytic tolerances");
        check(naive > 10,"baseline must distinguish inversion");
        close(ARC.at(half).x(),W,1e-7,"middle waypoint");
        double radius = L*L/(3*W);
        check(ARC.minRadius() <= radius + 1e-8 && ARC.minRadius() >= .98*radius,
                "tight, conservative radius");
    }

    private static Pose end(Pose body, double d) {
        double yaw = Math.toRadians(body.yaw()), pitch = Math.toRadians(body.pitch());
        return new Pose(body.x()-d*Math.cos(pitch)*Math.sin(yaw), body.y()-d*Math.sin(pitch),
                body.z()+d*Math.cos(pitch)*Math.cos(yaw), 0, 0, 0);
    }

    private static void consist() {
        double minGap = 10, maxGap = 0, maxOffset = 0;
        for (double s = Route.TRAIN_LENGTH; s < ARC.length(); s += 380.0/3.6/20) {
            Pose prior = null;
            for (int i = 0; i < 8; i++) {
                double center = s - (i+.5)*25.5;
                Pose car = ARC.car(center,17.5);
                maxOffset = Math.max(maxOffset, distance(ARC.at(center),car));
                if (prior != null) {
                    double gap = distance(end(prior,-12.55), end(car,12.55));
                    minGap = Math.min(minGap,gap);
                    maxGap = Math.max(maxGap,gap);
                }
                prior = car;
            }
        }
        System.out.printf("8 cars, 17.5 m bogie centres: nominal coupler gap [%.5f, %.5f] m, max centre offset %.5f m%n",
                minGap,maxGap,maxOffset);
        check(minGap > .38 && maxGap < .42 && maxOffset < .04,"coupler and offset");
    }

    private static double limitAt(double[][] limits, double s) {
        int i = Arrays.binarySearch(limits[0], s);
        return limits[1][i < 0 ? -i-2 : i];
    }
    private static void limits() {
        double peak = 0, naivePeak = 0;
        long checks = 0;
        Random rng = new Random(380L);
        for (int round = 0; round < 12; round++) {
            List<Point> points = new ArrayList<>();
            double z = -28900000;
            for (int i = 0; i < 10; i++) {
                points.add(new Point(28600000+rng.nextDouble()*140, 70+rng.nextDouble()*7, z));
                z += 460 + rng.nextDouble()*600;
            }
            Route route = new Route(points);
            for (boolean reverse : new boolean[]{false,true}) {
                double[][] limits = route.speedLimits(380,reverse);
                check(limits.length==2 && limits[0].length==limits[1].length && limits[0][0]==0,
                        "shape and start");
                for (int i=0;i<limits[0].length;i++) {
                    check(limits[0][i]<route.length() && (i==0 || limits[0][i]>limits[0][i-1]),
                            "strict positions");
                    check(limits[1][i]>0 && limits[1][i]<=380 &&
                            (i==0 || limits[1][i]!=limits[1][i-1]),"positive, coalesced cap");
                }
                for (double s=0; s<route.length(); s+=3.75) {
                    double v = limitAt(limits,s)/3.6;
                    double k = route.at(reverse ? route.length()-s : s).curvature();
                    double naiveV = Math.min(380/3.6,Math.sqrt(Route.NORMAL_ACCEL / k));
                    for (int j=0;j<=16;j++) {
                        double x = s - j*12.75;
                        double local = route.at(reverse ? route.length()-x : x).curvature();
                        peak = Math.max(peak, v*v*local);
                        naivePeak = Math.max(naivePeak, naiveV*naiveV*local);
                        checks++;
                    }
                }
            }
        }
        System.out.printf("%d consist samples, both directions: nose-only %.5f m/s² | 204 m envelope %.5f m/s²%n",
                checks,naivePeak,peak);
        check(peak <= Route.NORMAL_ACCEL+1e-8 && naivePeak > 1.5,"tail protection");
    }

    private static void bench() {
        List<Point> p = new ArrayList<>();
        for (int i = 0; i <= 100; i++) p.add(new Point(250*Math.sin(.61*i),76,800*i));
        Route longCurve = new Route(p);
        double sum = 0;
        int n = 400000;
        for (int pass = 0; pass < 3; pass++) {
            long start = System.nanoTime();
            for (int i = 0; i < n; i++) {
                double s = (i * 5.278) % longCurve.length();
                Pose q = longCurve.car(s,17.5);
                sum += q.x() + q.yaw() + q.curvature();
            }
            double us = (System.nanoTime()-start)*1e-3*8/n;
            if (pass == 2) System.out.printf("query-only, 8 rigid cars, %.2f km: %.3f µs/consist, sum %.2f%n",
                    longCurve.length()/1000,us,sum);
        }
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.ROOT);
        verifyInput();
        straight();
        analytic();
        consist();
        limits();
        if (args.length>0 && args[0].equals("--bench")) bench();
        System.out.println("RouteTest PASS");
    }
}
