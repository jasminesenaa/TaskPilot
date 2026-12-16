package taskpilot.model;

/** Task categories from the proposal: Work, School, Personal, Household, Custom. */
public enum Category {
    WORK("Work", "#5E5CE6"),
    SCHOOL("School", "#0071E3"),
    PERSONAL("Personal", "#C2409B"),
    HOUSEHOLD("Household", "#2E9E6B"),
    CUSTOM("Custom", "#8E8E93");

    private final String label;
    private final String color;

    Category(String label, String color) {
        this.label = label;
        this.color = color;
    }

    public String getLabel() { return label; }
    public String getColor() { return color; }
}
