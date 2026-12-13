package simulation;

import com.google.gson.*;
import process.Process;
import scheduler.Scheduler;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * Computes and stores all performance, tail-latency, fairness, and starvation metrics
 * produced by one scheduling algorithm run.
 */
public class Result {

    private static final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public final String key, algorithm;
    public final List<Process> processes;
    public final List<GanttBlock> cpuBlocks, processBlocks;

    public final double makespan, avgWait, p95Wait, p99Wait, maxWait, maxSingleWait, tailRatio;
    public final double avgTurnaround, avgResponse, avgStretch, cpuUtil, jainFairness;
    public final int contextSwitches;

    /**
     * Aggregates per-process timings into standard averages, tail percentiles (P95/P99),
     * max continuous wait streak, slowdown/stretch, and Jain's Fairness Index.
     */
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

            // Jain's Fairness Index: J = (sum x_i)^2 / (n * sum x_i^2), with service rate x_i = CPU_i / Turnaround_i
            double rate = p.getTurnaround() > 0 ? p.getTotalCpu() / p.getTurnaround() : 1;
            sumRate += rate;
            sumRateSq += rate * rate;
        }

        // Sorting waiting times lets us read P95, P99, and Max directly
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

    /** Returns the p-th percentile (e.g. 95 or 99) from an already sorted array of waiting times. */
    private static double percentile(double[] sorted, int p) {
        // Maps p% onto a valid index in [0 .. length - 1]
        return sorted.length == 0 ? 0 : sorted[(int) Math.round((p / 100.0) * (sorted.length - 1))];
    }

    /**
     * Saves the summary metrics of all algorithms to a formatted JSON report.
     * Uses explicit maps so only clean summary metrics are written (excluding raw Gantt blocks).
     */
    public static void saveJson(Path path, List<Result> results) throws IOException {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Result r : results) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("algorithm", r.algorithm);
            row.put("makespan", r.makespan);
            row.put("avgWait", r.avgWait);
            row.put("p95Wait", r.p95Wait);
            row.put("p99Wait", r.p99Wait);
            row.put("maxWait", r.maxWait);
            row.put("maxSingleWait", r.maxSingleWait);
            row.put("tailRatio", r.tailRatio);
            row.put("avgTurnaround", r.avgTurnaround);
            row.put("avgResponse", r.avgResponse);
            row.put("avgStretch", r.avgStretch);
            row.put("cpuUtil", r.cpuUtil);
            row.put("jainFairness", r.jainFairness);
            row.put("contextSwitches", r.contextSwitches);
            rows.add(row);
        }
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        Files.writeString(path, gson.toJson(rows));
    }

    /** Exports all algorithm summary metrics to a CSV file (ready to open in Excel or Sheets). */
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
