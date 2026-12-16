package taskpilot.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import taskpilot.AppModel;
import taskpilot.ds.MergeSort;
import taskpilot.logic.Recommender;
import taskpilot.logic.TaskGraph;
import taskpilot.model.Status;
import taskpilot.model.Task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** "All Tasks": search, filter, complete, edit and delete tasks. Blocked tasks are locked. */
final class AllTasksView {
    private static final String[][] FILTERS = {
            {"all", "All"}, {"ready", "Ready"}, {"blocked", "Blocked"}, {"overdue", "Overdue"}, {"done", "Completed"}
    };

    // Kept between redraws so the filter and search survive completing a task.
    private String filter = "all";
    private String query = "";

    Node build(AppModel model) {
        TaskGraph graph = model.graph();
        VBox list = new VBox();
        list.getStyleClass().add("card-flush");
        Runnable fill = () -> fillRows(model, list);

        TextField search = new TextField(query);
        search.setPromptText("Search tasks");
        search.getStyleClass().addAll("field", "search-field");
        search.textProperty().addListener((o, oldV, newV) -> {
            query = newV;
            fill.run();
        });
        StackPane searchBox = new StackPane(search, searchIcon());
        StackPane.setAlignment(search, Pos.CENTER_LEFT);
        HBox.setHgrow(searchBox, Priority.ALWAYS);
        search.setMaxWidth(Double.MAX_VALUE);

        ToggleGroup group = new ToggleGroup();
        HBox segmented = new HBox(2);
        segmented.getStyleClass().add("segmented");
        for (String[] f : FILTERS) {
            ToggleButton b = new ToggleButton(f[1] + "  " + count(graph, f[0]));
            b.getStyleClass().add("segment");
            b.setToggleGroup(group);
            b.setSelected(f[0].equals(filter));
            b.setOnAction(e -> {
                filter = f[0];
                fill.run();
            });
            segmented.getChildren().add(b);
        }
        group.selectedToggleProperty().addListener((o, oldT, newT) -> {
            if (newT == null && oldT != null) oldT.setSelected(true);
        });

        fill.run();
        HBox toolbar = new HBox(12, searchBox, segmented);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        return Ui.vbox(20, toolbar, list);
    }

    private static Node searchIcon() {
        Node icon = Icons.icon(Icons.SEARCH, 18, "#6E6E73");
        StackPane.setAlignment(icon, Pos.CENTER_LEFT);
        StackPane.setMargin(icon, new javafx.geometry.Insets(0, 0, 0, 14));
        icon.setMouseTransparent(true);
        return icon;
    }

    private static int count(TaskGraph graph, String key) {
        switch (key) {
            case "ready": return graph.readyTasks().size();
            case "blocked": return graph.blockedTasks().size();
            case "overdue": return graph.overdueTasks().size();
            case "done": return graph.doneTasks().size();
            default: return graph.allTasks().size();
        }
    }

    private void fillRows(AppModel model, VBox list) {
        TaskGraph graph = model.graph();
        String q = query.trim().toLowerCase(Locale.ROOT);

        List<Task> tasks = new ArrayList<>(graph.allTasks());
        MergeSort.sort(tasks, Comparator.<Task>comparingInt(t -> graph.statusOf(t).ordinal()).thenComparing(TaskGraph.RANK));

        list.getChildren().clear();
        boolean first = true;
        for (Task t : tasks) {
            Status st = graph.statusOf(t);
            if (filter.equals("overdue")) {
                if (!t.isOverdue()) continue;
            } else if (!filter.equals("all") && !st.name().toLowerCase(Locale.ROOT).equals(filter)) continue;
            if (!q.isEmpty() && !t.getTitle().toLowerCase(Locale.ROOT).contains(q)) continue;
            if (!first) list.getChildren().add(Ui.divider());
            list.getChildren().add(row(model, graph, t, st));
            first = false;
        }
        if (first) {
            Label none = Ui.label("No tasks match.", "text-secondary");
            none.setMaxWidth(Double.MAX_VALUE);
            none.setAlignment(Pos.CENTER);
            none.setStyle("-fx-padding: 48 0 48 0;");
            list.getChildren().add(none);
        }
    }

