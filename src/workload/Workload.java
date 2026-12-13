package workload;

import process.Process;
import simulation.Config;
import java.util.List;

/**
 * Simple container holding a workload's name, simulation parameters, and list of processes.
 */
public class Workload {
    public String name;
    public Config config;
    public List<Process> processes;

    /** Empty constructor used when creating or loading a workload. */
    public Workload() {}

    /** Builds a workload with safe defaults if name or config is missing. */
    public Workload(String name, Config config, List<Process> processes) {
        this.name = (name == null || name.isBlank()) ? "Workload" : name;
        this.config = (config != null) ? config : new Config();
        this.processes = processes;
    }
}
