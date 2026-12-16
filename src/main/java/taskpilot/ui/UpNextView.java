package taskpilot.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import taskpilot.AppModel;
import taskpilot.logic.Recommender;
import taskpilot.logic.Recommender.Reason;
import taskpilot.logic.Recommender.Recommendation;
import taskpilot.logic.TaskGraph;
import taskpilot.model.Task;

import java.util.List;

/** "Up Next": the recommended task, why it was picked, and what else is ready or blocked. */
final class UpNextView {
    private UpNextView() { }

    static Node build(AppModel model) {
        TaskGraph graph = model.graph();
        Recommendation rec = Recommender.recommend(graph, model.skipped());

        VBox root = Ui.vbox(24);
        if (rec != null) {
            root.getChildren().add(hero(model, rec));
        } else if (graph.unfinishedCount() == 0) {
            root.getChildren().add(message("You're all caught up",
                    "Every task is complete. Add a new one whenever you're ready."));
        } else {
            root.getChildren().add(message("Nothing is ready yet",
                    "Every open task is waiting on a prerequisite. The Dependencies view shows what to finish first."));
        }
        root.getChildren().add(stats(graph));
        root.getChildren().add(lists(graph, rec));
        return root;
    }

    private static Node message(String title, String text) {
        VBox card = Ui.card("card-empty");
        card.setAlignment(Pos.CENTER);
        card.getChildren().addAll(Ui.label(title, "empty-title"), Ui.wrapped(text, "text-secondary"));
        return card;
    }

    // ---- hero ------------------------------------------------------------

    private static Node hero(AppModel model, Recommendation rec) {
        Task t = rec.task();

        Label eyebrow = Ui.chip("Recommended next", "chip-accent");
        Label title = Ui.wrapped(t.getTitle(), "hero-title");

        Label priority = Ui.label(t.getPriority().getLabel() + " priority", "meta-strong");
        priority.setStyle("-fx-text-fill: " + t.getPriority().getColor() + ";");
        HBox meta = Ui.hbox(14,
                Ui.hbox(8, Ui.dot(t.getCategory().getColor()), Ui.label(t.getCategory().getLabel(), "text-body")),
                priority,
                Ui.label(Recommender.relativeDue(t.getDeadline()) + " \u00B7 " + Ui.shortDate(t.getDeadline()), t.isOverdue() ? "meta-overdue" : "text-body"));

        String rankText = "#" + rec.rank() + " of " + rec.readyCount() + " ready "
                + (rec.readyCount() == 1 ? "task" : "tasks") + ", ranked by priority, then deadline.";
        Label rank = Ui.wrapped(rankText, "text-secondary");

        Button done = new Button("Mark as done");
        done.getStyleClass().add("btn-primary-large");
        done.setGraphic(Icons.icon(Icons.CHECK, 18, "#FFFFFF"));
        done.setOnAction(e -> model.toggleDone(t.getId()));
        HBox buttons = Ui.hbox(12, done);
        if (rec.readyCount() > 1) {
            Button skip = new Button("Skip for now");
            skip.getStyleClass().add("btn-soft-large");
            skip.setOnAction(e -> model.skip(t.getId()));
            buttons.getChildren().add(skip);
        }

        VBox left = Ui.vbox(16, eyebrow, title, meta, rank, Ui.vSpacer(), buttons);
        left.setMinWidth(0);
        HBox.setHgrow(left, Priority.ALWAYS);

        VBox why = Ui.vbox(16, Ui.label("Why this task?", "panel-title"));
        why.getStyleClass().add("why-panel");
        why.setPrefWidth(360);
        why.setMinWidth(300);
        why.setMaxWidth(380);
        for (Reason r : rec.reasons()) {
            VBox text = Ui.vbox(2, Ui.label(r.title(), "reason-title"), Ui.wrapped(r.text(), "text-body"));
            HBox.setHgrow(text, Priority.ALWAYS);
            HBox row = new HBox(12, Ui.badge(Icons.icon(Icons.CHECK, 12, "#1B6E34"), "badge-ready-small"), text);
            row.setAlignment(Pos.TOP_LEFT);
            why.getChildren().add(row);
        }

        HBox card = new HBox(32, left, why);
        card.getStyleClass().add("hero-card");
        return card;
    }

    // ---- stats -----------------------------------------------------------

    private static Node stats(TaskGraph graph) {
        HBox row = new HBox(16,
                stat("Ready", graph.readyTasks().size(), "stat-ready"),
                stat("Blocked", graph.blockedTasks().size(), "stat-blocked"),
                stat("Overdue", graph.overdueTasks().size(), "stat-overdue"),
                stat("Completed", graph.doneTasks().size(), "stat-done"));
        return row;
    }

    private static Node stat(String label, int value, String numberClass) {
        VBox card = Ui.card("card-stat");
        card.getChildren().addAll(Ui.label(label, "stat-label"), Ui.label(String.valueOf(value), "stat-number", numberClass));
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setPrefWidth(10);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    // ---- lists -----------------------------------------------------------

    private static Node lists(TaskGraph graph, Recommendation rec) {
        List<Task> ready = graph.readyTasks();

        VBox alsoReady = Ui.card();
        alsoReady.getChildren().add(Ui.label("Also ready", "card-title"));
        int shown = 0;
        for (int i = 0; i < ready.size(); i++) {
            Task t = ready.get(i);
            if (rec != null && t == rec.task()) continue;
            shown++;
            alsoReady.getChildren().add(Ui.divider());
            VBox mid = Ui.vbox(2, Ui.label(t.getTitle(), "task-title"), Ui.metaLine(t));
            HBox.setHgrow(mid, Priority.ALWAYS);
            alsoReady.getChildren().add(listRow(Ui.badge(Ui.label(String.valueOf(i + 1), "badge-number"), "badge-grey"), mid,
                    Ui.relativeDueLabel(t, "text-secondary")));
        }
        if (shown == 0) alsoReady.getChildren().add(Ui.wrapped("No other tasks are ready right now.", "text-secondary"));

        VBox waiting = Ui.card();
        waiting.getChildren().add(Ui.label("Waiting on something", "card-title"));
        List<Task> blocked = graph.blockedTasks();
        for (Task t : blocked) {
            waiting.getChildren().add(Ui.divider());
            Label needs = Ui.wrapped("Waiting on: " + Recommender.titles(graph.unfinishedPrerequisites(t)), "text-secondary");
            VBox mid = Ui.vbox(2, Ui.label(t.getTitle(), "task-title"), needs);
            HBox.setHgrow(mid, Priority.ALWAYS);
            HBox row = listRow(Ui.badge(Icons.icon(Icons.LOCK, 14, "#A14A00"), "badge-blocked"), mid);
            row.setAlignment(Pos.TOP_LEFT);
            waiting.getChildren().add(row);
        }
        if (blocked.isEmpty()) waiting.getChildren().add(Ui.wrapped("Nothing is blocked. Every open task can start.", "text-secondary"));

        for (VBox c : new VBox[]{alsoReady, waiting}) {
            HBox.setHgrow(c, Priority.ALWAYS);
            c.setPrefWidth(10);
            c.setMaxWidth(Double.MAX_VALUE);
        }
        HBox row = new HBox(24, alsoReady, waiting);
        row.setAlignment(Pos.TOP_LEFT);
        return row;
    }

    private static HBox listRow(Node... children) {
        HBox row = new HBox(14, children);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("list-row");
        return row;
    }
}