    private Node row(AppModel model, TaskGraph graph, Task t, Status st) {
        Button check = new Button();
        check.getStyleClass().add("check-btn");
        check.setGraphic(ring(st));
        List<Task> doneDependents = st == Status.DONE ? graph.completedDependents(t) : List.of();
        check.setDisable(st == Status.BLOCKED || !doneDependents.isEmpty());
        check.setAccessibleText(st == Status.DONE ? "Mark " + t.getTitle() + " as not done"
                : st == Status.BLOCKED ? t.getTitle() + " is blocked" : "Mark " + t.getTitle() + " as done");
        check.setOnAction(e -> model.toggleDone(t.getId()));

        Label title = Ui.label(t.getTitle(), "task-title");
        if (st == Status.DONE) title.getStyleClass().add("task-title-done");
        VBox mid = Ui.vbox(3, title, Ui.metaLine(t));
        if (st == Status.BLOCKED) {
            mid.getChildren().add(Ui.wrapped("Waiting on: " + Recommender.titles(graph.unfinishedPrerequisites(t)), "waiting-text"));
        }
        if (!doneDependents.isEmpty()) {
            mid.getChildren().add(Ui.wrapped("To undo this, first undo: " + Recommender.titles(doneDependents), "text-secondary"));
        }
        HBox.setHgrow(mid, Priority.ALWAYS);

        Button edit = new Button("Edit");
        edit.getStyleClass().add("link-btn");
        edit.setAccessibleText("Edit " + t.getTitle());
        edit.setOnAction(e -> new TaskDialog(model, edit.getScene().getWindow(), t).show());
        Button delete = new Button("Delete");
        delete.getStyleClass().addAll("link-btn", "danger");
        delete.setAccessibleText("Delete " + t.getTitle());
        delete.setOnAction(e -> confirmDelete(model, graph, t, delete));

        HBox row = t.isOverdue()
                ? new HBox(14, check, mid, Ui.chip("Overdue", "chip-overdue"), Ui.statusChip(st), edit, delete)
                : new HBox(14, check, mid, Ui.statusChip(st), edit, delete);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("task-row");
        return row;
    }

    private static void confirmDelete(AppModel model, TaskGraph graph, Task t, Node source) {
        List<Task> waiting = graph.allDependents(t);
        String text = "This cannot be undone.";
        if (!waiting.isEmpty()) {
            text += "\n\nThese tasks will no longer need it: " + Recommender.titles(waiting) + ".";
        }
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "", ButtonType.OK, ButtonType.CANCEL);
        Label body = Ui.wrapped(text);
        body.setPrefWidth(420);
        alert.getDialogPane().setContent(body);
        alert.initOwner(source.getScene().getWindow());
        alert.setTitle("Delete task");
        alert.setHeaderText("Delete \"" + t.getTitle() + "\"?");
        if (alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) model.delete(t.getId());
    }

    private static Node ring(Status st) {
        Circle c = new Circle(12.5);
        c.setStrokeWidth(2);
        StackPane p = new StackPane(c);
        switch (st) {
            case DONE:
                c.setFill(Color.web("#0071E3"));
                c.setStroke(Color.web("#0071E3"));
                p.getChildren().add(Icons.icon(Icons.CHECK, 14, "#FFFFFF"));
                break;
            case BLOCKED:
                c.setFill(Color.web("#F2F2F4"));
                c.setStroke(Color.web("#D1D1D6"));
                p.getChildren().add(Icons.icon(Icons.LOCK, 13, "#8E8E93"));
                break;
            default:
                c.setFill(Color.WHITE);
                c.setStroke(Color.web("#AEAEB2"));
        }
        return p;
    }
}
