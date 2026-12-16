package taskpilot.ui;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

/** Small stroke icons drawn from 24x24 SVG paths, so they stay sharp at any size. */
final class Icons {
    static final String NAVIGATE = "M12 3l7 17-7-4-7 4 7-17z";
    static final String CHECKLIST = "M4 7l1.5 1.5L8 6M4 17l1.5 1.5L8 16M11 7h9M11 17h9";
    static final String LINKS = "M3.5 6a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0M15.5 12a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0"
            + "M3.5 18a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0M8.5 6h4a3 3 0 0 1 3 3v.5M8.5 18h4a3 3 0 0 0 3-3v-.5";
    static final String SEQUENCE = "M12 4v13M7 12l5 5 5-5M5 21h14";
    static final String PLUS = "M12 5v14M5 12h14";
    static final String CHECK = "M5 12.5l4.5 4.5L19 7.5";
    static final String LOCK = "M5 11h14v9H5zM8 11V8a4 4 0 0 1 8 0v3";
    static final String SEARCH = "M18 11a7 7 0 1 0-14 0a7 7 0 1 0 14 0M20 20l-3.5-3.5";
    static final String CLOSE = "M6 6l12 12M18 6L6 18";
    static final String WARNING = "M12 3l10 18H2L12 3zM12 10v5M12 18v.5";

    private Icons() { }

    /** Icon that takes its color from CSS (class "icon"). */
    static Group icon(String path, double size) {
        return build(path, size, null);
    }

    /** Icon with a fixed color, e.g. "#FFFFFF". */
    static Group icon(String path, double size, String color) {
        return build(path, size, color);
    }

    private static Group build(String d, double size, String color) {
        SVGPath p = new SVGPath();
        p.setContent(d);
        p.getStyleClass().add("icon");
        if (color != null) p.setStyle("-fx-stroke: " + color + ";");

        // An invisible 24x24 box keeps every icon the same size and centered.
        Rectangle box = new Rectangle(24, 24, Color.TRANSPARENT);
        Group inner = new Group(box, p);
        double scale = size / 24.0;
        inner.setScaleX(scale);
        inner.setScaleY(scale);
        return new Group(inner);
    }
}
