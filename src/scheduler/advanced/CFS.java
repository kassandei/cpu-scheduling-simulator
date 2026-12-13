package scheduler.advanced;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;
import java.util.TreeSet;

// Linux Completely Fair Scheduler (CFS):
// Always runs the lowest vruntime in an O(log N) TreeSet (delta_vruntime = dt * 1024 / weight).
public class CFS extends Scheduler {

    // Linux nice [-20 .. +19] weight table (nice 0 = 1024)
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

    public CFS(Config config) {
        super("CFS", "Linux CFS");
        this.latency = Math.max(1, config.cfsLatency);
        this.minGran = Math.max(0.5, config.cfsMinGranularity);
    }

    @Override
    public void add(Process p, double now, boolean fromIo) {
        p.cfsWeight = WEIGHTS[Math.max(0, Math.min(39, p.nice + 20))];
        if (!p.cfsStarted) { p.vruntime = minVruntime; p.cfsStarted = true; }
        else if (fromIo)   { p.vruntime = Math.max(p.vruntime, Math.max(0, minVruntime - latency / 2)); }
        tree.add(p);
        weightSum += p.cfsWeight;
    }

    @Override
    public Process pick(double now) {
        Process p = tree.pollFirst();
        if (p != null) { weightSum -= p.cfsWeight; updateMin(p); }
        return p;
    }

    @Override public boolean isEmpty() { return tree.isEmpty(); }
    @Override public double getMinRunTime() { return minGran; }

    @Override
    public double getQuantum(Process p) {
        return Math.max(minGran, latency * ((double) p.cfsWeight / Math.max(1, weightSum + p.cfsWeight)));
    }

    @Override
    public void onRun(Process p, double dt) {
        p.vruntime += dt * (1024.0 / p.cfsWeight);
        updateMin(p);
    }

    @Override
    public boolean shouldPreempt(Process running, double elapsed, double now) {
        return !tree.isEmpty() && elapsed + EPS >= minGran && tree.first().vruntime + EPS < running.vruntime;
    }

    private void updateMin(Process running) {
        double m = tree.isEmpty() ? running.vruntime : Math.min(running.vruntime, tree.first().vruntime);
        if (m > minVruntime) minVruntime = m;
    }
}
