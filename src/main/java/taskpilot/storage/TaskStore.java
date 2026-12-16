package taskpilot.storage;

import taskpilot.logic.TaskGraph;
import taskpilot.model.Category;
import taskpilot.model.PriorityLevel;
import taskpilot.model.Task;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Local storage for tasks and their prerequisite links.
 * One task per line, tab-separated, in ~/.taskpilot/tasks.tsv.
 *
 * <p>Nothing is lost silently: if anything in the file has to be skipped or repaired,
 * the original is copied to a backup first and the problem is reported.
 */
public final class TaskStore {

    /** Loaded tasks plus any problems the user should know about. */
    public record LoadResult(List<Task> tasks, List<String> warnings) { }

    private final Path file;
    private boolean readOnly; // set when saving could destroy data we could not read or back up

    public TaskStore() {
        this(Path.of(System.getProperty("user.home"), ".taskpilot", "tasks.tsv"));
    }

    public TaskStore(Path file) {
        this.file = file;
    }

    /** Loads saved tasks, or returns sample tasks the first time the app runs. */
    public LoadResult load() {
        readOnly = false;
        if (Files.notExists(file)) return new LoadResult(sampleTasks(), List.of());

        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            readOnly = true;
            return new LoadResult(new ArrayList<>(), List.of("Could not read " + file
                    + ". Saving is turned off so the file is not overwritten. (" + e + ")"));
        }

