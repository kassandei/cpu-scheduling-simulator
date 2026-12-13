package scheduler.advanced;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;
import java.util.TreeSet;

/**
 * Linux Completely Fair Scheduler (CFS).
 * Uses a Red-Black Tree ({@link TreeSet}, O(log N)) ordered by virtual runtime ({@code vruntime}).
 * Always running the minimum vruntime prevents starvation by construction.
 */
public class CFS extends Scheduler {

    // Official Linux kernel weight table mapping nice [-20 .. +19] to weights (nice 0 -> 1024)
    private static final int[] WEIGHTS = {
        88761, 71755, 56483, 46273, 36291, 29154, 23254, 18705, 14949, 11916,
         9548,  7620,  6100,  4904,  3906,  3121,  2501,  1991,  1586,  1277,
         1024,   820,   655,   526,   423,   335,   272,   215,   172,   137,
          110,    87,    70,    56,    45,    36,    29,    23,    18,    15
    };

    private final TreeSet<Process> tree = new TreeSet<>((a, b) -> {
        int c = Double.compare(a.vruntime, b.vruntime);
        return c != 0 ? c : a.pid.compareTo(b.pid);
    });

    private final double latency, minGran;
    private double minVruntime = 0;
    private long weightSum = 0;

    /** Creates a Linux CFS scheduler using target latency and minimum granularity from {@code config}. */
    public CFS(Config config) {
        super("CFS", "Linux CFS");
        this.latency = Math.max(1, config.cfsLatency);
        this.minGran = Math.max(0.5, config.cfsMinGranularity);
    }

    /**
     * Inserts a process into the Red-Black Tree after setting its nice-based weight.
     * New arrivals start at {@code minVruntime} so they cannot monopolize the CPU;
     * I/O wakeups get a bounded credit ({@code latency / 2}) for good interactivity.
     */
    @Override
    public void add(Process p, double now, boolean fromIo) {
        // Map nice [-20 .. +19] onto array index [0 .. 39] by adding 20
        p.cfsWeight = WEIGHTS[Math.max(0, Math.min(39, p.nice + 20))];
        if (!p.cfsStarted) {
            // New process starts at current minVruntime so it does not jump far ahead of older jobs
            p.vruntime = minVruntime;
            p.cfsStarted = true;
        } else if (fromIo) {
            // Waking from I/O: cap how far behind minVruntime it can lag (at most latency / 2)
            // so a long sleeper gets quick response without starving CPU-bound jobs
            p.vruntime = Math.max(p.vruntime, Math.max(0, minVruntime - latency / 2));
        }
        tree.add(p);
        weightSum += p.cfsWeight;
    }

    /** Extracts the leftmost tree node (smallest vruntime) in O(log N). */
    @Override
    public Process pick(double now) {
        Process p = tree.pollFirst();
        if (p != null) { weightSum -= p.cfsWeight; updateMin(p); }
        return p;
    }

    /** Returns true if no runnable processes remain in the tree. */
    @Override public boolean isEmpty() { return tree.isEmpty(); }

    /** Returns minimum granularity so a process is not preempted too frequently. */
    @Override public double getMinRunTime() { return minGran; }

    /** Computes a dynamic time slice proportional to the process's share of total weight. */
    @Override
    public double getQuantum(Process p) {
        // Add p.cfsWeight back because p was already removed from 'tree' when picked
        return Math.max(minGran, latency * ((double) p.cfsWeight / Math.max(1, weightSum + p.cfsWeight)));
    }

    /** Advances virtual runtime via the Linux CFS formula: delta_vruntime = dt * (1024 / weight). */
    @Override
    public void onRun(Process p, double dt) {
        p.vruntime += dt * (1024.0 / p.cfsWeight);
        updateMin(p);
    }

    /** Preempts only after running at least {@code minGran} and if another ready job has lower vruntime. */
    @Override
    public boolean shouldPreempt(Process running, double elapsed, double now) {
        // '+ EPS' avoids floating-point rounding bugs (e.g. 1.9999999999 treated as < 2.0)
        return !tree.isEmpty() && elapsed + EPS >= minGran && tree.first().vruntime + EPS < running.vruntime;
    }

    /** Keeps {@code minVruntime} monotonically non-decreasing as the global virtual clock baseline. */
    private void updateMin(Process running) {
        double m = tree.isEmpty() ? running.vruntime : Math.min(running.vruntime, tree.first().vruntime);
        if (m > minVruntime) minVruntime = m;
    }
}
