package scheduler.classic;

import process.Process;

/** Shortest Remaining Time First (preemptive version of SJF). */
public class SRTF extends SJF {

    public SRTF() {
        super("SRTF", "SRTF");
    }

    /** Preempts the running process if a ready process has a shorter remaining CPU burst. */
    @Override
    public boolean shouldPreempt(Process running, double runningElapsed, double now) {
        return !queue.isEmpty() && queue.peek().remainingCpu + EPS < running.remainingCpu;
    }
}
