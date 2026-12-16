package taskpilot.model;

import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A single task. Prerequisites are the ids of the tasks that must be finished first.
 *
 * <p>Immutable: a change produces a new Task, which only takes effect when AppModel
 * accepts it. That way every change is validated and saved.
 */
public final class Task {
    private final String id;
    private final String title;
    private final String description;
    private final Category category;
    private final PriorityLevel priority;
    private final LocalDate deadline;
    private final boolean done;
    private final List<String> prerequisites;

    public Task(String id, String title, String description, Category category,
                PriorityLevel priority, LocalDate deadline, boolean done,
                Collection<String> prerequisites) {
        this.id = Objects.requireNonNull(id);
        this.title = Objects.requireNonNull(title);
        this.description = description == null ? "" : description;
        this.category = Objects.requireNonNull(category);
        this.priority = Objects.requireNonNull(priority);
        this.deadline = Objects.requireNonNull(deadline);
        this.done = done;
        this.prerequisites = List.copyOf(new LinkedHashSet<>(prerequisites)); // no duplicates, read-only
    }

    /** A new, unfinished task with a generated id. */
    public Task(String title, String description, Category category,
                PriorityLevel priority, LocalDate deadline, Collection<String> prerequisites) {
        this(UUID.randomUUID().toString(), title, description, category, priority, deadline, false, prerequisites);
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public PriorityLevel getPriority() { return priority; }
    public LocalDate getDeadline() { return deadline; }
    public boolean isDone() { return done; }

    /** Read-only. */
    public List<String> getPrerequisites() { return prerequisites; }

    /** True when the task is not finished and its deadline is before {@code today}. */
    public boolean isOverdue(LocalDate today) {
        return !done && deadline.isBefore(today);
    }

    /** Same as {@link #isOverdue(LocalDate)}, using today's date. */
    public boolean isOverdue() {
        return isOverdue(LocalDate.now());
    }

    public Task withDone(boolean newDone) {
        return new Task(id, title, description, category, priority, deadline, newDone, prerequisites);
    }

    public Task withPrerequisites(Collection<String> newPrerequisites) {
        return new Task(id, title, description, category, priority, deadline, done, newPrerequisites);
    }

    public Task withDetails(String newTitle, Category newCategory, PriorityLevel newPriority, LocalDate newDeadline) {
        return new Task(id, newTitle, description, newCategory, newPriority, newDeadline, done, prerequisites);
    }
}
