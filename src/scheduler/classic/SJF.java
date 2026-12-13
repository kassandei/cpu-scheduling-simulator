package scheduler.classic;

import process.Process;
import scheduler.Scheduler;

import java.util.PriorityQueue;

/** Shortest Job First (non-preemptive, uses a PriorityQueue ordered by shortest CPU burst). */
public class SJF extends Scheduler {

    protected final PriorityQueue<Process> queue = new PriorityQueue<>((a, b) -> {
        int c = Double.compare(a.remainingCpu, b.remainingCpu);
        if (c != 0) return c;
        return Double.compare(a.arrivalTime, b.arrivalTime);
    });

    public SJF() {
        super("SJF", "SJF");
    }

    /** Used by SRTF to reuse the same queue. */
    protected SJF(String key, String name) {
        super(key, name);
    }

    /** Inserts the process into the heap ordered by remaining CPU burst. */
    @Override public void add(Process p, double now, boolean fromIo) { queue.add(p); }

    /** Picks the process with the shortest remaining burst. */
    @Override public Process pick(double now) { return queue.poll(); }

    @Override public boolean isEmpty() { return queue.isEmpty(); }
}
