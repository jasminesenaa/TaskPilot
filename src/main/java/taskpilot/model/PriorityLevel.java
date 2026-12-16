package taskpilot.model;

/** Task priority. A higher rank means the task matters more. */
public enum PriorityLevel {
    LOW(1, "Low", "#5C5C61"),
    MEDIUM(2, "Medium", "#9A5B00"),
    HIGH(3, "High", "#C7261B");

    private final int rank;
    private final String label;
    private final String color;

    PriorityLevel(int rank, String label, String color) {
        this.rank = rank;
        this.label = label;
        this.color = color;
    }

    public int getRank() { return rank; }
    public String getLabel() { return label; }
    public String getColor() { return color; }
}
