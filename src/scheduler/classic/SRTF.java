package scheduler.classic;

import process.Process;

/** Shortest Remaining Time First (preemptive SJF). */
public class SRTF extends SJF {

    public SRTF() {
        super("SRTF", "SRTF");
    }

    @Override
    public boolean shouldPreempt(Process running, double runningElapsed, double now) {
        return !queue.isEmpty() && queue.peek().remainingCpu + EPS < running.remainingCpu;
    }
}
