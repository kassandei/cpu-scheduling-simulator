package gui;

import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import process.Process;
import simulation.*;
import workload.*;

import java.io.File;
import java.nio.file.*;
import java.util.*;

/** Controller for main.fxml (connects the Scene Builder UI to the simulator). */
public class MainController {

    private static final String[] METRICS = {
            "Avg Waiting Time", "P95 Waiting Time", "P99 Waiting Time", "Max Waiting Time",
            "Max Continuous Streak", "Tail Ratio", "Avg Turnaround", "Avg Response",
            "Avg Stretch", "CPU %", "Jain Fairness", "Context Switches"
    };

    @FXML private Label statusLabel;
    @FXML private VBox algoChecksBox;
    @FXML private TableView<Result> compareTable;
    @FXML private TableView<Process> detailTable;
    @FXML private ComboBox<String> detailCombo, ganttCombo, chartCombo, starvationCombo;
    @FXML private Slider zoomSlider;
    @FXML private Pane ganttPane;
    @FXML private BarChart<String, Number> barChart, starvationChart, processWaitChart;

    private Workload workload;
    private Config config = new Config();
    private List<Result> results = new ArrayList<>();
    private final List<CheckBox> checks = new ArrayList<>();

    /** Runs automatically at startup: sets up columns and loads the default sample workload. */
    @FXML
    public void initialize() {
        setupCompareTable();
        chartCombo.getItems().addAll(METRICS);
        chartCombo.getSelectionModel().selectFirst();
        zoomSlider.valueProperty().addListener((o, a, b) -> onUpdateGantt());

        Path sample = Path.of("workloads", "starvation_heavy_tailed.json");
        if (Files.exists(sample)) loadFile(sample);
        else { workload = WorkloadGenerator.generate(12, 0.45, WorkloadGenerator.HEAVY_TAILED, 42, config); runAll(); }
    }

