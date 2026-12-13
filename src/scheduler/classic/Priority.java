package scheduler.classic;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;
import java.util.*;

/**
 * Preemptive Priority scheduler (1 = highest priority) with 3 aging modes: NONE, LINEAR, EXPONENTIAL.
 * Uses a List instead of a PriorityQueue because waiting processes change priority over time.
 */
public class Priority extends Scheduler {

    public static final String NONE = "NONE", LINEAR = "LINEAR", EXPONENTIAL = "EXPONENTIAL";

    private final List<Process> ready = new ArrayList<>();
    private final Map<Process, Integer> activePrio = new HashMap<>(); // priority saved when dispatched
    private final String mode;
    private final double interval;

    public Priority(String mode, Config config) {
        super("PRIO", LINEAR.equals(mode) ? "Priority (Linear Aging)"
                : EXPONENTIAL.equals(mode) ? "Priority (Exponential Aging)" : "Priority (No Aging)");
        this.mode = mode;
        this.interval = Math.max(0.5, config.agingInterval);
    }

    /** Computes current priority including aging boost based on wait time. */
    private int effPriority(Process p, double now) {
        if (NONE.equals(mode)) return p.priority;
        double epochs = Math.max(0, now - p.readyEnterTime) / interval;
        int boost = LINEAR.equals(mode)
                ? (int) Math.floor(epochs)
                : (epochs >= 1 ? (int) Math.min(1000, Math.floor(Math.pow(2, epochs) - 1)) : 0);
        // Smaller number = higher priority (minimum is 0)
        return Math.max(0, p.priority - boost);
    }

    /** Finds the ready process with the best (lowest) effective priority. */
    private Process best(double now) {
        Process b = null;
        int bPrio = Integer.MAX_VALUE;
        for (Process p : ready) {
            int pr = effPriority(p, now);
            if (b == null || pr < bPrio || (pr == bPrio && p.readyEnterTime < b.readyEnterTime)) {
                b = p; bPrio = pr;
            }
        }
        return b;
    }

    @Override public void add(Process p, double now, boolean fromIo) { ready.add(p); }
    @Override public boolean isEmpty() { return ready.isEmpty(); }

    /** Wakes up the simulator periodically so aged processes can preempt the running one. */
    @Override public double getPeriodicInterval() { return NONE.equals(mode) ? 0 : Math.max(1, interval / 2); }

    /** Picks the best ready process and saves its current aged priority while it runs. */
    @Override
    public Process pick(double now) {
        Process p = best(now);
        if (p != null) { ready.remove(p); activePrio.put(p, effPriority(p, now)); }
        return p;
    }

    /** Preempts if a ready process now has higher priority than the running one. */
    @Override
    public boolean shouldPreempt(Process running, double elapsed, double now) {
        return !ready.isEmpty() && effPriority(best(now), now) < activePrio.getOrDefault(running, running.priority);
    }
}
