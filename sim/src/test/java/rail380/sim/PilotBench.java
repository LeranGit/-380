package rail380.sim;

import java.util.Arrays;
import java.util.Locale;

/** Standalone cost estimates, outside Minecraft. No timing thresholds in tests. */
public final class PilotBench {
    private static volatile double sink;
    private static volatile Pilot built;
    private record Line(double length, double[] starts, double[] caps) {
        Pilot plan() { return new Pilot(length, 350, starts, caps, 8); }
    }

    private static Line line(int n) {
        double[] starts = new double[n], caps = new double[n];
        double length = n == 1 ? 6_500 : n * 120;
        for (int i = 0; i < n; i++) {
            starts[i] = i * 120;
            caps[i] = n == 1 ? 350 : 210 + Math.floor(Math.cos(.13 * i) * 130);
        }
        return new Line(length, starts, caps);
    }

    private static long trial(Pilot model, int n, boolean perCar) {
        Pilot[] clocks = new Pilot[perCar ? n * 8 : n];
        for (int i = 0; i < clocks.length; i++) {
            clocks[i] = model.fork();
            clocks[i].restoreTicks((i / (perCar ? 8 : 1)) * model.durationTicks() / n);
        }
        int frames = Math.max(800, 50_000 / n);
        double value = 0;
        long t = System.nanoTime();
        for (int f = 0; f < frames; f++) {
            for (int i = 0; i < n; i++) {
                if (!perCar) {
                    Pilot p = clocks[i];
                    if (p.arrived()) p.restoreTicks(0);
                    p.step();
                    for (int car = 0; car < 8; car++) value += p.s() - car * 25.5;
                } else {
                    for (int car = 0; car < 8; car++) {
                        Pilot p = clocks[8 * i + car];
                        if (p.arrived()) p.restoreTicks(0);
                        p.step();
                        value += p.s() - car * 25.5;
                    }
                }
            }
        }
        long elapsed = System.nanoTime() - t;
        sink = value;
        return elapsed / frames;
    }

    private static void run(Line line, int fleet) {
        Pilot plan = line.plan();
        long[] one = new long[15], eight = new long[15], build = new long[15];
        for (int i = -8; i < one.length; i++) {
            long before = System.nanoTime();
            for (int j = 0; j < 12; j++) built = line.plan();
            long time = (System.nanoTime() - before) / 12;
            boolean flip = (i & 1) == 0;
            long first = trial(plan, fleet, flip);
            double value = sink;
            long second = trial(plan, fleet, !flip);
            if (value != sink) throw new AssertionError("different distances");
            if (i >= 0) {
                one[i] = flip ? second : first;
                eight[i] = flip ? first : second;
                build[i] = time;
            }
        }
        Arrays.sort(build);
        Arrays.sort(one);
        Arrays.sort(eight);
        System.out.printf("%d,%d,%.2f,%d,%d,%d,%d,%.2f%n",line.starts.length, fleet, build[7] / 1000.,
                one[7], one[1], one[13], eight[7], (double)eight[7] / one[7]);
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.ROOT);
        System.out.println("zones,trains,build_one_us,shared_ns_per_fleet_tick,shared_p10_ns,shared_p90_ns,eight_clocks_ns_per_fleet_tick,ratio");
        run(line(1), 1);
        run(line(1), 64);
        run(line(64), 64);
        run(line(512), 256);
    }
}
