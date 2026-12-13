package gui;

import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import process.Process;
import simulation.*;
import java.util.*;

/**
 * Draws the interactive Gantt chart on a JavaFX {@link Pane}.
 * Uses standard {@link Rectangle} shapes with hover {@link Tooltip}s because JavaFX has no built-in Gantt widget.
 */
public class GanttDrawer {

    private static final Color[] COLORS = {
            Color.web("#4E79A7"), Color.web("#F28E2B"), Color.web("#E15759"), Color.web("#76B7B2"),
            Color.web("#59A14F"), Color.web("#EDC948"), Color.web("#B07AA1"), Color.web("#FF9DA7")
    };

    /**
     * Renders the CPU timeline (execution + context switches), one row per process (CPU, I/O, Ready wait),
     * and the bottom time axis scaled by {@code scale} pixels per time unit.
     */
    public static void draw(Pane pane, Result r, double scale) {
        pane.getChildren().clear();
        if (r == null) return;

        int left = 80, rowH = 28, y = 20;
        Map<String, Color> pidColor = new HashMap<>();
        for (int i = 0; i < r.processes.size(); i++) pidColor.put(r.processes.get(i).pid, COLORS[i % COLORS.length]);

        // Row 0: global CPU timeline (colored CPU bursts + dark gray Context Switches)
        addText(pane, "CPU", 10, y + 3, true);
        for (GanttBlock b : r.cpuBlocks) {
            Color c = GanttBlock.CS.equals(b.type) ? Color.DARKSLATEGRAY : pidColor.getOrDefault(b.pid, Color.STEELBLUE);
            addRect(pane, left, y, rowH - 6, b, c, scale);
        }

        // Process rows: CPU, I/O (light blue), and Ready Wait (yellow)
        y += rowH + 8;
        for (Process p : r.processes) {
            addText(pane, p.pid, 10, y + 3, true);
            for (GanttBlock b : r.processBlocks) {
                if (!b.pid.equals(p.pid)) continue;
                Color c = GanttBlock.CPU.equals(b.type) ? pidColor.getOrDefault(p.pid, Color.STEELBLUE)
                        : GanttBlock.IO.equals(b.type) ? Color.web("#0EA5E9") : Color.web("#FCD34D");
                addRect(pane, left, y, rowH - 6, b, c, scale);
            }
            y += rowH;
        }

        // Bottom time axis with numeric ticks
        double endX = left + r.makespan * scale;
        pane.getChildren().add(new Line(left, y + 6, endX, y + 6));
        // Keep axis tick labels roughly 60px apart regardless of zoom level so numbers never overlap
        double step = Math.max(1, Math.ceil(60 / scale));
        for (double t = 0; t <= r.makespan + 0.01; t += step) addText(pane, String.valueOf((int) t), left + t * scale - 6, y + 10, false);
        pane.setPrefSize(Math.max(800, endX + 50), y + 36);
    }

    /** Places a label at coordinates {@code (x, y)} on the Gantt pane. */
    private static void addText(Pane pane, String text, double x, double y, boolean bold) {
        Label l = new Label(text);
        l.setLayoutX(x); l.setLayoutY(y);
        if (bold) l.setStyle("-fx-font-weight: bold;");
        pane.getChildren().add(l);
    }

    /** Draws one colored interval block with a hover tooltip and optional PID text inside wide CPU blocks. */
    private static void addRect(Pane pane, int left, int y, int h, GanttBlock b, Color c, double scale) {
        double x = left + b.start * scale, w = Math.max(2, (b.end - b.start) * scale);
        Rectangle rect = new Rectangle(x, y, w, h);
        rect.setFill(c); rect.setStroke(Color.WHITE); rect.setStrokeWidth(0.5);
        Tooltip.install(rect, new Tooltip(b.pid + " [" + b.type + "] t=" + String.format("%.1f -> %.1f", b.start, b.end)));
        pane.getChildren().add(rect);
        if (w >= 26 && GanttBlock.CPU.equals(b.type)) {
            Label l = new Label(b.pid);
            l.setLayoutX(x + 4); l.setLayoutY(y + 3);
            l.setStyle("-fx-text-fill: white; -fx-font-size: 10; -fx-font-weight: bold;");
            l.setMouseTransparent(true);
            pane.getChildren().add(l);
        }
    }
}
