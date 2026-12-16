package taskpilot.logic;

import taskpilot.ds.BinaryHeap;
import taskpilot.ds.MergeSort;
import taskpilot.ds.PriorityQueueADT;
import taskpilot.model.Status;
import taskpilot.model.Task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Dependency graph for a list of tasks (V = tasks, E = prerequisite links).
 *
 * <p>Edges are stored as an adjacency list: prerequisite id -> tasks that need it.
 * Everything here follows the complexity table in the proposal:
 * traversal and topological sorting are O(V + E), each heap operation is O(log V).
 */
public final class TaskGraph {

    /** Ranking rule: higher priority first, then earlier deadline, then title. */
    public static final Comparator<Task> RANK = Comparator
            .comparingInt((Task t) -> t.getPriority().getRank()).reversed()
            .thenComparing(Task::getDeadline)
            .thenComparing(Task::getTitle, String.CASE_INSENSITIVE_ORDER);

    private final Map<String, Task> byId = new LinkedHashMap<>();
    private final Map<String, List<Task>> dependents = new HashMap<>();
    private final Map<String, Integer> levels = new HashMap<>();

    public TaskGraph(List<Task> tasks) {
        for (Task t : tasks) byId.put(t.getId(), t);
        for (Task t : tasks) {
            for (String prereqId : t.getPrerequisites()) {
                if (byId.containsKey(prereqId)) {
                    dependents.computeIfAbsent(prereqId, k -> new ArrayList<>()).add(t);
                }
            }
        }
    }

    public Task get(String id) { return byId.get(id); }

    public List<Task> allTasks() { return new ArrayList<>(byId.values()); }

    // ---- status ----------------------------------------------------------

    /** Prerequisites of {@code t} that are not finished yet. */
    public List<Task> unfinishedPrerequisites(Task t) {
        List<Task> out = new ArrayList<>();
        for (String id : t.getPrerequisites()) {
            Task p = byId.get(id);
            if (p != null && !p.isDone()) out.add(p);
        }
        return out;
    }

    /** Tasks that still wait on {@code t}. */
    public List<Task> unfinishedDependents(Task t) {
        List<Task> out = new ArrayList<>();
        for (Task d : dependents.getOrDefault(t.getId(), List.of())) {
            if (!d.isDone()) out.add(d);
        }
        return out;
    }

    /** Completed tasks that depend on {@code t}. While any exist, {@code t} cannot be undone. */
    public List<Task> completedDependents(Task t) {
        List<Task> out = new ArrayList<>();
        for (Task d : dependents.getOrDefault(t.getId(), List.of())) {
            if (d.isDone()) out.add(d);
        }
        return out;
    }

    /** Every task that lists {@code t} as a prerequisite. */
    public List<Task> allDependents(Task t) {
        return new ArrayList<>(dependents.getOrDefault(t.getId(), List.of()));
    }

    public boolean isReady(Task t) {
        return !t.isDone() && unfinishedPrerequisites(t).isEmpty();
    }

    public Status statusOf(Task t) {
        if (t.isDone()) return Status.DONE;
        return isReady(t) ? Status.READY : Status.BLOCKED;
    }

    // ---- ranking ---------------------------------------------------------

    /** Ready tasks, best first. Uses our binary heap: O(V log V + E). */
    public List<Task> readyTasks() {
        PriorityQueueADT<Task> queue = new BinaryHeap<>(RANK);
        for (Task t : byId.values()) {
            if (isReady(t)) queue.add(t);
        }
        List<Task> out = new ArrayList<>();
        while (!queue.isEmpty()) out.add(queue.poll());
        return out;
    }

    public List<Task> blockedTasks() {
        List<Task> out = new ArrayList<>();
        for (Task t : byId.values()) {
            if (statusOf(t) == Status.BLOCKED) out.add(t);
        }
        MergeSort.sort(out, RANK);
        return out;
    }

    /** Unfinished tasks past their deadline, best-ranked first. */
    public List<Task> overdueTasks() {
        List<Task> out = new ArrayList<>();
        for (Task t : byId.values()) {
            if (t.isOverdue()) out.add(t);
        }
        MergeSort.sort(out, RANK);
        return out;
    }

