package workload;

import process.*;
import process.Process;
import simulation.Config;
import java.util.*;

/** Generates random workloads with a fixed seed so results can be reproduced. */
public class WorkloadGenerator {

    public static final String UNIFORM = "Uniform";
    public static final String EXPONENTIAL = "Exponential";
    public static final String HEAVY_TAILED = "Heavy-Tailed (Pareto)";

    /** Creates count mixed processes with the chosen I/O ratio, burst distribution, and seed. */
    public static Workload generate(int count, double ioRatio, String dist, long seed, Config config) {
        Random rnd = new Random(seed);
        List<Process> list = new ArrayList<>();
        int n = Math.max(2, count);
        int[] ticketPool = {25, 50, 100, 150, 200};

        for (int i = 1; i <= n; i++) {
            boolean isIo = rnd.nextDouble() < ioRatio;
            // First 3 processes arrive at t=0 so the CPU is busy immediately
            double arrival = (i <= 3) ? 0 : Math.round(rnd.nextDouble() * Math.max(10, n * 2.5));
            int bursts = isIo ? (3 + rnd.nextInt(3)) : (1 + rnd.nextInt(2));
            double[] cpu = new double[bursts];
            double[] io = new double[bursts - 1];

            for (int b = 0; b < bursts; b++) {
                double v = isIo ? sample(rnd, dist, 2, 5) : sample(rnd, dist, 8, 35);
                cpu[b] = Math.max(1, Math.round(v));
            }
            for (int b = 0; b < io.length; b++) {
                io[b] = isIo ? (6 + rnd.nextInt(15)) : (2 + rnd.nextInt(5));
            }

            int prio = 1 + rnd.nextInt(10);
            int nice = -10 + rnd.nextInt(26);
            int tickets = ticketPool[rnd.nextInt(ticketPool.length)];
            list.add(isIo
                    ? new IoProcess("P" + i, arrival, prio, nice, tickets, cpu, io)
                    : new CpuProcess("P" + i, arrival, prio, nice, tickets, cpu, io));
        }

        list.sort((a, b) -> Double.compare(a.arrivalTime, b.arrivalTime));
        return new Workload("Synthetic (" + dist + ", N=" + n + ", seed=" + seed + ")", config.copy(), list);
    }

    /** Generates a random burst duration using Uniform, Exponential, or Pareto distribution. */
    private static double sample(Random rnd, String dist, double min, double max) {
        double u = Math.max(0.0001, rnd.nextDouble()); // avoid log(0) or division by zero
        if (UNIFORM.equals(dist)) return min + u * (max - min);
        if (EXPONENTIAL.equals(dist)) return Math.min(min - Math.log(u) * ((min + max) / 2.5), max * 2);
        // Pareto heavy-tail: mostly short jobs with a few very long ones (capped so Gantt stays readable)
        return Math.min(min / Math.pow(u, 1.0 / 1.35), max * 3.5);
    }
}
