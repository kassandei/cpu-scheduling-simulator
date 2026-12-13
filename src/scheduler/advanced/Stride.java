package scheduler.advanced;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;
import java.util.TreeSet;

// Stride Scheduling: deterministic proportional-share (stride = 10000 / tickets, picks lowest pass in O(log N)).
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

    @Override
    public void add(Process p, double now, boolean fromIo) {
        if (!p.strideStarted) { p.pass = minPass; p.strideStarted = true; }
        else if (fromIo)      { p.pass = Math.max(p.pass, minPass); }
        tree.add(p);
    }

    @Override
    public Process pick(double now) {
        Process p = tree.pollFirst();
        if (p != null && p.pass > minPass) minPass = p.pass;
        return p;
    }

    @Override public boolean isEmpty() { return tree.isEmpty(); }
    @Override public double getQuantum(Process p) { return quantum; }

    @Override
    public void onRun(Process p, double dt) {
        p.pass += p.stride * (dt / quantum);
        double m = tree.isEmpty() ? p.pass : Math.min(p.pass, tree.first().pass);
        if (m > minPass) minPass = m;
    }
}
