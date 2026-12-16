package taskpilot;

import taskpilot.logic.TaskGraph;
import taskpilot.model.Task;
import taskpilot.storage.TaskStore;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Holds the task list (an ArrayList) and is the only place it can change.
 * Every change is validated, saved, and then announced to the UI.
 *
 * <p>Rules that always hold: no circular dependencies, and a completed task
 * never has an unfinished prerequisite.
 */
public final class AppModel {

    private final TaskStore store;
    private final List<Task> tasks;
    private final Set<String> skipped = new HashSet<>();
    private final List<Runnable> listeners = new ArrayList<>();
    private final List<String> loadWarnings;
    private String saveError;

    public AppModel(TaskStore store) {
        this.store = store;
        TaskStore.LoadResult result = store.load();
        this.tasks = new ArrayList<>(result.tasks());
        this.loadWarnings = result.warnings();
    }

    public List<Task> tasks() { return Collections.unmodifiableList(tasks); }

    /** Read-only. Use {@link #skip} to change it. */
    public Set<String> skipped() { return Collections.unmodifiableSet(skipped); }

    /** Problems found while loading the save file. */
    public List<String> loadWarnings() { return loadWarnings; }

    /** Why the latest save failed, or empty if it worked. */
    public Optional<String> saveError() { return Optional.ofNullable(saveError); }

    /** A fresh graph for the current tasks. Cheap, and always up to date. */
    public TaskGraph graph() { return new TaskGraph(tasks); }

    public void addListener(Runnable listener) { listeners.add(listener); }

    /**
     * Adds a task. {@code unlocks} are existing tasks that must now wait for this one.
     *
     * @throws IllegalArgumentException if the change would break a rule
     */
    public void add(Task task, Collection<String> unlocks) {
        if (indexOf(task.getId()) >= 0) throw new IllegalArgumentException("That task already exists.");
        List<Task> next = new ArrayList<>(tasks);
        next.add(task);
        commit(link(next, task.getId(), unlocks));
    }

    /**
     * Replaces the task that has the same id. {@code unlocks} is the full set of
     * tasks that must wait for it after the edit.
     *
     * @throws IllegalArgumentException if the change would break a rule
     */
    public void update(Task edited, Collection<String> unlocks) {
        int i = indexOf(edited.getId());
        if (i < 0) throw new IllegalArgumentException("That task no longer exists.");
        List<Task> next = new ArrayList<>(tasks);
        next.set(i, edited.withDone(tasks.get(i).isDone())); // editing never completes a task
        commit(link(next, edited.getId(), unlocks));
    }

    /** Removes a task, and removes it from every other task's prerequisites. */
    public void delete(String id) {
        int i = indexOf(id);
        if (i < 0) return;
        List<Task> next = new ArrayList<>(tasks);
        next.remove(i);
        for (int j = 0; j < next.size(); j++) {
            Task t = next.get(j);
            if (!t.getPrerequisites().contains(id)) continue;
            List<String> prerequisites = new ArrayList<>(t.getPrerequisites());
            prerequisites.remove(id);
            next.set(j, t.withPrerequisites(prerequisites));
        }
        skipped.remove(id);
        commit(next);
    }

    /**
     * Marks a task done, or undoes it. A blocked task cannot be completed, and a task
     * cannot be undone while a completed task depends on it.
     *
     * @return false if the change was not allowed
     */
    public boolean toggleDone(String id) {
        int i = indexOf(id);
        if (i < 0) return false;
        TaskGraph graph = graph();
        Task task = tasks.get(i);
        boolean allowed = task.isDone() ? graph.completedDependents(task).isEmpty() : graph.isReady(task);
        if (!allowed) return false;
        List<Task> next = new ArrayList<>(tasks);
        next.set(i, task.withDone(!task.isDone()));
        skipped.remove(id);
        commit(next);
        return true;
    }

    public void skip(String id) {
        if (indexOf(id) < 0) return;
        skipped.add(id);
        announce();
    }

    private int indexOf(String id) {
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId().equals(id)) return i;
        }
        return -1;
    }

    /** Makes exactly the tasks in {@code unlocks} depend on {@code id}. */
    private static List<Task> link(List<Task> list, String id, Collection<String> unlocks) {
        for (int i = 0; i < list.size(); i++) {
            Task t = list.get(i);
            if (t.getId().equals(id)) continue;
            List<String> prerequisites = new ArrayList<>(t.getPrerequisites());
            boolean wanted = unlocks.contains(t.getId());
            if (wanted == prerequisites.contains(id)) continue;
            if (wanted) prerequisites.add(id);
            else prerequisites.remove(id);
            list.set(i, t.withPrerequisites(prerequisites));
        }
        return list;
    }

    /** Validates the new list, then adopts, saves and announces it. Nothing changes if invalid. */
    private void commit(List<Task> next) {
        TaskGraph graph = new TaskGraph(next);
        if (!TaskGraph.findCycle(graph.prerequisiteMap()).isEmpty()) {
            throw new IllegalArgumentException("That would create a circular dependency.");
        }
        for (Task t : next) {
            if (t.isDone() && !graph.unfinishedPrerequisites(t).isEmpty()) {
                throw new IllegalArgumentException("\"" + t.getTitle()
                        + "\" is completed, so it cannot wait on an unfinished task.");
            }
        }
        tasks.clear();
        tasks.addAll(next);
        saveError = store.save(tasks).orElse(null);
        announce();
    }

    private void announce() {
        for (Runnable r : new ArrayList<>(listeners)) r.run();
    }
}
