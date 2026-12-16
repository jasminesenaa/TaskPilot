package taskpilot.model;

/** Where a task stands right now. */
public enum Status {
    READY("Ready"),
    BLOCKED("Blocked"),
    DONE("Completed");

    private final String label;

    Status(String label) { this.label = label; }

    public String getLabel() { return label; }
}
