package process;

import java.util.Arrays;

/**
 * Abstract superclass representing a simulated process.
 * Subclasses ({@link CpuProcess} and {@link IoProcess}) separate CPU-bound and I/O-bound workloads
 * so they can be stored together in a single polymorphic {@code List<Process>}.
 */
public abstract class Process {

    // Lifecycle states stored as simple Strings instead of an enum for readability
    public static final String NEW = "NEW", READY = "READY", RUNNING = "RUNNING", IO = "IO", DONE = "DONE";

    // Input properties (loaded from JSON or synthetic generator)
    public String pid = "P?", type;
    public double arrivalTime = 0;
    public int priority = 5;           // 1 = highest priority, larger number = lower priority
    public int nice = 0;               // Linux CFS nice value in [-20 .. +19]
    public int tickets = 100;          // Stride Scheduling tickets (>= 1)
    public double[] cpuBursts = {5};   // Alternating CPU burst durations
    public double[] ioBursts = {};     // I/O burst durations between CPU bursts

    // Runtime simulation fields (reset on each simulation run)
    public String state = NEW;
    public int burstIndex = 0;
    public double remainingCpu, wakeUpTime, firstCpuTime = -1, finishTime;
    public double readyEnterTime, waitingTime, maxSingleWait;

    // Extra counters used by advanced schedulers (CFS, MLFQ, Stride)
    public double vruntime, mlfqTimeUsed, stride, pass;
    public int cfsWeight = 1024, mlfqLevel;
    public boolean cfsStarted, strideStarted;

    /** Empty constructor required by Gson when loading a process from JSON. */
    protected Process() {}

    /** Creates a process with all scheduling parameters and initializes runtime fields. */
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

    /**
     * Validates input values and resets runtime counters before starting a simulation.
     * Called both by the constructor and right after Gson reads a JSON object.
     */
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

    /** Returns the process category label ("CPU-bound" or "I/O-bound"). */
    public abstract String getType();

    /**
     * Returns a fresh copy of this process with reset runtime fields.
     * Used so every scheduling algorithm runs on identical initial data.
     */
    public abstract Process copy();

    /** Returns true if an I/O burst follows the current CPU burst. */
    public boolean hasNextIo() { return burstIndex < ioBursts.length && ioBursts[burstIndex] > 0; }

    /** Returns the sum of all CPU burst durations for this process. */
    public double getTotalCpu() { double s = 0; for (double b : cpuBursts) s += b; return s; }

    /** Returns the sum of all I/O burst durations for this process. */
    public double getTotalIo()  { double s = 0; for (double b : ioBursts)  s += b; return s; }

    /** Turnaround Time = finishTime - arrivalTime (total time spent in the system). */
    public double getTurnaround() { return finishTime - arrivalTime; }

    /** Response Time = firstCpuTime - arrivalTime (wait before first CPU execution). */
    public double getResponse()   { return firstCpuTime < 0 ? 0 : firstCpuTime - arrivalTime; }

    /** Slowdown / Stretch = Turnaround Time / Total CPU Time (1.0x means zero delay). */
    public double getStretch()    { double c = getTotalCpu(); return c > 0 ? getTurnaround() / c : 1; }
}
