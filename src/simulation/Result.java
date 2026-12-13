package simulation;

import com.google.gson.*;
import process.Process;
import scheduler.Scheduler;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

// Stores all quantitative metrics for one scheduling algorithm.
public class Result {

    private static final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public final String key, algorithm;
    public final transient List<Process> processes;
    public final transient List<GanttBlock> cpuBlocks, processBlocks;

    public final double makespan, avgWait, p95Wait, p99Wait, maxWait, maxSingleWait, tailRatio;
    public final double avgTurnaround, avgResponse, avgStretch, cpuUtil, jainFairness;
    public final int contextSwitches;

    public Result(Scheduler s, List<Process> processes, List<GanttBlock> cpuBlocks,
                  List<GanttBlock> processBlocks, double makespan, double busyCpu, int contextSwitches) {
        this.key = s.key;
        this.algorithm = s.name;
        this.processes = processes;
        this.cpuBlocks = cpuBlocks;
        this.processBlocks = processBlocks;
        this.makespan = makespan;
        this.contextSwitches = contextSwitches;

        int n = processes.size();
        double[] waits = new double[n];
        double sumW = 0, sumT = 0, sumR = 0, sumS = 0, streak = 0, sumRate = 0, sumRateSq = 0;

        for (int i = 0; i < n; i++) {
            Process p = processes.get(i);
            waits[i] = p.waitingTime;
            sumW += p.waitingTime;
            sumT += p.getTurnaround();
            sumR += p.getResponse();
            sumS += p.getStretch();
            if (p.maxSingleWait > streak) streak = p.maxSingleWait;

            // Jain's Fairness Index: J = (sum x_i)^2 / (n * sum x_i^2), x_i = CPU_i / Turnaround_i
            double rate = p.getTurnaround() > 0 ? p.getTotalCpu() / p.getTurnaround() : 1;
            sumRate += rate;
            sumRateSq += rate * rate;
        }

        Arrays.sort(waits);
        this.avgWait = n > 0 ? sumW / n : 0;
        this.p95Wait = percentile(waits, 95);
        this.p99Wait = percentile(waits, 99);
        this.maxWait = n > 0 ? waits[n - 1] : 0;
        this.maxSingleWait = streak;
        this.tailRatio = avgWait > 0 ? maxWait / avgWait : 1;
        this.avgTurnaround = n > 0 ? sumT / n : 0;
        this.avgResponse = n > 0 ? sumR / n : 0;
        this.avgStretch = n > 0 ? sumS / n : 0;
        this.cpuUtil = makespan > 0 ? (busyCpu / makespan) * 100 : 0;
        this.jainFairness = (n > 0 && sumRateSq > 0) ? (sumRate * sumRate) / (n * sumRateSq) : 1;
    }

    private static double percentile(double[] sorted, int p) {
        return sorted.length == 0 ? 0 : sorted[(int) Math.round((p / 100.0) * (sorted.length - 1))];
    }

    public static void saveJson(Path path, List<Result> results) throws IOException {
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        Files.writeString(path, gson.toJson(results));
    }

    public static void saveCsv(Path path, List<Result> results) throws IOException {
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        StringBuilder sb = new StringBuilder("Algorithm,Avg_WT,P95_WT,P99_WT,Max_WT,Max_Streak,Tail_Ratio,Avg_TT,Avg_RT,Stretch,CPU_%,Jain,CS\n");
        for (Result r : results) {
            sb.append(String.format(Locale.US, "\"%s\",%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.4f,%d%n",
                    r.algorithm, r.avgWait, r.p95Wait, r.p99Wait, r.maxWait, r.maxSingleWait, r.tailRatio,
                    r.avgTurnaround, r.avgResponse, r.avgStretch, r.cpuUtil, r.jainFairness, r.contextSwitches));
        }
        Files.writeString(path, sb.toString());
    }
}
