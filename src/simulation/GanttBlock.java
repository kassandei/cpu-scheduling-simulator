package simulation;

/** Single time interval [start, end] shown on the Gantt chart. */
public class GanttBlock {
    public static final String CPU = "CPU", IO = "IO", CS = "CS", READY = "READY";

    public double start, end;
    public final String pid, type, info;

    public GanttBlock(double start, double end, String pid, String type, String info) {
        this.start = start;
        this.end = end;
        this.pid = pid;
        this.type = type;
        this.info = info;
    }
}
