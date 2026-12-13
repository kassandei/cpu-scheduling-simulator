package scheduler.advanced;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;
import java.util.*;

// Multi-Level Feedback Queue (MLFQ): increasing quanta, anti-abuse CPU budget, and periodic Priority Boost.
public class MLFQ extends Scheduler {

    private final List<Queue<Process>> queues = new ArrayList<>();
    private final double[] quanta;
    private final double boostInterval;

    public MLFQ(Config config) {
        super("MLFQ", "MLFQ (" + config.mlfqQuanta.length + " queues)");
        this.quanta = Arrays.copyOf(config.mlfqQuanta, config.mlfqQuanta.length);
        this.boostInterval = Math.max(1, config.mlfqBoostInterval);
        for (int i = 0; i < quanta.length; i++) queues.add(new LinkedList<>());
    }

    @Override
    public void add(Process p, double now, boolean fromIo) {
        p.mlfqLevel = Math.max(0, Math.min(quanta.length - 1, p.mlfqLevel));
        queues.get(p.mlfqLevel).add(p);
    }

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

    // Anti-abuse: grants only the remaining CPU budget at the current queue level.
    @Override public double getQuantum(Process p) { return Math.max(EPS, quanta[p.mlfqLevel] - p.mlfqTimeUsed); }

    @Override
    public void onRun(Process p, double dt) {
        p.mlfqTimeUsed += dt;
        if (p.mlfqTimeUsed + EPS >= quanta[p.mlfqLevel]) {
            if (p.mlfqLevel < quanta.length - 1) p.mlfqLevel++;
            p.mlfqTimeUsed = 0;
        }
    }

    @Override
    public boolean shouldPreempt(Process running, double elapsed, double now) {
        for (int i = 0; i < running.mlfqLevel; i++) if (!queues.get(i).isEmpty()) return true;
        return false;
    }

    @Override public double getPeriodicInterval() { return boostInterval; }

    // Priority Boost: moves all active processes back to Q0 to prevent starvation.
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
