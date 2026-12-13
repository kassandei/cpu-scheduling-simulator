package simulation;

import java.util.Arrays;

// Configuration parameters shared by the simulator and the scheduling algorithms.
public class Config {
    public double contextSwitchTime = 1.0;        // Overhead time lost on every context switch
    public double rrQuantum = 4.0;                // Time slice for Round Robin
    public double agingInterval = 10.0;           // Waiting interval for Priority Aging
    public double cfsLatency = 16.0;              // Linux CFS target scheduling latency
    public double cfsMinGranularity = 2.0;        // Linux CFS minimum run time before preemption
    public double[] mlfqQuanta = {4.0, 8.0, 16.0, 32.0}; // MLFQ time budget per queue level
    public double mlfqBoostInterval = 60.0;       // MLFQ Priority Boost period
    public double strideQuantum = 4.0;            // Time slice for Stride Scheduling

    public Config copy() {
        Config c = new Config();
        c.contextSwitchTime = contextSwitchTime;
        c.rrQuantum = rrQuantum;
        c.agingInterval = agingInterval;
        c.cfsLatency = cfsLatency;
        c.cfsMinGranularity = cfsMinGranularity;
        c.mlfqQuanta = (mlfqQuanta != null && mlfqQuanta.length > 0)
                ? Arrays.copyOf(mlfqQuanta, mlfqQuanta.length) : new double[]{4.0, 8.0, 16.0, 32.0};
        c.mlfqBoostInterval = mlfqBoostInterval;
        c.strideQuantum = strideQuantum;
        return c;
    }
}
