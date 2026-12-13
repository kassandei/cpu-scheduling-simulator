package scheduler.classic;

import process.Process;
import scheduler.Scheduler;

import java.util.PriorityQueue;

/**
 * Shortest Job First (SJF) non-preemptive scheduler.
 * Uses a min-heap ({@link PriorityQueue}) ordered by shortest remaining CPU burst in O(log N).
 */
public class SJF extends Scheduler {

    protected final PriorityQueue<Process> queue = new PriorityQueue<>((a, b) -> {
        int c = Double.compare(a.remainingCpu, b.remainingCpu);
        if (c != 0) return c;
        return Double.compare(a.arrivalTime, b.arrivalTime);
    });

    /** Creates a non-preemptive SJF scheduler. */
    public SJF() {
        super("SJF", "SJF");
    }

    /** Constructor reused by {@link SRTF} to share the same min-heap ready queue. */
    protected SJF(String key, String name) {
        super(key, name);
    }

    /** Inserts the process into the min-heap ordered by shortest burst. */
    @Override public void add(Process p, double now, boolean fromIo) { queue.add(p); }

    /** Removes and returns the ready process with the smallest remaining CPU burst. */
    @Override public Process pick(double now) { return queue.poll(); }

    /** Returns true if the ready heap is empty. */
    @Override public boolean isEmpty() { return queue.isEmpty(); }
}
