package taskpilot.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import taskpilot.AppModel;
import taskpilot.ds.MergeSort;
import taskpilot.logic.Recommender;
import taskpilot.logic.TaskGraph;
import taskpilot.model.Task;

import java.util.ArrayList;
import java.util.List;

/** "Dependencies": tasks grouped into columns, so it is clear what unlocks what. */
final class DependenciesView {
    private static final String[] COLUMN_NAMES = {"Start here", "Then", "After that", "Later", "Finally", "Last"};

    private DependenciesView() { }

    static Node build(AppModel model) {
        TaskGraph graph = model.graph();
        List<Task> all = graph.allTasks();

        int maxLevel = 0;
        for (Task t : all) maxLevel = Math.max(maxLevel, graph.level(t));

        HBox columns = new HBox(16);
        columns.setAlignment(Pos.TOP_LEFT);
        for (int level = 0; level <= maxLevel; level++) {
            List<Task> inLevel = new ArrayList<>();
            for (Task t : all) if (graph.level(t) == level) inLevel.add(t);
            MergeSort.sort(inLevel, TaskGraph.RANK);

            String name = level < COLUMN_NAMES.length ? COLUMN_NAMES[level] : "Step " + (level + 1);
            HBox header = Ui.hbox(8, Ui.label(name.toUpperCase(), "column-title"), Ui.hSpacer(),
                    Ui.label(String.valueOf(inLevel.size()), "column-title"));
            VBox column = Ui.vbox(12, header);
            column.getStyleClass().add("dep-column");
            for (Task t : inLevel) column.getChildren().add(card(graph, t));

            HBox.setHgrow(column, Priority.ALWAYS);
            column.setPrefWidth(10);
            column.setMaxWidth(Double.MAX_VALUE);
            columns.getChildren().add(column);
        }

        Label intro = Ui.wrapped("Tasks in the first column can start right away. Each later column unlocks once the tasks it needs are finished.",
                "text-body");
        intro.setMaxWidth(640);
        return Ui.vbox(20, intro, columns);
    }

    private static Node card(TaskGraph graph, Task t) {
        VBox card = Ui.vbox(10, Ui.wrapped(t.getTitle(), "task-title"),
                Ui.hbox(10, Ui.statusChip(graph.statusOf(t)),
                        Ui.hbox(6, Ui.dot(t.getCategory().getColor()), Ui.label(t.getCategory().getLabel(), "text-secondary"))));
        card.getStyleClass().add("dep-card");
        List<Task> needs = new ArrayList<>();
        for (String id : t.getPrerequisites()) {
            Task p = graph.get(id);
            if (p != null) needs.add(p);
        }
        if (!needs.isEmpty()) {
            card.getChildren().add(Ui.divider());
            card.getChildren().add(Ui.wrapped("Needs: " + Recommender.titles(needs), "text-secondary-small"));
        }
        return card;
    }
}
