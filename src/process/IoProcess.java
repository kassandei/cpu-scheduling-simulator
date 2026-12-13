package process;

/**
 * Concrete subclass for I/O-bound processes (short CPU bursts alternating with frequent I/O waits).
 */
public class IoProcess extends Process {

    /** Empty constructor used by Gson during JSON deserialization. */
    protected IoProcess() {}

    /** Creates an I/O-bound process with the given scheduling attributes. */
    public IoProcess(String pid, double arrivalTime, int priority,
                     int nice, int tickets, double[] cpuBursts, double[] ioBursts) {
        super(pid, arrivalTime, priority, nice, tickets, cpuBursts, ioBursts);
    }

    /** Identifies this process as I/O-bound. */
    @Override
    public String getType() { return "I/O-bound"; }

    /** Creates an independent copy so multiple schedulers do not share mutable state. */
    @Override
    public Process copy() {
        return new IoProcess(pid, arrivalTime, priority, nice, tickets, cpuBursts, ioBursts);
    }
}
