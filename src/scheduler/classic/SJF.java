package scheduler.classic;

import process.Process;
import scheduler.Scheduler;

import java.util.PriorityQueue;

// Shortest Job First (non-preemptive: always picks shortest remaining CPU burst).
public class SJF extends Scheduler {

    protected final PriorityQueue<Process> queue = new PriorityQueue<>((a, b) -> {
        int c = Double.compare(a.remainingCpu, b.remainingCpu);
        if (c != 0) return c;
        return Double.compare(a.arrivalTime, b.arrivalTime);
    });

    public SJF() {
        super("SJF", "SJF");
    }

    protected SJF(String key, String name) {
        super(key, name);
    }

    @Override public void add(Process p, double now, boolean fromIo) { queue.add(p); }
    @Override public Process pick(double now) { return queue.poll(); }
    @Override public boolean isEmpty() { return queue.isEmpty(); }
}
