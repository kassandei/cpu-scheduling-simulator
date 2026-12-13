package process;

/** Subclass for I/O-bound processes (short CPU bursts, frequent I/O waits). */
public class IoProcess extends Process {

    protected IoProcess() {}

    public IoProcess(String pid, double arrivalTime, int priority,
                     int nice, int tickets, double[] cpuBursts, double[] ioBursts) {
        super(pid, arrivalTime, priority, nice, tickets, cpuBursts, ioBursts);
    }

    @Override
    public String getType() { return "I/O-bound"; }

    @Override
    public Process copy() {
        return new IoProcess(pid, arrivalTime, priority, nice, tickets, cpuBursts, ioBursts);
    }
}
