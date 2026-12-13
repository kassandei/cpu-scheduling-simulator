package scheduler.advanced;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;
import java.util.TreeSet;

/**
 * Deterministic Proportional-Share Stride Scheduler.
 * Each process gets {@code stride = 10000 / tickets} and is stored in a {@link TreeSet} (O(log N))
 * ordered by smallest {@code pass}, serving as a deterministic counterpart to Linux CFS.
 */
public class Stride extends Scheduler {

    private final TreeSet<Process> tree = new TreeSet<>((a, b) -> {
        int c = Double.compare(a.pass, b.pass);
        return c != 0 ? c : a.pid.compareTo(b.pid);
    });

    private final double quantum;
    private double minPass = 0;

    /** Creates a Stride scheduler using {@code config.strideQuantum}. */
    public Stride(Config config) {
        super("STRIDE", "Stride Scheduling");
        this.quantum = Math.max(0.5, config.strideQuantum);
    }

    /**
     * Inserts a process into the pass-ordered tree.
     * New arrivals and I/O wakeups catch up to {@code minPass} so they do not unfairly jump ahead.
     */
    @Override
    public void add(Process p, double now, boolean fromIo) {
        if (!p.strideStarted) { p.pass = minPass; p.strideStarted = true; }
        else if (fromIo)      { p.pass = Math.max(p.pass, minPass); }
        tree.add(p);
    }

    /** Picks the ready process with the lowest {@code pass} value in O(log N). */
    @Override
    public Process pick(double now) {
        Process p = tree.pollFirst();
        if (p != null && p.pass > minPass) minPass = p.pass;
        return p;
    }

    /** Returns true if no processes are waiting. */
    @Override public boolean isEmpty() { return tree.isEmpty(); }

    /** Returns the fixed execution quantum. */
    @Override public double getQuantum(Process p) { return quantum; }

    /** Advances {@code pass} proportionally to the process's stride and fraction of quantum executed. */
    @Override
    public void onRun(Process p, double dt) {
        // Scale by (dt / quantum) so partial runs (e.g. early I/O yield) only pay a proportional pass increase
        p.pass += p.stride * (dt / quantum);
        double m = tree.isEmpty() ? p.pass : Math.min(p.pass, tree.first().pass);
        if (m > minPass) minPass = m;
    }
}
