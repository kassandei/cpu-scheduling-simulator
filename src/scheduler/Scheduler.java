package scheduler;

import process.Process;
import java.util.List;

/** Base class for all CPU scheduling algorithms. */
public abstract class Scheduler {

    // Small tolerance to avoid floating-point rounding issues
    protected static final double EPS = 1e-9;

    public final String key, name;

    protected Scheduler(String key, String name) {
        this.key = key;
        this.name = name;
    }

    /** Adds a ready process to the scheduler queue. */
    public abstract void add(Process p, double now, boolean fromIo);

    /** Picks and removes the next process to run on the CPU. */
    public abstract Process pick(double now);

    /** Returns true if no process is waiting. */
    public abstract boolean isEmpty();

    /** Time slice for a process (infinity = runs until burst finishes or preempted). */
    public double getQuantum(Process p) { return Double.POSITIVE_INFINITY; }

    /** Minimum CPU run time before preemption is allowed (used by CFS). */
    public double getMinRunTime() { return 0; }

    /** Called after process p runs on the CPU for dt time units. */
    public void onRun(Process p, double dt) {}

    /** Returns true if the currently running process should be stopped now. */
    public boolean shouldPreempt(Process running, double elapsed, double now) { return false; }

    /** Periodic timer interval (used by MLFQ boost and Priority aging); 0 = off. */
    public double getPeriodicInterval() { return 0; }

    /** Runs every time the periodic timer fires. */
    public void onPeriodic(List<Process> all, double now) {}
}
