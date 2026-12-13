package scheduler.advanced;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;
import java.util.*;

/**
 * Multi-Level Feedback Queue (MLFQ) scheduler.
 * Combines decreasing-priority queues with increasing quanta, cumulative per-level CPU accounting
 * (anti-abuse rule), and periodic Priority Boost to Q0 to prevent starvation.
 */
public class MLFQ extends Scheduler {

    private final List<Queue<Process>> queues = new ArrayList<>(); // index 0 = highest priority
    private final double[] quanta;
    private final double boostInterval;

    /** Creates one FIFO queue per level using {@code config.mlfqQuanta} and {@code config.mlfqBoostInterval}. */
    public MLFQ(Config config) {
        super("MLFQ", "MLFQ (" + config.mlfqQuanta.length + " queues)");
        this.quanta = Arrays.copyOf(config.mlfqQuanta, config.mlfqQuanta.length);
        this.boostInterval = Math.max(1, config.mlfqBoostInterval);
        for (int i = 0; i < quanta.length; i++) queues.add(new LinkedList<>());
    }

    /** Enqueues the process into the FIFO queue matching its current priority level. */
    @Override
    public void add(Process p, double now, boolean fromIo) {
        p.mlfqLevel = Math.max(0, Math.min(quanta.length - 1, p.mlfqLevel));
        queues.get(p.mlfqLevel).add(p);
    }

    /** Dispatches from the highest-priority non-empty queue (Q0 first, then Q1, ...). */
    @Override
    public Process pick(double now) {
        for (Queue<Process> q : queues) if (!q.isEmpty()) return q.poll();
        return null;
    }

    /** Returns true only when every priority queue is empty. */
    @Override
    public boolean isEmpty() {
        for (Queue<Process> q : queues) if (!q.isEmpty()) return false;
        return true;
    }

    /**
     * Anti-abuse rule: grants only the remaining time budget at the process's current level,
     * preventing I/O-bound jobs from staying in Q0 forever by yielding just before quantum expiry.
     */
    @Override public double getQuantum(Process p) { return Math.max(EPS, quanta[p.mlfqLevel] - p.mlfqTimeUsed); }

    /** Tracks cumulative CPU time at the current level and demotes the process once its budget is used up. */
    @Override
    public void onRun(Process p, double dt) {
        // Accumulate CPU time at this level even if the process yields for I/O before finishing the quantum
        p.mlfqTimeUsed += dt;
        if (p.mlfqTimeUsed + EPS >= quanta[p.mlfqLevel]) {
            if (p.mlfqLevel < quanta.length - 1) p.mlfqLevel++; // demote to next lower queue
            p.mlfqTimeUsed = 0;
        }
    }

    /** Preempts if any process becomes ready in a higher-priority queue than the running one. */
    @Override
    public boolean shouldPreempt(Process running, double elapsed, double now) {
        // Smaller index = higher priority (check only queues strictly above running.mlfqLevel)
        for (int i = 0; i < running.mlfqLevel; i++) if (!queues.get(i).isEmpty()) return true;
        return false;
    }

    /** Returns the interval between periodic Priority Boosts. */
    @Override public double getPeriodicInterval() { return boostInterval; }

    /** Priority Boost: moves all active processes back to Q0 and resets their level budgets to prevent starvation. */
    @Override
    public void onPeriodic(List<Process> all, double now) {
        for (Process p : all) {
            if (!Process.DONE.equals(p.state)) { p.mlfqLevel = 0; p.mlfqTimeUsed = 0; }
        }
        for (int i = 1; i < queues.size(); i++) {
            while (!queues.get(i).isEmpty()) queues.get(0).add(queues.get(i).poll());
        }
    }
}