        List<String> warnings = new ArrayList<>();
        Map<String, Task> byId = new LinkedHashMap<>();
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            try {
                Task t = parse(lines.get(i));
                if (byId.putIfAbsent(t.getId(), t) != null) {
                    warnings.add("Line " + (i + 1) + " repeats an earlier task id and was skipped.");
                }
            } catch (RuntimeException badLine) {
                warnings.add("Line " + (i + 1) + " is damaged and was skipped.");
            }
        }

        List<Task> tasks = new ArrayList<>(byId.values());
        removeMissingLinks(tasks, byId, warnings);
        breakCycles(tasks, warnings);
        reopenInconsistent(tasks, warnings);

        if (!warnings.isEmpty()) backUp(warnings);
        return new LoadResult(tasks, warnings);
    }

    /** Saves all tasks. Returns a message if it failed. */
    public Optional<String> save(List<Task> tasks) {
        if (readOnly) return Optional.of("Saving is turned off to protect the existing file: " + file);
        List<String> lines = new ArrayList<>();
        for (Task t : tasks) lines.add(format(t));
        try {
            Path folder = file.toAbsolutePath().getParent();
            Files.createDirectories(folder);
            // Write a temporary file first, so a failed write cannot damage the real one.
            Path temp = Files.createTempFile(folder, "tasks", ".tmp");
            try {
                Files.write(temp, lines, StandardCharsets.UTF_8);
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
            return Optional.empty();
        } catch (IOException e) {
            return Optional.of("Your latest change could not be saved. (" + e + ")");
        }
    }

    private void backUp(List<String> warnings) {
        Path backup = file.resolveSibling(file.getFileName() + ".backup-" + System.currentTimeMillis());
        try {
            Files.copy(file, backup);
            warnings.add("The original file was copied to " + backup);
        } catch (IOException e) {
            readOnly = true;
            warnings.add("A backup could not be made, so saving is turned off. (" + e + ")");
        }
    }

    private static void removeMissingLinks(List<Task> tasks, Map<String, Task> byId, List<String> warnings) {
        for (int i = 0; i < tasks.size(); i++) {
            Task t = tasks.get(i);
            List<String> found = new ArrayList<>();
            for (String id : t.getPrerequisites()) if (byId.containsKey(id)) found.add(id);
            if (found.size() < t.getPrerequisites().size()) {
                tasks.set(i, t.withPrerequisites(found));
                warnings.add("\"" + t.getTitle() + "\" needed a task that is missing. That link was removed.");
            }
        }
    }

    private static void breakCycles(List<Task> tasks, List<String> warnings) {
        while (true) {
            List<String> cycle = TaskGraph.findCycle(new TaskGraph(tasks).prerequisiteMap());
            if (cycle.isEmpty()) return;
            for (int i = 0; i < tasks.size(); i++) {
                Task t = tasks.get(i);
                if (!t.getId().equals(cycle.get(0))) continue;
                List<String> kept = new ArrayList<>(t.getPrerequisites());
                kept.remove(cycle.get(1));
                tasks.set(i, t.withPrerequisites(kept));
                warnings.add("A circular dependency was found. One link of \"" + t.getTitle() + "\" was removed.");
            }
        }
    }

    /** A completed task with an unfinished prerequisite is marked unfinished again. */
    private static void reopenInconsistent(List<Task> tasks, List<String> warnings) {
        boolean changed = true;
        while (changed) { // repeat, because reopening one task can affect the next
            changed = false;
            TaskGraph graph = new TaskGraph(tasks);
            for (int i = 0; i < tasks.size(); i++) {
                Task t = tasks.get(i);
                if (t.isDone() && !graph.unfinishedPrerequisites(t).isEmpty()) {
                    tasks.set(i, t.withDone(false));
                    warnings.add("\"" + t.getTitle() + "\" was marked not done, because it needs an unfinished task.");
                    changed = true;
                }
            }
        }
    }

    private static String format(Task t) {
        return String.join("\t",
                t.getId(),
                escape(t.getTitle()),
                escape(t.getDescription()),
                t.getCategory().name(),
                t.getPriority().name(),
                t.getDeadline().toString(),
                Boolean.toString(t.isDone()),
                String.join(",", t.getPrerequisites()));
    }

    private static Task parse(String line) {
        String[] f = line.split("\t", -1);
        if (f.length != 8 || f[0].isBlank() || f[1].isBlank()
                || !(f[6].equals("true") || f[6].equals("false"))) {
            throw new IllegalArgumentException("damaged line");
        }
        List<String> prerequisites = f[7].isBlank() ? List.of() : List.of(f[7].split(","));
        return new Task(f[0], unescape(f[1]), unescape(f[2]),
                Category.valueOf(f[3]), PriorityLevel.valueOf(f[4]), LocalDate.parse(f[5]),
                Boolean.parseBoolean(f[6]), prerequisites);
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n");
    }

    private static String unescape(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                out.append(n == 't' ? '\t' : n == 'n' ? '\n' : n);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** Example data so the app is not empty on first launch. Dates are relative to today. */
    public static List<Task> sampleTasks() {
        LocalDate today = LocalDate.now();
        List<Task> tasks = new ArrayList<>();
        tasks.add(sample("t1", "Research sources", Category.SCHOOL, PriorityLevel.MEDIUM, today.plusDays(1), true));
        tasks.add(sample("t2", "Draft project proposal", Category.SCHOOL, PriorityLevel.HIGH, today.plusDays(3), false, "t1"));
        tasks.add(sample("t3", "Peer review of draft", Category.SCHOOL, PriorityLevel.MEDIUM, today.plusDays(5), false, "t2"));
        tasks.add(sample("t4", "Finalize presentation slides", Category.SCHOOL, PriorityLevel.HIGH, today.plusDays(7), false, "t3"));
        tasks.add(sample("t5", "Buy repair materials", Category.HOUSEHOLD, PriorityLevel.MEDIUM, today.plusDays(2), false));
        tasks.add(sample("t6", "Fix kitchen faucet", Category.HOUSEHOLD, PriorityLevel.LOW, today.plusDays(9), false, "t5"));
        tasks.add(sample("t7", "Collect Q4 sales data", Category.WORK, PriorityLevel.HIGH, today.plusDays(1), false));
        tasks.add(sample("t8", "Write sales report", Category.WORK, PriorityLevel.HIGH, today.plusDays(6), false, "t7"));
        tasks.add(sample("t9", "Book dentist appointment", Category.PERSONAL, PriorityLevel.LOW, today.plusDays(12), false));
        return tasks;
    }

    private static Task sample(String id, String title, Category category, PriorityLevel priority,
                               LocalDate due, boolean done, String... prerequisites) {
        return new Task(id, title, "", category, priority, due, done, List.of(prerequisites));
    }
}
