package process;

/**
 * Concrete subclass for CPU-bound processes (long CPU bursts, little or no I/O).
 */
public class CpuProcess extends Process {

    /** Empty constructor used by Gson during JSON deserialization. */
    protected CpuProcess() {}

    /** Creates a CPU-bound process with the given scheduling attributes. */
    public CpuProcess(String pid, double arrivalTime, int priority,
                      int nice, int tickets, double[] cpuBursts, double[] ioBursts) {
        super(pid, arrivalTime, priority, nice, tickets, cpuBursts, ioBursts);
    }

    /** Identifies this process as CPU-bound. */
    @Override
    public String getType() { return "CPU-bound"; }

    /** Creates an independent copy so multiple schedulers do not share mutable state. */
    @Override
    public Process copy() {
        return new CpuProcess(pid, arrivalTime, priority, nice, tickets, cpuBursts, ioBursts);
    }
}
