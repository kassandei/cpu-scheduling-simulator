package workload;

import process.Process;
import simulation.Config;
import java.util.List;

/** Holds the workload name, simulation config, and list of processes. */
public class Workload {
    public String name;
    public Config config;
    public List<Process> processes;

    public Workload() {}

    public Workload(String name, Config config, List<Process> processes) {
        this.name = (name == null || name.isBlank()) ? "Workload" : name;
        this.config = (config != null) ? config : new Config();
        this.processes = processes;
    }
}
