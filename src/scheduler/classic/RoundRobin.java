package scheduler.classic;

import process.Process;
import scheduler.Scheduler;
import simulation.Config;

import java.util.LinkedList;
import java.util.Queue;

/** Round Robin (FIFO queue with a fixed time quantum). */
public class RoundRobin extends Scheduler {

    private final Queue<Process> queue = new LinkedList<>();
    private final double quantum;

    public RoundRobin(Config config) {
        super("RR", "Round Robin (q=" + (int) Math.max(1, config.rrQuantum) + ")");
        this.quantum = Math.max(0.5, config.rrQuantum);
    }

    @Override public void add(Process p, double now, boolean fromIo) { queue.add(p); }
    @Override public Process pick(double now) { return queue.poll(); }
    @Override public boolean isEmpty() { return queue.isEmpty(); }

    /** Returns the fixed time slice for each turn on the CPU. */
    @Override public double getQuantum(Process p) { return quantum; }
}
