package scheduler.classic;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Round Robin time-sharing scheduler.
 * Uses a FIFO {@link LinkedList} queue with a fixed time quantum to guarantee fairness and fast response.
 */
public class RoundRobin extends Scheduler {

    private final Queue<Process> queue = new LinkedList<>();
    private final double quantum;

    /** Creates a Round Robin scheduler using {@code config.rrQuantum}. */
    public RoundRobin(Config config) {
        super("RR", "Round Robin (q=" + (int) Math.max(1, config.rrQuantum) + ")");
        this.quantum = Math.max(0.5, config.rrQuantum);
    }

    /** Appends the process to the tail of the FIFO ready queue. */
    @Override public void add(Process p, double now, boolean fromIo) { queue.add(p); }

    /** Dispatches the process at the front of the queue. */
    @Override public Process pick(double now) { return queue.poll(); }

    /** Returns true if no processes are waiting. */
    @Override public boolean isEmpty() { return queue.isEmpty(); }

    /** Returns the fixed time slice after which the running process is rotated back to READY. */
    @Override public double getQuantum(Process p) { return quantum; }
}
