package taskpilot.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import taskpilot.AppModel;
import taskpilot.logic.TaskGraph;
import taskpilot.model.Category;
import taskpilot.model.PriorityLevel;
import taskpilot.model.Task;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The sheet for adding or editing a task. Every change re-runs cycle detection: if the chosen
 * links would make tasks wait on each other in a loop, a warning is shown and saving is disabled.
 */
final class TaskDialog {
    private static final String NEW_ID = "__new__";

    private final AppModel model;
    private final TaskGraph graph;
    private final Task editing; // null when adding a new task
    private final String id;     // id of the task in the cycle check
    private final Stage stage = new Stage(StageStyle.TRANSPARENT);

    private final TextField title = new TextField();
    private final ToggleGroup categoryGroup = new ToggleGroup();
    private final ToggleGroup priorityGroup = new ToggleGroup();
    private final DatePicker deadline = new DatePicker(LocalDate.now().plusDays(7));
    private final Map<String, ToggleButton> needs = new LinkedHashMap<>();
    private final Map<String, ToggleButton> unlocks = new LinkedHashMap<>();

    private final HBox warning = new HBox(12);
    private final Label warningText = Ui.wrapped("", "warning-text");
    private final Button submit = new Button();
    private final Label errorText = Ui.wrapped("", "warning-text");

    /** Sheet for a new task. */
    TaskDialog(AppModel model, Window owner) {
        this(model, owner, null);
    }

    /** Sheet for editing {@code editing}, or for a new task when it is null. */
    TaskDialog(AppModel model, Window owner, Task editing) {
        this.model = model;
        this.editing = editing;
        this.id = editing == null ? NEW_ID : editing.getId();
        this.graph = model.graph();

        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);

