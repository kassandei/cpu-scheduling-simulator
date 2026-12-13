package process;

import java.util.Arrays;

// Abstract base class for all processes (subclasses: CpuProcess and IoProcess).
public abstract class Process {

    public static final String NEW = "NEW", READY = "READY", RUNNING = "RUNNING", IO = "IO", DONE = "DONE";

    // Input fields (loaded/saved by Gson)
    public String pid = "P?", type;
    public double arrivalTime = 0;
    public int priority = 5;           // 1 = highest priority
    public int nice = 0;               // Linux CFS [-20 .. +19]
    public int tickets = 100;          // Stride Scheduling tickets
    public double[] cpuBursts = {5};
    public double[] ioBursts = {};

    // Runtime simulation fields (transient = ignored when saving JSON)
    public transient String state = NEW;
    public transient int burstIndex = 0;
    public transient double remainingCpu, wakeUpTime, firstCpuTime = -1, finishTime;
    public transient double readyEnterTime, waitingTime, maxSingleWait;

    // Advanced scheduler fields (CFS, MLFQ, Stride)
    public transient double vruntime, mlfqTimeUsed, stride, pass;
    public transient int cfsWeight = 1024, mlfqLevel;
    public transient boolean cfsStarted, strideStarted;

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

    // Resets runtime state (called by constructor and after Gson loads from JSON).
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

    public abstract String getType();
    public abstract Process copy();

    public boolean hasNextIo() { return burstIndex < ioBursts.length && ioBursts[burstIndex] > 0; }
    public double getTotalCpu() { double s = 0; for (double b : cpuBursts) s += b; return s; }
    public double getTotalIo()  { double s = 0; for (double b : ioBursts)  s += b; return s; }
    public double getTurnaround() { return finishTime - arrivalTime; }
    public double getResponse()   { return firstCpuTime < 0 ? 0 : firstCpuTime - arrivalTime; }
    public double getStretch()    { double c = getTotalCpu(); return c > 0 ? getTurnaround() / c : 1; }
}
