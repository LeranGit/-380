package rail380.sim;

import java.util.Locale;
import java.util.Random;

/** Deterministic, dependency-free control tests. See sim/README.md. */
public final class PilotTest {
    private static int cases;
    private static long ticks, checks;
    private static double maxError, maxExcess, maxJerk;

    private static void require(boolean condition, String what) {
        if (!condition) throw new AssertionError("line " + cases + ", total tick " + ticks + ": " + what);
    }

    private static void invalid(Runnable r) {
        try { r.run(); } catch (IllegalArgumentException ok) { return; }
        throw new AssertionError("Accepted invalid input");
    }

    private static void checkCap(Pilot p, double cap) {
        double excess = p.v() * 3.6 - cap;
        maxExcess = Math.max(maxExcess, excess);
        require(excess < 1e-6, "speed limit");
        checks++;
    }

    private static double run(String name, double length, double kmh, double scale,
                              double[] starts, double[] limits, boolean boundaries) {
        cases++;
        Pilot p = new Pilot(length, kmh, starts, limits, scale);
        require(p.s() == 0 && p.v() == 0 && p.a() == 0 && !p.arrived(), "start");
        int zone = 0;
        double peak = 0, jerk = 0, displacement = 0, accel = 0, braking = 0;
        double jLimit = .28 * scale * scale;
        int ticksAtCap = 0;
        while (!p.arrived()) {
            double x = p.s(), v = p.v(), a = p.a();
            p.step();
            ticks++;
            double dx = p.s() - x, dv = p.v() - v, da = p.a() - a;
            while (zone + 1 < starts.length && p.s() >= starts[zone + 1]) zone++;
            checkCap(p, Math.min(kmh, limits[zone]));
            if (boundaries) {
                double mid = p.positionAt(p.ticks() - .5);
                require(mid >= x - 1e-7 && mid <= p.s() + 1e-7, "fractional position");
                require(p.positionAt(p.ticks()) == p.s() && p.v() - v == dv && p.a() - a == da, "read-only sample");
            }
            require(dx >= -1e-7 && dx <= kmh / 72 + 1e-7, "displacement");
            require(p.v() >= 0 && p.a() >= -.67 * scale - 1e-6, "brake");
            // Independent force check reconstructed from output, including during transitions.
            double k = 3.6 * p.v();
            double force = p.a() / scale * (452000 * 1.06) + 452 * (5.6 + .036 * k + .00121 * k * k);
            require(force <= 213000.01 && force * p.v() <= 9600001, "power or force");
            require(Math.abs(da) * 20 <= jLimit + 1e-6, "jerk");
            require(Math.abs(dx - (v + p.v()) * .025) <= jLimit / (12 * 8000) + 1e-7, "position integral");
            require(Math.abs(dv - (a + p.a()) * .025) <= jLimit / (4 * 400) + 1e-7, "speed integral");
            if (p.ticks() == p.durationTicks() / 2) {
                double pos = p.s(), speed = p.v(), acceleration = p.a();
                long tick = p.ticks();
                Pilot other = p.fork();
                require(other.ticks() == 0 && other.s() == 0 && other.positionAt(tick) == pos, "new clock");
                other.step();
                require(p.ticks() == tick && p.s() == pos && other.ticks() == 1, "independent clocks");
                p.restoreTicks(0);
                p.restoreTicks(tick);
                require(pos == p.s() && speed == p.v() && acceleration == p.a(), "restoring tick");
            }
            peak = Math.max(peak, k);
            if (kmh - k < 1e-6) ticksAtCap++;
            jerk = Math.max(jerk, Math.abs(da) * 20);
            displacement = Math.max(displacement, dx);
            accel = Math.max(accel, p.a());
            braking = Math.max(braking, -p.a());
            require(p.ticks() <= p.durationTicks(), "bounded duration");
        }
        maxJerk = Math.max(maxJerk, jerk / (scale * scale));
        double stopError = Math.abs(p.s() - length);
        require(stopError == 0 && p.v() == 0 && p.a() == 0, "stop");
        p.step();
        require(p.s() == length && p.ticks() == p.durationTicks(), "stop stable");
        if (name != null)
            System.out.printf("%s,%.3f,%.0f,%.1f,%.2f,%.4f,%.2f,%.5f,%.5f,%.5f,%.6f,%.9f%n",
                    name, length, kmh, scale, p.ticks() / 20., peak, ticksAtCap / 20.,
                    accel, braking, jerk, displacement, stopError);
        if (boundaries) {
            for (int i = 1; i < starts.length; i++) {
                // Can be far narrower than 1 tick. Check both the edge and interior.
                p.seek(starts[i]);
                maxError = Math.max(maxError, Math.abs(p.s() - starts[i]));
                checkCap(p, Math.min(limits[i - 1], limits[i]));
                double mid = (starts[i] + (i + 1 < starts.length ? starts[i+1] : length)) / 2;
                p.seek(mid);
                maxError = Math.max(maxError, Math.abs(p.s() - mid));
                checkCap(p, limits[i]);
            }
            require(maxError < 1e-6, "seek");
        }
        return peak;
    }

