package taskpilot.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import taskpilot.model.Status;
import taskpilot.logic.Recommender;
import taskpilot.model.Task;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Small layout helpers shared by the screens. */
final class Ui {
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH);

    private Ui() { }

    static String shortDate(LocalDate d) { return SHORT_DATE.format(d); }

    static Label label(String text, String... styleClasses) {
        Label l = new Label(text);
        l.getStyleClass().addAll(styleClasses);
        return l;
    }

    static Label wrapped(String text, String... styleClasses) {
        Label l = label(text, styleClasses);
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        return l;
    }

    static HBox hbox(double spacing, Node... children) {
        HBox box = new HBox(spacing, children);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    static VBox vbox(double spacing, Node... children) {
        return new VBox(spacing, children);
    }

    static Region hSpacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    static Region vSpacer() {
        Region r = new Region();
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }

    static Region divider() {
        Region r = new Region();
        r.getStyleClass().add("divider");
        return r;
    }

    static Circle dot(String hex) {
        return new Circle(4, Color.web(hex));
    }

    static Label chip(String text, String styleClass) {
        Label l = label(text, "chip", styleClass);
        l.setMaxWidth(Region.USE_PREF_SIZE);
        return l;
    }

    static Label statusChip(Status s) {
        return chip(s.getLabel(), "chip-" + s.name().toLowerCase(Locale.ROOT));
    }

    /** Category dot, priority and due date on one line. */
    static HBox metaLine(Task t) {
        Label priority = label(t.getPriority().getLabel(), "meta-strong");
        priority.setStyle("-fx-text-fill: " + t.getPriority().getColor() + ";");
        HBox category = hbox(6, dot(t.getCategory().getColor()), label(t.getCategory().getLabel(), "text-secondary"));
        return hbox(12, category, priority, dueLabel(t));
    }

    /** The due date, in red and marked "Overdue" when the task is past its deadline. */
    static Label dueLabel(Task t) {
        if (t.isOverdue()) return label("Overdue \u00B7 " + shortDate(t.getDeadline()), "meta-overdue");
        return label(shortDate(t.getDeadline()), "text-secondary");
    }

    /** Relative due text such as "Due tomorrow", in red when the task is overdue. */
    static Label relativeDueLabel(Task t, String normalClass) {
        return t.isOverdue() ? label(Recommender.relativeDue(t.getDeadline()), "meta-overdue")
                : label(Recommender.relativeDue(t.getDeadline()), normalClass);
    }

    /** A round badge holding an icon or a number. */
    static StackPane badge(Node content, String styleClass) {
        StackPane p = new StackPane(content);
        p.getStyleClass().addAll("badge", styleClass);
        return p;
    }

    static VBox card(String... extraClasses) {
        VBox card = new VBox();
        card.getStyleClass().add("card");
        card.getStyleClass().addAll(extraClasses);
        return card;
    }
}
