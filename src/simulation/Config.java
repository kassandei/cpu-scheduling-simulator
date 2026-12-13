package simulation;

import java.util.Arrays;

/** Simulation and scheduler settings (context switch overhead, quanta, aging, CFS, MLFQ). */
public class Config {
    public double contextSwitchTime = 1.0;
    public double rrQuantum = 4.0;
    public double agingInterval = 10.0;
    public double cfsLatency = 16.0;
    public double cfsMinGranularity = 2.0;
    public double[] mlfqQuanta = {4.0, 8.0, 16.0, 32.0};
    public double mlfqBoostInterval = 60.0;
    public double strideQuantum = 4.0;

    /** Returns a copy of these settings. */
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
