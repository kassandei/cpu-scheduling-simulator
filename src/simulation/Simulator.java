package simulation;

import process.Process;
import scheduler.Scheduler;
import scheduler.advanced.*;
import scheduler.classic.*;
import java.util.*;

// Discrete-Event CPU Simulator: jumps from one event timestamp to the next until all processes finish.
public class Simulator {

    private static final double EPS = 1e-9;

    public static List<Result> runAll(List<Process> processes, Config config) {
        List<Scheduler> schedulers = List.of(
                new FCFS(), new SJF(), new SRTF(), new RoundRobin(config),
                new Priority(Priority.NONE, config),
                new Priority(Priority.LINEAR, config),
                new Priority(Priority.EXPONENTIAL, config),
                new CFS(config), new MLFQ(config), new Stride(config));

        List<Result> results = new ArrayList<>();
        for (Scheduler s : schedulers) results.add(run(processes, config, s));
        return results;
    }

    public static Result run(List<Process> input, Config config, Scheduler scheduler) {
        List<Process> processes = new ArrayList<>();
        double time = Double.POSITIVE_INFINITY;
        for (Process p : input) {
            Process c = p.copy();
            processes.add(c);
            if (c.arrivalTime < time) time = c.arrivalTime;
        }

        List<GanttBlock> cpuBlocks = new ArrayList<>(), procBlocks = new ArrayList<>();
        if (processes.isEmpty()) return new Result(scheduler, processes, cpuBlocks, procBlocks, 0, 0, 0);

        double periodic = scheduler.getPeriodicInterval();
        double nextPeriodic = periodic > EPS ? time + periodic : Double.POSITIVE_INFINITY;
        Process running = null, lastOnCpu = null;
        double elapsed = 0, sliceLeft = 0, busyCpu = 0;
        int done = 0, csCount = 0;

        while (done < processes.size()) {
            // 1. Admit arrivals and I/O completions
            for (Process p : processes) {
                boolean arrive = Process.NEW.equals(p.state) && p.wakeUpTime <= time + EPS;
                boolean ioDone = Process.IO.equals(p.state) && p.wakeUpTime <= time + EPS;
                if (arrive || ioDone) {
                    if (ioDone) { p.burstIndex++; p.remainingCpu = p.cpuBursts[p.burstIndex]; }
                    p.state = Process.READY;
                    p.readyEnterTime = p.wakeUpTime;
                    scheduler.add(p, time, ioDone);
                }
            }

            // 2. Periodic scheduler tick (MLFQ Priority Boost / Priority Aging)
            if (periodic > EPS && time + EPS >= nextPeriodic) {
                scheduler.onPeriodic(processes, time);
                while (nextPeriodic <= time + EPS) nextPeriodic += periodic;
            }

            // 3. Preemption check
            if (running != null && scheduler.shouldPreempt(running, elapsed, time)) {
                running.state = Process.READY;
                running.readyEnterTime = time;
                scheduler.add(running, time, false);
                running = null;
            }

            // 4. Dispatch next ready process if CPU is free
            if (running == null && !scheduler.isEmpty()) {
                Process next = scheduler.pick(time);
                boolean didCs = false;
                if (lastOnCpu != null && lastOnCpu != next) {
                    csCount++;
                    if (config.contextSwitchTime > EPS) {
                        addBlock(cpuBlocks, new GanttBlock(time, time + config.contextSwitchTime, "CS", GanttBlock.CS, ""));
                        time += config.contextSwitchTime;
                        didCs = true;
                    }
                }
                double waited = time - next.readyEnterTime;
                if (waited > EPS) {
                    next.waitingTime += waited;
                    if (waited > next.maxSingleWait) next.maxSingleWait = waited;
                    addBlock(procBlocks, new GanttBlock(next.readyEnterTime, time, next.pid, GanttBlock.READY, ""));
                }
                if (next.firstCpuTime < 0) next.firstCpuTime = time;
                next.state = Process.RUNNING;
                running = lastOnCpu = next;
                elapsed = 0;
                sliceLeft = scheduler.getQuantum(running);
                if (didCs) continue;
            }

            // 5. Find timestamp of the next discrete event
            double nextTime = Double.POSITIVE_INFINITY;
            if (running != null) {
                nextTime = Math.min(nextTime, time + running.remainingCpu);
                nextTime = Math.min(nextTime, time + sliceLeft);
                if (elapsed + EPS < scheduler.getMinRunTime()) {
                    nextTime = Math.min(nextTime, time + scheduler.getMinRunTime() - elapsed);
                }
            }
            for (Process p : processes) {
                if ((Process.NEW.equals(p.state) || Process.IO.equals(p.state)) && p.wakeUpTime > time + EPS) {
                    nextTime = Math.min(nextTime, p.wakeUpTime);
                }
            }
            if (periodic > EPS && (running != null || !scheduler.isEmpty())) {
                nextTime = Math.min(nextTime, nextPeriodic);
            }

            // 6. Jump to nextTime and advance CPU accounting
            double dt = nextTime - time;
            if (running != null && dt > EPS) {
                addBlock(cpuBlocks, new GanttBlock(time, nextTime, running.pid, GanttBlock.CPU, ""));
                addBlock(procBlocks, new GanttBlock(time, nextTime, running.pid, GanttBlock.CPU, ""));
                running.remainingCpu = Math.max(0, running.remainingCpu - dt);
                elapsed += dt;
                sliceLeft -= dt;
                busyCpu += dt;
                scheduler.onRun(running, dt);
            }
            time = nextTime;

            // 7. Handle burst completion or quantum expiration
            if (running != null) {
                if (running.remainingCpu <= EPS) {
                    if (running.hasNextIo()) {
                        double io = running.ioBursts[running.burstIndex];
                        running.state = Process.IO;
                        running.wakeUpTime = time + io;
                        procBlocks.add(new GanttBlock(time, time + io, running.pid, GanttBlock.IO, ""));
                    } else {
                        running.state = Process.DONE;
                        running.finishTime = time;
                        done++;
                    }
                    running = null;
                } else if (sliceLeft <= EPS) {
                    running.state = Process.READY;
                    running.readyEnterTime = time;
                    scheduler.add(running, time, false);
                    running = null;
                }
            }
        }
        return new Result(scheduler, processes, cpuBlocks, procBlocks, time, busyCpu, csCount);
    }

    private static void addBlock(List<GanttBlock> list, GanttBlock b) {
        if (!list.isEmpty()) {
            GanttBlock last = list.get(list.size() - 1);
            if (last.pid.equals(b.pid) && last.type.equals(b.type) && Math.abs(last.end - b.start) <= EPS) {
                last.end = b.end;
                return;
            }
        }
        list.add(b);
    }
}
