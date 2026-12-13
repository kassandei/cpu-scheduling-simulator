package simulation;

/**
 * Represents a single time interval {@code [start, end]} drawn as a colored rectangle in the Gantt chart.
 */
public class GanttBlock {
    public static final String CPU = "CPU", IO = "IO", CS = "CS", READY = "READY";

    public double start, end;
    public final String pid, type, info;

    /** Creates one timeline block for a process (or "CS" for a context switch). */
    public GanttBlock(double start, double end, String pid, String type, String info) {
        this.start = start;
        this.end = end;
        this.pid = pid;
        this.type = type;
        this.info = info;
    }
}
