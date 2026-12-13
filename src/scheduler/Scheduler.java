package scheduler;

import process.Process;
import java.util.List;

// Base class for every CPU scheduling algorithm.
public abstract class Scheduler {

    protected static final double EPS = 1e-9;

    public final String key, name;

    protected Scheduler(String key, String name) {
        this.key = key;
        this.name = name;
    }

    public abstract void add(Process p, double now, boolean fromIo);
    public abstract Process pick(double now);
    public abstract boolean isEmpty();

    public double getQuantum(Process p) { return Double.POSITIVE_INFINITY; }
    public double getMinRunTime() { return 0; }
    public void onRun(Process p, double dt) {}
    public boolean shouldPreempt(Process running, double elapsed, double now) { return false; }
    public double getPeriodicInterval() { return 0; }
    public void onPeriodic(List<Process> all, double now) {}
}
