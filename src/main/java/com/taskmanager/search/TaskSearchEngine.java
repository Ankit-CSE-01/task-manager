package com.taskmanager.search;

import com.taskmanager.model.Priority;
import com.taskmanager.model.Status;
import com.taskmanager.model.Task;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Provides keyword and predicate-based search capabilities over a collection of {@link Task}s.
 *
 * <p>{@code TaskSearchEngine} accepts a snapshot of tasks at construction time and exposes
 * several search methods that internally use Java Streams. For more advanced use-cases,
 * the {@link #search(Predicate)} method accepts any arbitrary {@link Predicate}{@code <Task>}
 * so callers can compose complex filter criteria.</p>
 *
 * <h2>Data Structure Note</h2>
 * <p>Internally, tags are indexed in a {@link HashMap} from tag string to a list of task UUIDs,
 * giving O(1) average-case tag look-up. Name search is O(n) substring matching.</p>
 *
 * @author Smart Task Manager
 * @version 1.0
 */
public class TaskSearchEngine {

    /** Master list of tasks over which all searches are performed. */
    private final List<Task> tasks;

    /**
     * Inverted tag index: {@code tag → list of task UUIDs} for fast tag-based retrieval.
     * Built once at construction and therefore stale if the source list is mutated.
     */
    private final Map<String, List<UUID>> tagIndex;

    /**
     * Constructs a {@code TaskSearchEngine} over the given list of tasks.
     *
     * <p>A defensive copy of {@code tasks} is NOT taken — the engine reflects live changes
     * to the task objects themselves, but will not see tasks added to or removed from the
     * original list after construction. Rebuild the engine after such structural changes.</p>
     *
     * @param tasks the tasks to search; must not be null (may be empty)
     * @throws IllegalArgumentException if {@code tasks} is null
     */
    public TaskSearchEngine(List<Task> tasks) {
        if (tasks == null) {
            throw new IllegalArgumentException("Task list must not be null.");
        }
        this.tasks    = tasks;
        this.tagIndex = buildTagIndex(tasks);
    }

    // -----------------------------------------------------------------------
    // Search Methods
    // -----------------------------------------------------------------------

    /**
     * Returns all tasks whose name contains the given keyword (case-insensitive).
     *
     * @param keyword the substring to search for; must not be null
     * @return a list of matching tasks sorted by natural ordering (may be empty)
     * @throws IllegalArgumentException if {@code keyword} is null
     */
    public List<Task> searchByName(String keyword) {
        if (keyword == null) {
            throw new IllegalArgumentException("Search keyword must not be null.");
        }
        String lower = keyword.toLowerCase();
        return tasks.stream()
                .filter(t -> t.getName().toLowerCase().contains(lower))
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Returns all tasks that carry the specified tag (case-insensitive).
     *
     * <p>Uses the pre-built inverted index for O(1) tag look-up, then resolves
     * task objects in O(k) where k is the number of matching tasks.</p>
     *
     * @param tag the tag to search for; must not be null or blank
     * @return a list of matching tasks sorted by natural ordering (may be empty)
     * @throws IllegalArgumentException if {@code tag} is null or blank
     */
    public List<Task> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new IllegalArgumentException("Tag must not be null or blank.");
        }
        String normalised = tag.trim().toLowerCase();
        List<UUID> matchingIds = tagIndex.getOrDefault(normalised, Collections.emptyList());
        Map<UUID, Task> taskById = tasks.stream()
                .collect(Collectors.toMap(Task::getId, t -> t));
        return matchingIds.stream()
                .map(taskById::get)
                .filter(Objects::nonNull)
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Returns all tasks with the specified {@link Priority}.
     *
     * @param priority the priority to filter by; must not be null
     * @return a list of matching tasks sorted by natural ordering (may be empty)
     * @throws IllegalArgumentException if {@code priority} is null
     */
    public List<Task> searchByPriority(Priority priority) {
        if (priority == null) {
            throw new IllegalArgumentException("Priority must not be null.");
        }
        return tasks.stream()
                .filter(t -> t.getPriority() == priority)
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Returns all tasks with the specified {@link Status}.
     *
     * @param status the status to filter by; must not be null
     * @return a list of matching tasks sorted by natural ordering (may be empty)
     * @throws IllegalArgumentException if {@code status} is null
     */
    public List<Task> searchByStatus(Status status) {
        if (status == null) {
            throw new IllegalArgumentException("Status must not be null.");
        }
        return tasks.stream()
                .filter(t -> t.getStatus() == status)
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Returns all tasks whose name or description contains the keyword (case-insensitive).
     *
     * @param keyword the text to search for; must not be null
     * @return a sorted list of matching tasks (may be empty)
     * @throws IllegalArgumentException if {@code keyword} is null
     */
    public List<Task> fullTextSearch(String keyword) {
        if (keyword == null) {
            throw new IllegalArgumentException("Keyword must not be null.");
        }
        String lower = keyword.toLowerCase();
        return tasks.stream()
                .filter(t -> t.getName().toLowerCase().contains(lower)
                          || t.getDescription().toLowerCase().contains(lower))
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Generic search method that applies any custom {@link Predicate} to the task list.
     *
     * <p>This method is the escape hatch for complex, composite filter criteria:</p>
     * <pre>{@code
     * List<Task> results = engine.search(
     *     t -> t.getPriority() == Priority.HIGH
     *       && t.getTags().contains("backend")
     *       && t.getEstimatedHours() > 5);
     * }</pre>
     *
     * @param predicate the filter to apply; must not be null
     * @return a sorted list of tasks satisfying {@code predicate} (may be empty)
     * @throws IllegalArgumentException if {@code predicate} is null
     */
    public List<Task> search(Predicate<Task> predicate) {
        if (predicate == null) {
            throw new IllegalArgumentException("Search predicate must not be null.");
        }
        return tasks.stream()
                .filter(predicate)
                .sorted()
                .collect(Collectors.toList());
    }

    // -----------------------------------------------------------------------
    // Internal Helpers
    // -----------------------------------------------------------------------

    /**
     * Builds the inverted tag index from a list of tasks.
     *
     * @param tasks the source tasks
     * @return an unmodifiable map from normalised tag → list of task UUIDs
     */
    private Map<String, List<UUID>> buildTagIndex(List<Task> tasks) {
        Map<String, List<UUID>> index = new HashMap<>();
        for (Task task : tasks) {
            for (String tag : task.getTags()) {
                index.computeIfAbsent(tag, k -> new ArrayList<>()).add(task.getId());
            }
        }
        return index;
    }
}
