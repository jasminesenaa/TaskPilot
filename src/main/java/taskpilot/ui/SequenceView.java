package taskpilot.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import taskpilot.AppModel;
import taskpilot.logic.Recommender;
import taskpilot.logic.TaskGraph;
import taskpilot.model.Task;

import java.util.List;

/** "Sequence": a valid order for every unfinished task. */
final class SequenceView {
    private SequenceView() { }

    static Node build(AppModel model) {
        TaskGraph graph = model.graph();
        List<Task> order = graph.suggestedSequence();

        VBox timeline = Ui.card("card-timeline");
        if (order.isEmpty()) {
            timeline.getChildren().add(Ui.wrapped("Nothing left to sequence. Every task is complete.", "text-secondary"));
        }
        for (int i = 0; i < order.size(); i++) {
            Task t = order.get(i);

            VBox rail = new VBox(4);
            rail.setAlignment(Pos.TOP_CENTER);
            rail.setMinWidth(32);
            rail.setPrefWidth(32);
            rail.getChildren().add(Ui.badge(Ui.label(String.valueOf(i + 1), i == 0 ? "badge-number-on" : "badge-number"),
                    i == 0 ? "badge-accent" : "badge-grey"));
            if (i < order.size() - 1) {
                Region line = new Region();
                line.getStyleClass().add("rail-line");
                VBox.setVgrow(line, Priority.ALWAYS);
                rail.getChildren().add(line);
            }

            VBox text = Ui.vbox(3, Ui.label(t.getTitle(), "task-title"), Ui.metaLine(t));
            List<Task> after = graph.unfinishedPrerequisites(t);
            if (!after.isEmpty()) {
                text.getChildren().add(Ui.wrapped("After: " + Recommender.titles(after), "text-secondary"));
            }
            text.setStyle("-fx-padding: 3 0 20 0;");
            HBox.setHgrow(text, Priority.ALWAYS);

            HBox row = new HBox(16, rail, text);
            row.setAlignment(Pos.TOP_LEFT);
            timeline.getChildren().add(row);
        }
        HBox.setHgrow(timeline, Priority.ALWAYS);
        timeline.setPrefWidth(10);
        timeline.setMaxWidth(Double.MAX_VALUE);

        VBox note = Ui.vbox(12,
                Ui.label("How this order is built", "panel-title"),
                Ui.wrapped("1.  A task only appears after everything it needs.", "text-body"),
                Ui.wrapped("2.  Among tasks that are ready, higher priority goes first.", "text-body"),
                Ui.wrapped("3.  If priority ties, the earlier deadline wins.", "text-body"),
                Ui.wrapped("This is a suggestion. You decide whether to follow it.", "text-secondary-small"));
        note.getStyleClass().add("note-card");
        note.setPrefWidth(300);
        note.setMinWidth(260);
        note.setMaxWidth(320);

        HBox layout = new HBox(24, timeline, note);
        layout.setAlignment(Pos.TOP_LEFT);
        return layout;
    }
}
