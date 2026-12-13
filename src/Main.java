import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import simulation.Result;
import simulation.Simulator;
import workload.Workload;
import workload.WorkloadLoader;

import java.nio.file.Path;
import java.util.List;

/** Entry point: opens the JavaFX GUI, or runs in terminal mode if a JSON path is passed. */
public class Main extends Application {

    /** Loads main.fxml and shows the main window. */
    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/gui/main.fxml"));
        stage.setTitle("CPU Scheduling Simulator");
        stage.setScene(new Scene(loader.load()));
        stage.show();
    }

    /** Launches the GUI with no arguments, or runs all schedulers in CLI mode with a JSON file. */
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            launch(args);
            return;
        }
        Workload w = WorkloadLoader.load(Path.of(args[0]));
        List<Result> results = Simulator.runAll(w.processes, w.config);
        Result.saveJson(Path.of("results", "last_results.json"), results);
        Result.saveCsv(Path.of("results", "last_results.csv"), results);

        System.out.println("=== " + w.name + " (" + w.processes.size() + " processes) ===");
        System.out.printf("%-28s %7s %7s %7s %7s %7s %7s %6s %5s%n",
                "Algorithm", "AvgWT", "P95WT", "P99WT", "MaxWT", "AvgTT", "Stretch", "Jain", "CS#");
        for (Result r : results) {
            System.out.printf("%-28s %7.2f %7.2f %7.2f %7.2f %7.2f %7.2f %6.3f %5d%n",
                    r.algorithm, r.avgWait, r.p95Wait, r.p99Wait, r.maxWait,
                    r.avgTurnaround, r.avgStretch, r.jainFairness, r.contextSwitches);
        }
        javafx.application.Platform.exit();
    }
}