    private static void comparison() {
        // R1: only the current speed limit is used until the 40 km sign.
        Pilot local = new Pilot(51_000, 350, new double[]{0}, new double[]{350});
        local.seek(40_000);
        require(local.v() * 3.6 > 349.999, "R1");
        // R2: raw braking reaches exactly 90 km/h at the sign. A centred moving
        // mean over 4 s straddles it. Solve mean x = 0 for time relative to the sign.
        double lo = 0, hi = 2, v = 25, b = .67;
        for (int i = 0; i < 50; ++i) {
            double t = (lo + hi) * .5;
            if (v * t - b * Math.pow(2 - t, 3) / 24 < 0) lo = t; else hi = t;
        }
        double unpadded = (v + b * Math.pow(2 - lo, 2) / 8) * 3.6;
        require(unpadded > 91, "R2");
        // R3: physical controller with padded zones.
        Pilot finalPlan = new Pilot(51_000, 350, new double[]{0,40_000,42_000}, new double[]{350,90,350});
        finalPlan.seek(40_000);
        double atSign = finalPlan.v() * 3.6;
        require(atSign <= 90.000001 && atSign >= 89.999, "R3");
        System.err.printf("90 km/h sign, R1 local %.6f, R2 unpadded %.6f, R3 padded %.6f km/h%n",
                local.v() * 3.6, unpadded, atSign);
    }

    private static void random(int count) {
        Random r = new Random(3802026);
        for (int i = 0; i < count; i++) {
            int n = 1 + r.nextInt(50);
            double length = 0;
            double[] starts = new double[n], limits = new double[n];
            for (int j = 0; j < n; j++) {
                starts[j] = length;
                limits[j] = i % 5 == 0 ? 1 + r.nextInt(380) : 50 + r.nextInt(331);
                length += j % 5 == 1 ? .001 + .1 * r.nextDouble() : 1 + r.nextDouble() * 1000;
            }
            double scale = switch (i % 4) {
                case 0 -> 1;
                case 1 -> 8;
                case 2 -> 16;
                default -> 1 + (i * 1.318) % 15;
            };
            run(null, length, 380, scale, starts, limits, i < 64);
        }
    }

    /** Test the spatial precision of near-coincident limits even between game ticks. */
    private static void precision(int count) {
        Random r = new Random(123);
        for (int i = 0; i < count; i++) {
            int n = 2 + r.nextInt(30);
            double[] starts = new double[n], limits = new double[n];
            double length = 0;
            for (int j = 0; j < n; j++) {
                starts[j] = length;
                limits[j] = r.nextInt(4) == 0 ? 90 + r.nextDouble() * 1e-11 : 1 + r.nextInt(380);
                length += j % 4 == 0 ? Math.pow(10, -8 + r.nextInt(7)) : 1 + r.nextDouble() * 8000;
            }
            Pilot p = new Pilot(length, 380, starts, limits, 1 + r.nextInt(16));
            for (int j = 0; j < n; j++) {
                p.seek(starts[j]);
                require(Math.abs(p.s() - starts[j]) < 1e-6, "precision case " + i);
                checkCap(p, j == 0 ? limits[0] : Math.min(limits[j - 1], limits[j]));
            }
        }
        System.err.printf("%d extra plans with nearly coincident speed limits passed%n", count);
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.ROOT);
        comparison();
        double[] zero = {0}, open = {380};
        invalid(() -> new Pilot(-1, 350, zero, open));
        invalid(() -> new Pilot(100, Double.NaN, zero, open));
        invalid(() -> new Pilot(100, 350, zero, new double[]{0}));
        invalid(() -> new Pilot(100, 350, new double[]{0,0}, new double[]{1,350}));
        invalid(() -> new Pilot(100, 350, zero, open, Double.POSITIVE_INFINITY));
        Pilot longTrip = new Pilot(60_000_000, 1, zero, open, 3);
        long epoch = longTrip.durationTicks() - 1_000;
        require(longTrip.positionAt(-1) == 0 && longTrip.positionAt(epoch + 2_000) == 60_000_000, "clock bounds");
        require(Math.abs(longTrip.positionAt(epoch + 20) - longTrip.positionAt(epoch) - 1 / 3.6) < 1e-6, "long clock");
        invalid(() -> longTrip.positionAt(Double.NaN));
        System.out.println("case,length_m,cap_kmh,compression,time_s,peak_kmh,at_cap_s,max_a_m_s2,max_brake_m_s2,max_jerk_m_s3,max_dx_m,stop_error_m");
        run("short", 1000, 350, 1, zero, open, true);
        run("local", 5000, 350, 1, zero, open, true);
        require(run("line350", 50_000, 350, 1, zero, open, true) > 349.999, "350");
        require(run("line380", 120_000, 380, 1, zero, open, true) > 379.999, "380");
        require(run("demo350", 44_000, 350, 1, zero, open, true) > 349.999, "demo 350");
        require(run("demo380", 8000, 380, 16, zero, open, true) > 379.999, "demo 380");
        require(run("compact", 6500, 350, 8, zero, open, true) > 349.999, "compact");
        run("curve",51_000,350,1,new double[]{0,40_000,42_000},new double[]{350,90,350},true);
        run("narrow", 12_000,380,16,new double[]{0,8_000,8_000.01},new double[]{380,100,380},true);
        run("crawl", 50,350,1,new double[]{0,15,21},new double[]{350,1,350},true);
        run("tiny",.002,350,1,zero,open,true);
        random(args.length == 0 ? 512 : Integer.parseInt(args[0]));
        System.err.printf("%d lines, %d ticks, %d speed checks, worst excess %.3g km/h, " +
                "worst seek error %.3g m, max jerk / C² %.6f m/s³%n", cases,ticks,checks,maxExcess,maxError,maxJerk);
        precision(args.length < 2 ? 100 : Integer.parseInt(args[1]));
    }
}
