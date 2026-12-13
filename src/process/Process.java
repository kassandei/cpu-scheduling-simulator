package process;

import java.util.Arrays;

/**
 * Base class for all processes.
 * CpuProcess and IoProcess extend this class so they can stay in the same List<Process>.
 */
public abstract class Process {

    public static final String NEW = "NEW", READY = "READY", RUNNING = "RUNNING", IO = "IO", DONE = "DONE";

    // Input properties
    public String pid = "P?", type;
    public double arrivalTime = 0;
    public int priority = 5;           // 1 = highest priority
    public int nice = 0;               // Linux CFS [-20 .. +19]
    public int tickets = 100;          // Stride tickets
    public double[] cpuBursts = {5};
    public double[] ioBursts = {};

    // Runtime state during simulation
    public String state = NEW;
    public int burstIndex = 0;
    public double remainingCpu, wakeUpTime, firstCpuTime = -1, finishTime;
    public double readyEnterTime, waitingTime, maxSingleWait;

    // Extra fields for CFS, MLFQ, and Stride
    public double vruntime, mlfqTimeUsed, stride, pass;
    public int cfsWeight = 1024, mlfqLevel;
    public boolean cfsStarted, strideStarted;

    /** Empty constructor needed by Gson when reading JSON. */
    protected Process() {}

    protected Process(String pid, double arrivalTime, int priority, int nice,
                      int tickets, double[] cpuBursts, double[] ioBursts) {
        this.pid = pid;
        this.arrivalTime = arrivalTime;
        this.priority = priority;
        this.nice = nice;
        this.tickets = tickets;
        this.cpuBursts = cpuBursts;
        this.ioBursts = ioBursts;
        init();
    }

    /** Sets safe default values and resets runtime fields before a simulation. */
    public void init() {
        type = getType();
        priority = Math.max(1, priority);
        nice = Math.max(-20, Math.min(19, nice));
        tickets = Math.max(1, tickets);
        cpuBursts = (cpuBursts == null || cpuBursts.length == 0) ? new double[]{1} : Arrays.copyOf(cpuBursts, cpuBursts.length);
        ioBursts = (ioBursts == null) ? new double[0] : Arrays.copyOf(ioBursts, Math.max(0, cpuBursts.length - 1));

        state = NEW;
        firstCpuTime = -1;
        cfsWeight = 1024;
        remainingCpu = cpuBursts[0];
        wakeUpTime = arrivalTime;
        stride = 10000.0 / tickets;
    }

    /** Returns "CPU-bound" or "I/O-bound". */
    public abstract String getType();

    /** Returns a fresh copy so every scheduler starts with clean data. */
    public abstract Process copy();

    /** True if there is an I/O burst after the current CPU burst. */
    public boolean hasNextIo() { return burstIndex < ioBursts.length && ioBursts[burstIndex] > 0; }

    /** Sum of all CPU bursts. */
    public double getTotalCpu() { double s = 0; for (double b : cpuBursts) s += b; return s; }

    /** Sum of all I/O bursts. */
    public double getTotalIo()  { double s = 0; for (double b : ioBursts)  s += b; return s; }

    /** Turnaround time = finishTime - arrivalTime. */
    public double getTurnaround() { return finishTime - arrivalTime; }

    /** Response time = firstCpuTime - arrivalTime. */
    public double getResponse()   { return firstCpuTime < 0 ? 0 : firstCpuTime - arrivalTime; }

    /** Stretch (slowdown) = turnaround / total CPU time. */
    public double getStretch()    { double c = getTotalCpu(); return c > 0 ? getTurnaround() / c : 1; }
}
