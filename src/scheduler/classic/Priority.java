package scheduler.classic;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;
import java.util.*;

/**
 * Preemptive Priority scheduler (1 = highest priority) supporting three aging modes:
 * {@code NONE} (static), {@code LINEAR}, and {@code EXPONENTIAL}.
 * Uses a list instead of a heap because effective priorities change continuously as processes wait.
 */
public class Priority extends Scheduler {

    public static final String NONE = "NONE", LINEAR = "LINEAR", EXPONENTIAL = "EXPONENTIAL";

    private final List<Process> ready = new ArrayList<>();
    private final Map<Process, Integer> activePrio = new HashMap<>(); // priority locked at dispatch
    private final String mode;
    private final double interval;

    /** Creates a Priority scheduler with the chosen aging policy and aging interval. */
    public Priority(String mode, Config config) {
        super("PRIO", LINEAR.equals(mode) ? "Priority (Linear Aging)"
                : EXPONENTIAL.equals(mode) ? "Priority (Exponential Aging)" : "Priority (No Aging)");
        this.mode = mode;
        this.interval = Math.max(0.5, config.agingInterval);
    }

    /**
     * Computes effective priority at time {@code now}.
     * Linear aging boosts priority by 1 per interval; exponential boosts by (2^epochs - 1) to rescue starved jobs faster.
     */
    private int effPriority(Process p, double now) {
        if (NONE.equals(mode)) return p.priority;
        // Count how many full aging intervals the process has waited in READY
        double epochs = Math.max(0, now - p.readyEnterTime) / interval;
        int boost = LINEAR.equals(mode)
                ? (int) Math.floor(epochs)
                : (epochs >= 1 ? (int) Math.min(1000, Math.floor(Math.pow(2, epochs) - 1)) : 0);
        // Subtract boost because a smaller number means higher priority (capped at 0)
        return Math.max(0, p.priority - boost);
    }

    /** Finds the waiting process with the lowest (best) effective priority, breaking ties by longest wait. */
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

    /** Adds a process to the ready list. */
    @Override public void add(Process p, double now, boolean fromIo) { ready.add(p); }

    /** Returns true if no processes are waiting. */
    @Override public boolean isEmpty() { return ready.isEmpty(); }

    /** Wakes the simulator periodically when aging is active so aged jobs can preempt. */
    @Override public double getPeriodicInterval() { return NONE.equals(mode) ? 0 : Math.max(1, interval / 2); }

    /** Removes and returns the highest-priority ready process, recording its active priority for preemption checks. */
    @Override
    public Process pick(double now) {
        Process p = best(now);
        // Lock the aged priority it had at dispatch so it stays protected while running
        if (p != null) { ready.remove(p); activePrio.put(p, effPriority(p, now)); }
        return p;
    }

    /** Preempts the running process if any ready process now has a strictly better effective priority. */
    @Override
    public boolean shouldPreempt(Process running, double elapsed, double now) {
        return !ready.isEmpty() && effPriority(best(now), now) < activePrio.getOrDefault(running, running.priority);
    }
}
