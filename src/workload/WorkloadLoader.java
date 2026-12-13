package workload;

import com.google.gson.*;
import process.*;
import process.Process;
import simulation.Config;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

// Reads and saves JSON workload files using Gson.
public class WorkloadLoader {

    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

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
            p.init();
            list.add(p);
        }
        return new Workload(name, cfg, list);
    }

    public static void save(Path path, Workload workload) throws IOException {
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        Files.writeString(path, gson.toJson(workload));
    }
}
