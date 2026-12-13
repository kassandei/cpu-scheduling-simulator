package scheduler.advanced;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;
import java.util.TreeSet;

/**
 * Stride Scheduling (proportional-share).
 * Each process has stride = 10000 / tickets; uses a TreeSet (O(log N)) to pick the lowest pass.
 */
public class Stride extends Scheduler {

    private final TreeSet<Process> tree = new TreeSet<>((a, b) -> {
        int c = Double.compare(a.pass, b.pass);
        return c != 0 ? c : a.pid.compareTo(b.pid);
    });

    private final double quantum;
    private double minPass = 0;

    public Stride(Config config) {
        super("STRIDE", "Stride Scheduling");
        this.quantum = Math.max(0.5, config.strideQuantum);
    }

    /** Adds a process to the tree; new arrivals and I/O wakeups start from minPass. */
    @Override
    public void add(Process p, double now, boolean fromIo) {
        if (!p.strideStarted) { p.pass = minPass; p.strideStarted = true; }
        else if (fromIo)      { p.pass = Math.max(p.pass, minPass); }
        tree.add(p);
    }

    /** Picks the process with the lowest pass value in O(log N). */
    @Override
    public Process pick(double now) {
        Process p = tree.pollFirst();
        if (p != null && p.pass > minPass) minPass = p.pass;
        return p;
    }

    @Override public boolean isEmpty() { return tree.isEmpty(); }
    @Override public double getQuantum(Process p) { return quantum; }

    /** Increases pass in proportion to how much of the quantum the process actually ran. */
    @Override
    public void onRun(Process p, double dt) {
        // Scale by (dt / quantum) for partial runs (e.g. when a burst ends early for I/O)
        p.pass += p.stride * (dt / quantum);
        double m = tree.isEmpty() ? p.pass : Math.min(p.pass, tree.first().pass);
        if (m > minPass) minPass = m;
    }
}
