package simulation;

/** Single time interval [start, end] displayed in the Gantt chart. */
public class GanttBlock {
    public static final String CPU = "CPU";
    public static final String IO = "IO";
    public static final String CS = "CS";
    public static final String READY = "READY";

    public double start;
    public double end;
    public final String pid;
    public final String type;
    public final String info;

    public GanttBlock(double start, double end, String pid, String type, String info) {
        this.start = start;
        this.end = end;
        this.pid = pid;
        this.type = type;
        this.info = info;
    }
}
