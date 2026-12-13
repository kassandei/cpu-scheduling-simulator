package process;

/** Subclass for CPU-bound processes (long CPU bursts, little I/O). */
public class CpuProcess extends Process {

    protected CpuProcess() {}

    public CpuProcess(String pid, double arrivalTime, int priority,
                      int nice, int tickets, double[] cpuBursts, double[] ioBursts) {
        super(pid, arrivalTime, priority, nice, tickets, cpuBursts, ioBursts);
    }

    @Override
    public String getType() { return "CPU-bound"; }

    @Override
    public Process copy() {
        return new CpuProcess(pid, arrivalTime, priority, nice, tickets, cpuBursts, ioBursts);
    }
}