    /** Opens a file picker to load a JSON workload. */
    @FXML private void onLoad() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        if (new File("workloads").isDirectory()) fc.setInitialDirectory(new File("workloads"));
        File f = fc.showOpenDialog(statusLabel.getScene().getWindow());
        if (f != null) loadFile(f.toPath());
    }

    /** Opens a popup to generate a synthetic workload with custom parameters. */
    @FXML private void onGenerate() {
        TextField nF = new TextField("15"), ioF = new TextField("45"), seedF = new TextField("42");
        ComboBox<String> dist = new ComboBox<>();
        dist.getItems().addAll(WorkloadGenerator.HEAVY_TAILED, WorkloadGenerator.UNIFORM, WorkloadGenerator.EXPONENTIAL);
        dist.getSelectionModel().selectFirst();

        GridPane g = new GridPane(); g.setHgap(10); g.setVgap(8);
        g.addRow(0, new Label("Processes:"), nF);
        g.addRow(1, new Label("I/O ratio (%):"), ioF);
        g.addRow(2, new Label("Distribution:"), dist);
        g.addRow(3, new Label("Seed:"), seedF);
        if (!askOk("Generate Workload", g)) return;

        workload = WorkloadGenerator.generate((int) num(nF, 15, 2), Math.min(1, num(ioF, 45, 0) / 100),
                dist.getValue(), (long) num(seedF, 42, 0), config);
        runAll();
    }

    /** Opens a popup to change simulation parameters (context switch, quanta, aging, CFS, MLFQ). */
    @FXML private void onParameters() {
        TextField cs = new TextField("" + config.contextSwitchTime), rr = new TextField("" + config.rrQuantum);
        TextField ag = new TextField("" + config.agingInterval), cfs = new TextField("" + config.cfsLatency);
        TextField minG = new TextField("" + config.cfsMinGranularity), boost = new TextField("" + config.mlfqBoostInterval);

        GridPane g = new GridPane(); g.setHgap(10); g.setVgap(8);
        g.addRow(0, new Label("Context Switch:"), cs);    g.addRow(1, new Label("RR Quantum:"), rr);
        g.addRow(2, new Label("Aging Interval:"), ag);    g.addRow(3, new Label("CFS Latency:"), cfs);
        g.addRow(4, new Label("CFS Min Gran.:"), minG);   g.addRow(5, new Label("MLFQ Boost:"), boost);
        if (!askOk("Simulation Parameters", g)) return;

        config.contextSwitchTime = num(cs, config.contextSwitchTime, 0);
        config.rrQuantum = num(rr, config.rrQuantum, 0.5);
        config.agingInterval = num(ag, config.agingInterval, 1);
        config.cfsLatency = num(cfs, config.cfsLatency, 1);
        config.cfsMinGranularity = num(minG, config.cfsMinGranularity, 0.5);
        config.mlfqBoostInterval = num(boost, config.mlfqBoostInterval, 5);
        runAll();
    }

    /** Saves the current workload to a JSON file. */
    @FXML private void onSave() {
        if (workload == null) return;
        FileChooser fc = new FileChooser(); fc.setInitialFileName("workload.json");
        File f = fc.showSaveDialog(statusLabel.getScene().getWindow());
        if (f != null) try { WorkloadLoader.save(f.toPath(), new Workload(workload.name, config.copy(), workload.processes)); }
        catch (Exception e) { new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait(); }
    }

    /** Exports the selected algorithms' results to a CSV file. */
    @FXML private void onExportCsv() {
        FileChooser fc = new FileChooser(); fc.setInitialFileName("results.csv");
        File f = fc.showSaveDialog(statusLabel.getScene().getWindow());
        if (f != null) try { Result.saveCsv(f.toPath(), selected()); }
        catch (Exception e) { new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait(); }
    }

    @FXML private void onSelectAll()   { for (CheckBox c : checks) c.setSelected(true);  updateCompare(); }
    @FXML private void onSelectNone()  { for (CheckBox c : checks) c.setSelected(false); updateCompare(); }

    /** Selects only the 3 Priority Aging variants for quick comparison. */
    @FXML private void onSelectAging() {
        for (int i = 0; i < checks.size(); i++) checks.get(i).setSelected("PRIO".equals(results.get(i).key));
        updateCompare();
    }

    private void loadFile(Path path) {
        try { workload = WorkloadLoader.load(path); config = workload.config.copy(); runAll(); }
        catch (Exception e) { new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait(); }
    }

    /** Runs all schedulers, saves JSON/CSV reports, and updates every tab. */
    private void runAll() {
        results = Simulator.runAll(workload.processes, config);
        try { Result.saveJson(Path.of("results", "last_results.json"), results);
              Result.saveCsv(Path.of("results", "last_results.csv"), results); } catch (Exception ignored) {}

        statusLabel.setText(workload.name + "  (" + workload.processes.size() + " processes)");
        algoChecksBox.getChildren().clear(); checks.clear();
        detailCombo.getItems().clear(); ganttCombo.getItems().clear(); starvationCombo.getItems().clear();

        int noAgingIdx = 0;
        for (int i = 0; i < results.size(); i++) {
            Result r = results.get(i);
            CheckBox cb = new CheckBox(r.algorithm);
            cb.setSelected(true);
            cb.setOnAction(e -> updateCompare());
            checks.add(cb); algoChecksBox.getChildren().add(cb);
            detailCombo.getItems().add(r.algorithm);
            ganttCombo.getItems().add(r.algorithm);
            starvationCombo.getItems().add(r.algorithm);
            if (r.algorithm.contains("No Aging")) noAgingIdx = i;
        }
        if (!results.isEmpty()) {
            detailCombo.getSelectionModel().selectFirst();
            ganttCombo.getSelectionModel().selectFirst();
            starvationCombo.getSelectionModel().select(noAgingIdx);
        }
        updateCompare(); onUpdateDetails(); onUpdateGantt(); onUpdateStarvationChart();
    }

    /** Returns only the results checked in the left sidebar. */
    private List<Result> selected() {
        List<Result> list = new ArrayList<>();
        for (int i = 0; i < checks.size(); i++) if (checks.get(i).isSelected()) list.add(results.get(i));
        return list;
    }

    /** Updates the Compare table, the single-metric chart, and the Avg/P95/Max starvation chart. */
    private void updateCompare() {
        List<Result> sel = selected();
        compareTable.getItems().setAll(sel);
        onUpdateChart();

        starvationChart.getData().clear();
        XYChart.Series<String, Number> sAvg = new XYChart.Series<>(), sP95 = new XYChart.Series<>(), sMax = new XYChart.Series<>();
        sAvg.setName("Avg WT"); sP95.setName("P95 WT"); sMax.setName("Max WT");
        for (Result r : sel) {
            String n = r.algorithm.replace("Priority (", "Prio (").replace("Round Robin", "RR");
            sAvg.getData().add(new XYChart.Data<>(n, r.avgWait));
            sP95.getData().add(new XYChart.Data<>(n, r.p95Wait));
            sMax.getData().add(new XYChart.Data<>(n, r.maxWait));
        }
        starvationChart.getData().add(sAvg); starvationChart.getData().add(sP95); starvationChart.getData().add(sMax);
    }

    /** Updates the Details table showing only the columns used by the selected algorithm. */
    @FXML private void onUpdateDetails() {
        int i = detailCombo.getSelectionModel().getSelectedIndex();
        if (i < 0 || i >= results.size()) return;
        Result r = results.get(i);

        detailTable.getColumns().clear();
        col(detailTable, "PID", p -> p.pid);              col(detailTable, "Type", p -> p.getType());
        col(detailTable, "Arrival", p -> fmt(p.arrivalTime)); col(detailTable, "CPU", p -> fmt(p.getTotalCpu()));
        col(detailTable, "I/O", p -> fmt(p.getTotalIo()));
        if ("PRIO".equals(r.key))    col(detailTable, "Priority", p -> "" + p.priority);
        if ("CFS".equals(r.key))   { col(detailTable, "Nice", p -> "" + p.nice); col(detailTable, "vruntime", p -> fmt(p.vruntime)); }
        if ("MLFQ".equals(r.key))    col(detailTable, "Queue", p -> "Q" + p.mlfqLevel);
        if ("STRIDE".equals(r.key)){ col(detailTable, "Tickets", p -> "" + p.tickets); col(detailTable, "Pass", p -> fmt(p.pass)); }
        col(detailTable, "Waiting", p -> fmt(p.waitingTime));   col(detailTable, "Streak", p -> fmt(p.maxSingleWait));
        col(detailTable, "Turnaround", p -> fmt(p.getTurnaround())); col(detailTable, "Response", p -> fmt(p.getResponse()));
        col(detailTable, "Stretch", p -> fmt(p.getStretch()) + "x");
        detailTable.getItems().setAll(r.processes);
    }

    /** Redraws the Gantt chart for the selected algorithm and zoom level. */
    @FXML private void onUpdateGantt() {
        int i = ganttCombo.getSelectionModel().getSelectedIndex();
        if (i >= 0 && i < results.size()) GanttDrawer.draw(ganttPane, results.get(i), zoomSlider.getValue());
    }

    /** Redraws the comparison bar chart for the selected metric. */
    @FXML private void onUpdateChart() {
        int m = chartCombo.getSelectionModel().getSelectedIndex();
        if (m < 0) return;
        barChart.getData().clear(); barChart.setTitle(METRICS[m]);
        XYChart.Series<String, Number> s = new XYChart.Series<>();
        for (Result r : selected()) s.getData().add(new XYChart.Data<>(r.algorithm, metric(r, m)));
        barChart.getData().add(s);
    }

    /** Draws Total Wait and Max Streak for each process, sorted from lowest to highest wait. */
    @FXML private void onUpdateStarvationChart() {
        int i = starvationCombo.getSelectionModel().getSelectedIndex();
        if (i < 0 || i >= results.size()) return;
        List<Process> sorted = new ArrayList<>(results.get(i).processes);
        sorted.sort((a, b) -> Double.compare(a.waitingTime, b.waitingTime));

        processWaitChart.getData().clear();
        XYChart.Series<String, Number> w = new XYChart.Series<>(), st = new XYChart.Series<>();
        w.setName("Total Wait"); st.setName("Max Streak");
        for (Process p : sorted) { w.getData().add(new XYChart.Data<>(p.pid, p.waitingTime)); st.getData().add(new XYChart.Data<>(p.pid, p.maxSingleWait)); }
        processWaitChart.getData().add(w); processWaitChart.getData().add(st);
    }

    /** Sets up the columns of the Compare table. */
    private void setupCompareTable() {
        col(compareTable, "Algorithm", r -> r.algorithm);
        col(compareTable, "Avg WT", r -> fmt(r.avgWait));       col(compareTable, "P95 WT", r -> fmt(r.p95Wait));
        col(compareTable, "P99 WT", r -> fmt(r.p99Wait));       col(compareTable, "Max WT", r -> fmt(r.maxWait));
        col(compareTable, "Streak", r -> fmt(r.maxSingleWait)); col(compareTable, "Avg TT", r -> fmt(r.avgTurnaround));
        col(compareTable, "Avg RT", r -> fmt(r.avgResponse));   col(compareTable, "Stretch", r -> fmt(r.avgStretch) + "x");
        col(compareTable, "CPU %", r -> fmt(r.cpuUtil) + "%");  col(compareTable, "Jain", r -> String.format("%.3f", r.jainFairness));
        col(compareTable, "CS #", r -> "" + r.contextSwitches);
    }

    private interface TextFn<T> { String get(T item); }

    /** Helper to add a text column to a TableView without repeating boilerplate. */
    private <T> void col(TableView<T> t, String title, TextFn<T> fn) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setCellValueFactory(v -> new SimpleStringProperty(fn.get(v.getValue())));
        t.getColumns().add(c);
    }

    /** Returns the metric value matching the selected index in METRICS. */
    private double metric(Result r, int m) {
        double[] v = { r.avgWait, r.p95Wait, r.p99Wait, r.maxWait, r.maxSingleWait, r.tailRatio,
                r.avgTurnaround, r.avgResponse, r.avgStretch, r.cpuUtil, r.jainFairness, r.contextSwitches };
        return v[m];
    }

    /** Opens a simple OK/Cancel popup dialog. */
    private boolean askOk(String title, GridPane content) {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle(title); d.getDialogPane().setContent(content);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        return d.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    /** Reads a number from a text field (accepts both ',' and '.'), returning def on error. */
    private double num(TextField f, double def, double min) {
        try { return Math.max(min, Double.parseDouble(f.getText().trim().replace(',', '.'))); }
        catch (Exception e) { return def; }
    }

    private static String fmt(double v) { return String.format("%.2f", v); }
}
