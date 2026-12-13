package simulation;

import process.Process;
import scheduler.Scheduler;
import scheduler.advanced.*;
import scheduler.classic.*;
import java.util.*;

/**
 * Discrete-Event CPU Simulator.
 * Jumps directly to the next event timestamp instead of incrementing time by 1 each loop.
 */
public class Simulator {

    private static final double EPS = 1e-9;

    /** Runs all 10 schedulers on the same workload and returns their results. */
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

    /** Runs one simulation for a single scheduler on a fresh copy of the processes. */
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
            // 1. Admit new arrivals and processes finishing I/O
            for (Process p : processes) {
                boolean arrive = Process.NEW.equals(p.state) && p.wakeUpTime <= time + EPS;
                boolean ioDone = Process.IO.equals(p.state) && p.wakeUpTime <= time + EPS;
                if (arrive || ioDone) {
                    if (ioDone) { p.burstIndex++; p.remainingCpu = p.cpuBursts[p.burstIndex]; }
                    p.state = Process.READY;
                    // Use wakeUpTime (not 'time') so wait time is still right if it arrived during a CS
                    p.readyEnterTime = p.wakeUpTime;
                    scheduler.add(p, time, ioDone);
                }
            }

            // 2. Run periodic event if due (MLFQ Priority Boost / Priority Aging)
            if (periodic > EPS && time + EPS >= nextPeriodic) {
                scheduler.onPeriodic(processes, time);
                while (nextPeriodic <= time + EPS) nextPeriodic += periodic;
            }

            // 3. Check if the running process should be preempted
            if (running != null && scheduler.shouldPreempt(running, elapsed, time)) {
                running.state = Process.READY;
                running.readyEnterTime = time;
                scheduler.add(running, time, false);
                running = null;
            }

            // 4. If CPU is idle, pick the next ready process and apply context switch overhead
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
                // Re-check Step 1 if time moved forward during a context switch
                if (didCs) continue;
            }

            // 5. Find the timestamp of the next event
            double nextTime = Double.POSITIVE_INFINITY;
            if (running != null) {
                nextTime = Math.min(nextTime, time + running.remainingCpu);
                nextTime = Math.min(nextTime, time + sliceLeft);
                if (elapsed + EPS < scheduler.getMinRunTime()) {
                    // Stop at minGranularity so CFS can check preemption right away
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

            // 6. Jump to nextTime and update CPU time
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

            // 7. Handle burst completion (go to IO or DONE) or quantum expiration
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

    /** Merges two adjacent blocks of the same process and state into one rectangle. */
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