        StackPane root = new StackPane(buildSheet());
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: transparent;");
        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        scene.getStylesheets().add(TaskDialog.class.getResource("/taskpilot/style.css").toExternalForm());
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) stage.close();
        });
        stage.setScene(scene);
        refresh();
    }

    void show() {
        stage.show();
        title.requestFocus();
    }

    private Node buildSheet() {
        // header
        Button close = new Button();
        close.getStyleClass().add("icon-btn");
        close.setGraphic(Icons.icon(Icons.CLOSE, 16));
        close.setAccessibleText("Close");
        close.setOnAction(e -> stage.close());
        HBox header = new HBox(Ui.label(editing == null ? "New Task" : "Edit Task", "sheet-title"), Ui.hSpacer(), close);
        header.setAlignment(Pos.CENTER_LEFT);

        // title
        title.setPromptText("What needs to be done?");
        if (editing != null) title.setText(editing.getTitle());
        title.getStyleClass().addAll("field", "field-large");
        title.textProperty().addListener((o, a, b) -> refresh());

        // category + priority
        FlowPane categories = chips();
        for (Category c : Category.values()) {
            ToggleButton b = chip(c.getLabel(), categoryGroup);
            b.setUserData(c);
            b.setSelected(c == (editing == null ? Category.SCHOOL : editing.getCategory()));
            categories.getChildren().add(b);
        }
        FlowPane priorities = chips();
        for (PriorityLevel p : new PriorityLevel[]{PriorityLevel.HIGH, PriorityLevel.MEDIUM, PriorityLevel.LOW}) {
            ToggleButton b = chip(p.getLabel(), priorityGroup);
            b.setUserData(p);
            b.setSelected(p == (editing == null ? PriorityLevel.MEDIUM : editing.getPriority()));
            priorities.getChildren().add(b);
        }
        deadline.getStyleClass().add("date-field");
        deadline.setEditable(false);
        if (editing != null) deadline.setValue(editing.getDeadline());

        VBox priorityBox = field("Priority", priorities);
        VBox dateBox = field("Deadline", deadline);
        HBox row = new HBox(24, priorityBox, dateBox);
        row.setAlignment(Pos.TOP_LEFT);

        // links
        FlowPane needsPane = chips();
        FlowPane unlocksPane = chips();
        for (Task t : graph.allTasks()) {
            if (t.getId().equals(id)) continue;
            boolean isNeeded = editing != null && editing.getPrerequisites().contains(t.getId());
            boolean isUnlocked = editing != null && t.getPrerequisites().contains(id);
            // Finished tasks are listed only if they are already linked, or can validly be linked.
            if (!t.isDone() || isNeeded || editing != null) addLink(needs, needsPane, t, isNeeded);
            if (!t.isDone() || isUnlocked) addLink(unlocks, unlocksPane, t, isUnlocked);
        }
        if (needs.isEmpty()) needsPane.getChildren().add(Ui.label("No tasks to choose.", "text-secondary"));
        if (unlocks.isEmpty()) unlocksPane.getChildren().add(Ui.label("No tasks to choose.", "text-secondary"));

        // warning
        Node warnIcon = Icons.icon(Icons.WARNING, 20, "#8F0E1B");
        VBox warnBody = Ui.vbox(4, Ui.label("Circular dependency", "warning-title"), warningText);
        HBox.setHgrow(warnBody, javafx.scene.layout.Priority.ALWAYS);
        warning.getChildren().addAll(warnIcon, warnBody);
        warning.setAlignment(Pos.TOP_LEFT);
        warning.getStyleClass().add("warning-box");

        VBox form = Ui.vbox(20,
                field("Title", title),
                field("Category", categories),
                row,
                field("Needs these first", needsPane),
                field("Other tasks that need this one", unlocksPane));
        ScrollPane scroll = new ScrollPane(form);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMaxHeight(460);
        scroll.getStyleClass().add("sheet-scroll");

        errorText.setVisible(false);
        errorText.setManaged(false);

        // footer
        Button cancel = new Button("Cancel");
        cancel.getStyleClass().add("btn-soft");
        cancel.setOnAction(e -> stage.close());
        submit.setText(editing == null ? "Add Task" : "Save Changes");
        submit.getStyleClass().add("btn-primary");
        submit.setOnAction(e -> save());
        submit.setDefaultButton(true);
        HBox footer = new HBox(10, Ui.hSpacer(), cancel, submit);
        footer.setAlignment(Pos.CENTER_LEFT);

        VBox sheet = Ui.vbox(20, header, scroll, warning, errorText, footer);
        sheet.getStyleClass().add("sheet");
        sheet.setPrefWidth(580);
        sheet.setMaxWidth(580);
        return sheet;
    }

    // ---- behavior ----------------------------------------------------------

    private void addLink(Map<String, ToggleButton> buttons, FlowPane pane, Task t, boolean selected) {
        ToggleButton b = new ToggleButton(t.getTitle());
        b.getStyleClass().add("chip-toggle-square");
        b.setSelected(selected);
        b.selectedProperty().addListener((o, a, v) -> refresh());
        buttons.put(t.getId(), b);
        pane.getChildren().add(b);
    }

    private void refresh() {
        showError(null);
        Map<String, List<String>> map = graph.prerequisiteMap();
        map.values().forEach(list -> list.remove(id)); // "unlocks" is chosen again below
        map.put(id, selectedIds(needs));
        for (String other : selectedIds(unlocks)) {
            List<String> list = map.get(other);
            if (list != null) list.add(id);
        }
        List<String> cycle = TaskGraph.findCycle(map);
        boolean hasCycle = !cycle.isEmpty();

        warning.setVisible(hasCycle);
        warning.setManaged(hasCycle);
        if (hasCycle) {
            warningText.setText(cycle.stream().map(this::nameOf).collect(Collectors.joining(" needs "))
                    + ". Tasks can't wait on each other in a loop, so no valid order exists. Remove one link to continue.");
        }
        submit.setDisable(title.getText().trim().isEmpty() || hasCycle);
    }

    private void showError(String message) {
        errorText.setText(message == null ? "" : message);
        errorText.setVisible(message != null);
        errorText.setManaged(message != null);
    }

    private String nameOf(String taskId) {
        if (id.equals(taskId)) {
            String t = title.getText().trim();
            return t.isEmpty() ? "This new task" : t;
        }
        Task t = graph.get(taskId);
        return t == null ? taskId : t.getTitle();
    }

    private void save() {
        if (submit.isDisabled()) return;
        Category category = (Category) categoryGroup.getSelectedToggle().getUserData();
        PriorityLevel priority = (PriorityLevel) priorityGroup.getSelectedToggle().getUserData();
        LocalDate due = deadline.getValue() == null ? LocalDate.now().plusDays(7) : deadline.getValue();
        String name = title.getText().trim();

        try {
            if (editing == null) {
                model.add(new Task(name, "", category, priority, due, selectedIds(needs)), selectedIds(unlocks));
            } else {
                Task edited = editing.withDetails(name, category, priority, due)
                        .withPrerequisites(selectedIds(needs));
                model.update(edited, selectedIds(unlocks));
            }
            stage.close();
        } catch (IllegalArgumentException rejected) {
            showError(rejected.getMessage());
        }
    }

    private static List<String> selectedIds(Map<String, ToggleButton> buttons) {
        List<String> ids = new ArrayList<>();
        buttons.forEach((id, b) -> {
            if (b.isSelected()) ids.add(id);
        });
        return ids;
    }

    // ---- small builders ------------------------------------------------------

    private static FlowPane chips() {
        FlowPane p = new FlowPane(8, 8);
        p.setPrefWrapLength(500);
        return p;
    }

    private static ToggleButton chip(String text, ToggleGroup group) {
        ToggleButton b = new ToggleButton(text);
        b.getStyleClass().add("chip-toggle");
        b.setToggleGroup(group);
        // keep exactly one option selected
        group.selectedToggleProperty().addListener((o, oldT, newT) -> {
            if (newT == null && oldT != null) oldT.setSelected(true);
        });
        return b;
    }

    private static VBox field(String label, Node content) {
        return Ui.vbox(8, Ui.label(label, "field-label"), content);
    }
}
