package simulation;

import java.util.Arrays;

/**
 * Holds all configurable simulation and scheduler parameters (context switch overhead, quanta, aging, CFS, MLFQ).
 */
public class Config {
    public double contextSwitchTime = 1.0;               // CPU time lost on every context switch
    public double rrQuantum = 4.0;                       // Round Robin time slice
    public double agingInterval = 10.0;                  // Priority Aging interval
    public double cfsLatency = 16.0;                     // Linux CFS target scheduling latency
    public double cfsMinGranularity = 2.0;               // Linux CFS minimum run time before preemption
    public double[] mlfqQuanta = {4.0, 8.0, 16.0, 32.0}; // MLFQ time budgets per queue level
    public double mlfqBoostInterval = 60.0;              // MLFQ Priority Boost period
    public double strideQuantum = 4.0;                   // Stride Scheduling time slice

    /** Returns an independent copy of this configuration so UI edits do not mutate saved workloads. */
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