    public List<Task> doneTasks() {
        List<Task> out = new ArrayList<>();
        for (Task t : byId.values()) {
            if (t.isDone()) out.add(t);
        }
        return out;
    }

    public int unfinishedCount() {
        int n = 0;
        for (Task t : byId.values()) if (!t.isDone()) n++;
        return n;
    }

    // ---- topological order -----------------------------------------------

    /**
     * A valid order for every unfinished task (Kahn's algorithm with a binary heap).
     * A task only appears after everything it needs; among the tasks that are ready
     * at each step the best-ranked one goes first. O((V + E) + V log V).
     * If a cycle exists, the tasks inside it are left out.
     */
    public List<Task> suggestedSequence() {
        Map<String, Integer> waitingOn = new HashMap<>();
        PriorityQueueADT<Task> queue = new BinaryHeap<>(RANK);

        for (Task t : byId.values()) {
            if (t.isDone()) continue;
            int n = unfinishedPrerequisites(t).size();
            waitingOn.put(t.getId(), n);
            if (n == 0) queue.add(t);
        }

        List<Task> order = new ArrayList<>();
        while (!queue.isEmpty()) {
            Task next = queue.poll();
            order.add(next);
            for (Task d : dependents.getOrDefault(next.getId(), List.of())) {
                if (d.isDone()) continue;
                int left = waitingOn.merge(d.getId(), -1, Integer::sum);
                if (left == 0) queue.add(d);
            }
        }
        return order;
    }

    /** Column used by the dependency view: 0 for tasks with no prerequisites, else 1 + deepest prerequisite. */
    public int level(Task t) {
        return level(t, new HashSet<>());
    }

    private int level(Task t, Set<String> visiting) {
        Integer cached = levels.get(t.getId());
        if (cached != null) return cached;
        if (!visiting.add(t.getId())) return 0; // cycle guard
        int best = -1;
        for (String id : t.getPrerequisites()) {
            Task p = byId.get(id);
            if (p != null) best = Math.max(best, level(p, visiting));
        }
        visiting.remove(t.getId());
        levels.put(t.getId(), best + 1);
        return best + 1;
    }

    // ---- cycle detection ---------------------------------------------------

    /**
     * Depth-first search for a circular dependency in a "task id -> prerequisite ids" map.
     * O(V + E). Returns the ids along the loop, with the first id repeated at the end
     * (so [A, B, C, A] reads "A needs B, B needs C, C needs A"), or an empty list if none.
     */
    public static List<String> findCycle(Map<String, List<String>> prerequisites) {
        Map<String, Integer> state = new HashMap<>(); // 1 = on the current path, 2 = finished
        List<String> path = new ArrayList<>();
        for (String start : prerequisites.keySet()) {
            if (!state.containsKey(start)) {
                List<String> cycle = dfs(start, prerequisites, state, path);
                if (!cycle.isEmpty()) return cycle;
            }
        }
        return List.of();
    }

    private static List<String> dfs(String node, Map<String, List<String>> graph,
                                    Map<String, Integer> state, List<String> path) {
        state.put(node, 1);
        path.add(node);
        for (String next : graph.getOrDefault(node, List.of())) {
            Integer s = state.get(next);
            if (s != null && s == 1) {
                List<String> cycle = new ArrayList<>(path.subList(path.indexOf(next), path.size()));
                cycle.add(next);
                return cycle;
            }
            if (s == null) {
                List<String> cycle = dfs(next, graph, state, path);
                if (!cycle.isEmpty()) return cycle;
            }
        }
        path.remove(path.size() - 1);
        state.put(node, 2);
        return List.of();
    }

    /** Current "task id -> prerequisite ids" map, ready to be extended with a candidate task. */
    public Map<String, List<String>> prerequisiteMap() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        for (Task t : byId.values()) map.put(t.getId(), new ArrayList<>(t.getPrerequisites()));
        return map;
    }
}
