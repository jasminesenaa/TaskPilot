package taskpilot.logic;

import taskpilot.model.Task;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Rule-based "what should I do next?" with a plain-language explanation. */
public final class Recommender {

    public record Reason(String title, String text) { }

    public record Recommendation(Task task, int rank, int readyCount, List<Reason> reasons) { }

    private Recommender() { }

    /**
     * Picks the best-ranked ready task that has not been skipped.
     * If every ready task was skipped, the skip list is ignored.
     * Returns null when nothing is ready.
     */
    public static Recommendation recommend(TaskGraph graph, Set<String> skipped) {
        List<Task> ready = graph.readyTasks();
        if (ready.isEmpty()) return null;

        Task pick = ready.stream()
                .filter(t -> !skipped.contains(t.getId()))
                .findFirst()
                .orElse(ready.get(0));

        List<Reason> reasons = new ArrayList<>();

        List<Task> prereqs = new ArrayList<>();
        for (String id : pick.getPrerequisites()) {
            Task p = graph.get(id);
            if (p != null) prereqs.add(p);
        }
        reasons.add(new Reason("Ready to start", prereqs.isEmpty()
                ? "It has no prerequisites, so nothing is in the way."
                : "Everything it needed is finished: " + titles(prereqs) + "."));

        reasons.add(new Reason("Priority", pick.getPriority().getLabel() + " priority."));

        reasons.add(new Reason("Deadline",
                relativeDue(pick.getDeadline()) + " (" + pick.getDeadline() + ")."));

        List<Task> unlocked = graph.unfinishedDependents(pick);
        reasons.add(new Reason("Impact", unlocked.isEmpty()
                ? "No other task is waiting on it."
                : "Finishing it unblocks: " + titles(unlocked) + "."));

        return new Recommendation(pick, ready.indexOf(pick) + 1, ready.size(), reasons);
    }

    public static String titles(List<Task> tasks) {
        return tasks.stream().map(Task::getTitle).collect(Collectors.joining(", "));
    }

    public static String relativeDue(LocalDate due) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), due);
        if (days < 0) return "Overdue by " + (-days) + (days == -1 ? " day" : " days");
        if (days == 0) return "Due today";
        if (days == 1) return "Due tomorrow";
        return "Due in " + days + " days";
    }
}
