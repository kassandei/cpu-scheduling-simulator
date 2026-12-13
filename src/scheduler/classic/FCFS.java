package scheduler.classic;

import process.Process;
import scheduler.Scheduler;

import java.util.LinkedList;
import java.util.Queue;

/**
 * First-Come, First-Served (FCFS) non-preemptive scheduler.
 * Uses a simple FIFO {@link LinkedList} queue: runs processes strictly in arrival order.
 */
public class FCFS extends Scheduler {

    private final Queue<Process> queue = new LinkedList<>();

    /** Creates an FCFS scheduler. */
    public FCFS() {
        super("FCFS", "FCFS");
    }

    /** Appends the process to the tail of the FIFO ready queue. */
    @Override public void add(Process p, double now, boolean fromIo) { queue.add(p); }

    /** Removes and returns the oldest waiting process from the head of the queue. */
    @Override public Process pick(double now) { return queue.poll(); }

    /** Returns true if no processes are waiting. */
    @Override public boolean isEmpty() { return queue.isEmpty(); }
}
