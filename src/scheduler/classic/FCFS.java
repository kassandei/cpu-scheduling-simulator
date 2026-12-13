package scheduler.classic;

import process.Process;
import scheduler.Scheduler;

import java.util.LinkedList;
import java.util.Queue;

// First-Come, First-Served (FIFO queue).
public class FCFS extends Scheduler {

    private final Queue<Process> queue = new LinkedList<>();

    public FCFS() {
        super("FCFS", "FCFS");
    }

    @Override public void add(Process p, double now, boolean fromIo) { queue.add(p); }
    @Override public Process pick(double now) { return queue.poll(); }
    @Override public boolean isEmpty() { return queue.isEmpty(); }
}
