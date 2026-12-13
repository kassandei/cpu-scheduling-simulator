package scheduler;

import process.Process;
import java.util.List;

/**
 * Abstract superclass for all CPU scheduling algorithms.
 * Lets {@link simulation.Simulator} run any classic or advanced policy through one uniform API (polymorphism).
 */
public abstract class Scheduler {

    // Small tolerance used when comparing floating-point timestamps
    protected static final double EPS = 1e-9;

    public final String key, name;

    /** Stores the algorithm category key (e.g. "CFS") and display name. */
    protected Scheduler(String key, String name) {
        this.key = key;
        this.name = name;
    }

    /** Inserts a ready process into this scheduler's ready queue. */
    public abstract void add(Process p, double now, boolean fromIo);

    /** Selects and removes the next process to dispatch onto the CPU. */
    public abstract Process pick(double now);

    /** Returns true when no process is waiting in the ready queue. */
    public abstract boolean isEmpty();

    /** Returns the time slice granted to {@code p} (default infinity = run until burst ends or preempted). */
    public double getQuantum(Process p) { return Double.POSITIVE_INFINITY; }

    /** Returns the minimum CPU run time before preemption is allowed (overridden by Linux CFS). */
    public double getMinRunTime() { return 0; }

    /** Updates scheduler-specific accounting after {@code p} executed for {@code dt} time units. */
    public void onRun(Process p, double dt) {}

    /** Returns true if the currently running process should be preempted right now. */
    public boolean shouldPreempt(Process running, double elapsed, double now) { return false; }

    /** Returns the periodic timer interval (e.g. MLFQ Priority Boost or Priority Aging), or 0 if unused. */
    public double getPeriodicInterval() { return 0; }

    /** Executes periodic maintenance across all processes when the timer fires. */
    public void onPeriodic(List<Process> all, double now) {}
}
