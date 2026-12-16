package taskpilot.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import taskpilot.AppModel;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** The app window: sidebar on the left, the current screen on the right. */
public final class MainView extends HBox {

    private enum Screen {
        UP("Up Next", "Your best next step, based on dependencies, priority, and deadline.", Icons.NAVIGATE),
        ALL("All Tasks", "Everything in one place: ready, blocked, and completed.", Icons.CHECKLIST),
        DEP("Dependencies", "See what has to happen before what.", Icons.LINKS),
        SEQ("Suggested Sequence", "A valid order that respects every prerequisite.", Icons.SEQUENCE);

        final String title;
        final String subtitle;
        final String icon;

        Screen(String title, String subtitle, String icon) {
            this.title = title;
            this.subtitle = subtitle;
            this.icon = icon;
        }
    }

    private static final DateTimeFormatter TODAY = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH);

    private final AppModel model;
    private final AllTasksView allTasks = new AllTasksView();
    private final VBox page = new VBox(28);
    private final Map<Screen, Button> navButtons = new EnumMap<>(Screen.class);
    private Screen screen = Screen.UP;

    public MainView(AppModel model) {
        this.model = model;
        getStyleClass().add("app-root");

        VBox sidebar = buildSidebar();

        page.setMaxWidth(1040);
        VBox host = new VBox(page);
        host.setAlignment(Pos.TOP_CENTER);
        host.setPadding(new Insets(40, 56, 64, 56));
        host.getStyleClass().add("content-host");

        ScrollPane scroll = new ScrollPane(host);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("content-scroll");
        HBox.setHgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(sidebar, scroll);
        model.addListener(this::render);
        model.addListener(() -> model.saveError().ifPresent(error -> warn("Not saved", error)));
        render();
    }

    /** Tells the user about anything that was wrong with the save file. Call once the window is shown. */
    public void showLoadWarnings() {
        if (!model.loadWarnings().isEmpty()) {
            warn("Problems in your saved tasks", String.join("\n", model.loadWarnings()));
        }
    }

    private void warn(String heading, String text) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        if (getScene() != null) alert.initOwner(getScene().getWindow());
        alert.setTitle("TaskPilot");
        alert.setHeaderText(heading);
        Label body = Ui.wrapped(text);
        body.setPrefWidth(480);
        alert.getDialogPane().setContent(body);
        alert.show();
    }

    // ---- sidebar -----------------------------------------------------------

    private VBox buildSidebar() {
        StackPane mark = new StackPane(Icons.icon(Icons.NAVIGATE, 18, "#FFFFFF"));
        mark.getStyleClass().add("brand-mark");
        HBox brand = new HBox(10, mark, Ui.label("TaskPilot", "brand-name"));
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(0, 10, 0, 10));

        VBox nav = new VBox(4);
        for (Screen s : Screen.values()) {
            Button b = new Button(s == Screen.SEQ ? "Sequence" : s.title);
            b.getStyleClass().add("nav-button");
            b.setGraphic(Icons.icon(s.icon, 20));
            b.setMaxWidth(Double.MAX_VALUE);
            b.setOnAction(e -> {
                screen = s;
                render();
            });
            navButtons.put(s, b);
            nav.getChildren().add(b);
        }

        VBox note = Ui.vbox(4,
                Ui.label("Saved on this device", "note-title"),
                Ui.wrapped("Your tasks and dependencies stay local. Nothing is uploaded.", "text-secondary-small"));
        note.getStyleClass().add("sidebar-note");

        VBox sidebar = Ui.vbox(28, brand, nav, Ui.vSpacer(), note);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(248);
        sidebar.setMinWidth(248);
        sidebar.setMaxWidth(248);
        return sidebar;
    }

    // ---- content -----------------------------------------------------------

    private Node header() {
        Button newTask = new Button("New Task");
        newTask.getStyleClass().add("btn-primary");
        newTask.setGraphic(Icons.icon(Icons.PLUS, 16, "#FFFFFF"));
        newTask.setOnAction(e -> new TaskDialog(model, getScene().getWindow()).show());

        VBox titles = Ui.vbox(6,
                Ui.label(TODAY.format(LocalDate.now()), "eyebrow"),
                Ui.label(screen.title, "page-title"),
                Ui.label(screen.subtitle, "page-subtitle"));
        HBox header = new HBox(titles, Ui.hSpacer(), newTask);
        header.setAlignment(Pos.BOTTOM_LEFT);
        return header;
    }

    private void render() {
        navButtons.forEach((s, b) -> {
            b.getStyleClass().remove("active");
            if (s == screen) b.getStyleClass().add("active");
        });

        Node body;
        switch (screen) {
            case ALL: body = allTasks.build(model); break;
            case DEP: body = DependenciesView.build(model); break;
            case SEQ: body = SequenceView.build(model); break;
            default: body = UpNextView.build(model);
        }
        page.getChildren().setAll(header(), body);
    }
}
