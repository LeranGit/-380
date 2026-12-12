import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import rail380.geometry.Route;
import rail380.geometry.Route.Point;
import rail380.sim.Pilot;

/** Cross-module regression for nose offset, direction, speed limits and end position. */
public final class GeoPilot {
    private static int runs, skipped;
    private static long ticks, samples;
    private static double peakNormal, peakExcess;

    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    private static void run(Route route, boolean reverse, double cap, double compression) {
        double[][] profile = route.speedLimits(cap, reverse);
        double offset = Route.TRAIN_LENGTH;
        int first = 0;
        while (first + 1 < profile[0].length && profile[0][first+1] <= offset) first++;
        double[] starts = Arrays.copyOfRange(profile[0], first, profile[0].length);
        double[] limits = Arrays.copyOfRange(profile[1], first, profile[1].length);
        starts[0] = 0;
        for (int i = 1; i < starts.length; i++) starts[i] -= offset;
        Pilot pilot = new Pilot(route.length() - offset, cap, starts, limits, compression);
        check(pilot.durationTicks() > 0 && pilot.durationTicks() <= 1_000_000, "duration out of range");
        int zone = 0;
        double prior = 0;
        long deadline = pilot.durationTicks();
        while (!pilot.arrived()) {
            check(pilot.ticks() < deadline, "did not arrive on time");
            pilot.step();
            check(pilot.s() >= prior - 1e-7 && pilot.v() >= 0, "backward motion");
            prior = pilot.s();
            while (zone + 1 < starts.length && starts[zone+1] <= prior) zone++;
            peakExcess = Math.max(peakExcess, pilot.v()*3.6 - limits[zone]);
            if (ticks++ % 31 == 0) {
                for (int q = 0; q <= 8; q++) {
                    double x = prior + q * offset / 8;
                    double k = route.at(reverse ? route.length() - x : x).curvature();
                    peakNormal = Math.max(peakNormal, pilot.v() * pilot.v() * k);
                    samples++;
                }
            }
        }
        check(Math.abs(pilot.s() + offset - route.length()) <= 1e-6 && pilot.v() <= 1e-6,
                "arrival position or speed");
        runs++;
    }

    public static void main(String[] args) {
        Random rng = new Random(380);
        for (int j = 0; j < 200; j++) {
            int count = rng.nextInt(2,18);
            double z = 0;
            List<Point> points = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                points.add(new Point(8000 + rng.nextDouble(-200,200), rng.nextDouble(60,80), z));
                z += rng.nextDouble(170,4000);
            }
            Route route = new Route(points);
            if (route.minRadius() < 250 || route.length() <= Route.TRAIN_LENGTH) {
                skipped++;
                continue;
            }
            for (boolean reverse : new boolean[]{false,true})
                run(route, reverse, j%2 == 0 ? 380 : 350, j%3 == 0 ? 16 : 1);
        }
        check(runs >= 300, "insufficient test coverage");
        check(peakNormal <= Route.NORMAL_ACCEL + 1e-7 && peakExcess <= 1e-6, "speed envelope");
        System.out.printf(Locale.ROOT,
                "GeoPilot PASS | %d trips | %d excluded routes | %d ticks | %d samples | max %.8f m/s² | over %.9f km/h%n",
                runs, skipped, ticks, samples, peakNormal, peakExcess);
    }
}
