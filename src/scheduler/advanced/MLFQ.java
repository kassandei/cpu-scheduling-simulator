package scheduler.advanced;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;
import java.util.*;

/**
 * Multi-Level Feedback Queue (MLFQ).
 * Multiple FIFO queues with growing quanta, anti-abuse time budget, and periodic Priority Boost.
 */
public class MLFQ extends Scheduler {

    private final List<Queue<Process>> queues = new ArrayList<>(); // 0 = highest priority
    private final double[] quanta;
    private final double boostInterval;

    public MLFQ(Config config) {
        super("MLFQ", "MLFQ (" + config.mlfqQuanta.length + " queues)");
        this.quanta = Arrays.copyOf(config.mlfqQuanta, config.mlfqQuanta.length);
        this.boostInterval = Math.max(1, config.mlfqBoostInterval);
        for (int i = 0; i < quanta.length; i++) queues.add(new LinkedList<>());
    }

    /** Puts the process into the queue for its current level. */
    @Override
    public void add(Process p, double now, boolean fromIo) {
        p.mlfqLevel = Math.max(0, Math.min(quanta.length - 1, p.mlfqLevel));
        queues.get(p.mlfqLevel).add(p);
    }

    /** Picks from the highest-priority non-empty queue (Q0 first, then Q1, ...). */
    @Override
    public Process pick(double now) {
        for (Queue<Process> q : queues) if (!q.isEmpty()) return q.poll();
        return null;
    }

    @Override
    public boolean isEmpty() {
        for (Queue<Process> q : queues) if (!q.isEmpty()) return false;
        return true;
    }

    /** Anti-abuse: gives only the remaining time budget left at this queue level. */
    @Override public double getQuantum(Process p) { return Math.max(EPS, quanta[p.mlfqLevel] - p.mlfqTimeUsed); }

    /** Counts total CPU time used at this level (even across I/O) and demotes when the budget finishes. */
    @Override
    public void onRun(Process p, double dt) {
        p.mlfqTimeUsed += dt;
        if (p.mlfqTimeUsed + EPS >= quanta[p.mlfqLevel]) {
            if (p.mlfqLevel < quanta.length - 1) p.mlfqLevel++;
            p.mlfqTimeUsed = 0;
        }
    }

    /** Preempts if any process is waiting in a higher-priority queue (smaller index). */
    @Override
    public boolean shouldPreempt(Process running, double elapsed, double now) {
        for (int i = 0; i < running.mlfqLevel; i++) if (!queues.get(i).isEmpty()) return true;
        return false;
    }

    @Override public double getPeriodicInterval() { return boostInterval; }

    /** Priority Boost: moves all unfinished processes back to Q0 to avoid starvation. */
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
