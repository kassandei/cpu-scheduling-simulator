package scheduler.classic;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;
import java.util.*;

// Preemptive Priority Scheduler (1 = highest) with 3 aging modes: NONE, LINEAR, EXPONENTIAL.
public class Priority extends Scheduler {

    public static final String NONE = "NONE", LINEAR = "LINEAR", EXPONENTIAL = "EXPONENTIAL";

    private final List<Process> ready = new ArrayList<>();
    private final Map<Process, Integer> activePrio = new HashMap<>();
    private final String mode;
    private final double interval;

    public Priority(String mode, Config config) {
        super("PRIO", LINEAR.equals(mode) ? "Priority (Linear Aging)"
                : EXPONENTIAL.equals(mode) ? "Priority (Exponential Aging)" : "Priority (No Aging)");
        this.mode = mode;
        this.interval = Math.max(0.5, config.agingInterval);
    }

    // Calculates current priority including aging boost based on waiting time.
    private int effPriority(Process p, double now) {
        if (NONE.equals(mode)) return p.priority;
        double epochs = Math.max(0, now - p.readyEnterTime) / interval;
        int boost = LINEAR.equals(mode)
                ? (int) Math.floor(epochs)
                : (epochs >= 1 ? (int) Math.min(1000, Math.floor(Math.pow(2, epochs) - 1)) : 0);
        return Math.max(0, p.priority - boost);
    }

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
    @Override public double getPeriodicInterval() { return NONE.equals(mode) ? 0 : Math.max(1, interval / 2); }

    @Override
    public Process pick(double now) {
        Process p = best(now);
        if (p != null) { ready.remove(p); activePrio.put(p, effPriority(p, now)); }
        return p;
    }

    @Override
    public boolean shouldPreempt(Process running, double elapsed, double now) {
        return !ready.isEmpty() && effPriority(best(now), now) < activePrio.getOrDefault(running, running.priority);
    }
}
