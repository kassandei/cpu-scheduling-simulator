package workload;

import com.google.gson.*;
import process.*;
import process.Process;
import simulation.Config;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * Loads and saves JSON workload files using Google Gson instead of fragile manual string parsing.
 */
public class WorkloadLoader {

    private static final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /**
     * Reads a JSON workload file and instantiates each entry as {@link CpuProcess} or {@link IoProcess}
     * inside a single {@code List<Process>}.
     */
    public static Workload load(Path path) throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        String name = root.has("name") ? root.get("name").getAsString() : path.getFileName().toString();
        Config cfg = root.has("config") ? gson.fromJson(root.get("config"), Config.class) : new Config();

        List<Process> list = new ArrayList<>();
        for (JsonElement elem : root.getAsJsonArray("processes")) {
            String type = elem.getAsJsonObject().has("type")
                    ? elem.getAsJsonObject().get("type").getAsString().toLowerCase() : "";
            Process p = (type.contains("i/o") || type.contains("io"))
                    ? gson.fromJson(elem, IoProcess.class)
                    : gson.fromJson(elem, CpuProcess.class);
            p.init(); // Gson skips our parameterized constructor, so init() sets remainingCpu, wakeUpTime, and stride
            list.add(p);
        }
        return new Workload(name, cfg, list);
    }

    /**
     * Saves a workload to a clean JSON file.
     * Uses explicit maps so only input properties are written (excluding runtime simulation counters).
     */
    public static void save(Path path, Workload workload) throws IOException {
        List<Map<String, Object>> procs = new ArrayList<>();
        for (Process p : workload.processes) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("pid", p.pid);
            item.put("arrivalTime", p.arrivalTime);
            item.put("type", p.getType());
            item.put("priority", p.priority);
            item.put("nice", p.nice);
            item.put("tickets", p.tickets);
            item.put("cpuBursts", p.cpuBursts);
            item.put("ioBursts", p.ioBursts);
            procs.add(item);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("name", workload.name);
        out.put("config", workload.config);
        out.put("processes", procs);

        if (path.getParent() != null) Files.createDirectories(path.getParent());
        Files.writeString(path, gson.toJson(out));
    }
}
