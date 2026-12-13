package scheduler.classic;

import process.Process;

/**
 * Shortest Remaining Time First (SRTF), the preemptive version of {@link SJF}.
 * Extends SJF to reuse the exact same ready heap and only adds preemption logic.
 */
public class SRTF extends SJF {

    /** Creates a preemptive SRTF scheduler. */
    public SRTF() {
        super("SRTF", "SRTF");
    }

    /** Preempts the running process whenever a ready process has a strictly shorter remaining burst. */
    @Override
    public boolean shouldPreempt(Process running, double runningElapsed, double now) {
        return !queue.isEmpty() && queue.peek().remainingCpu + EPS < running.remainingCpu;
    }
}
