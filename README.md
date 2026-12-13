# CPU Scheduling Simulator

Discrete-Event Simulation (DES) tool in **Java** and **JavaFX** for analyzing and comparing classic and modern CPU scheduling policies on heterogeneous (CPU-bound and I/O-bound) workloads.

## Features
- **Classic schedulers**: FCFS, SJF, SRTF, Round Robin, Priority Scheduling (No Aging, Linear Aging, Exponential Aging).
- **Advanced schedulers**:
  - **Linux CFS** (virtual runtime weighted by `nice`, minimum granularity, `TreeSet` $O(\log N)$)
  - **MLFQ** (multi-level queues with increasing quanta, cumulative anti-abuse rule, periodic Priority Boost)
  - **Stride Scheduling** (deterministic proportional-share with tickets, stride, and pass)
- **Starvation & Fairness metrics**: Average/P95/P99/Max Waiting Time, Max Continuous Wait Streak, Turnaround Time, Response Time, Slowdown/Stretch, CPU Utilization, Context Switches, and Jain's Fairness Index.
- **Workloads & Visuals**: JSON workload import/export (Gson), reproducible synthetic workload generator (Uniform, Exponential, Heavy-Tailed Pareto), interactive Gantt chart, and comparative charts.

## How to Run

### Option 1 — Maven (recommended, works on Windows, macOS & Linux)
Requires **JDK 21+** and Maven (bundled inside IntelliJ IDEA):

1. Clone the repository and open the folder in **IntelliJ IDEA** (Maven automatically downloads Gson and the correct JavaFX libraries for your OS).
2. Run from the IntelliJ **Maven** panel: `Plugins → javafx → javafx:run`, or from terminal:
   ```bash
   mvn javafx:run
   ```

### Option 2 — Terminal (CLI batch mode)
Pass any JSON workload file to run all schedulers in terminal mode and save results to `results/last_results.json` and `results/last_results.csv`:
```bash
mvn compile exec:java -Dexec.mainClass="Main" -Dexec.args="workloads/starvation_heavy_tailed.json"
```

## Reference
- Andrew S. Tanenbaum, Herbert Bos, ***Modern Operating Systems***, Pearson.
