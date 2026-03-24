package com.taskmanager.core;

import com.taskmanager.model.Priority;
import com.taskmanager.model.Status;
import com.taskmanager.model.Task;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Central service class for managing the lifecycle of {@link Task} objects.
 *
 * <p>{@code TaskManager} provides CRUD operations and status transitions backed by an
 * in-memory {@link LinkedHashMap} (preserves insertion order) and exposes several
 * filtered query helpers. All mutating operations validate arguments strictly.</p>
 *
 * <h2>Thread Safety</h2>
 * <p>This implementation is <strong>not</strong> thread-safe. In a concurrent environment
 * wrap usages with external synchronisation or replace the backing map with a
 * {@link java.util.concurrent.ConcurrentHashMap}.</p>
 *
 * @author Smart Task Manager
 * @version 1.0
 */
public class TaskManager {

    // -----------------------------------------------------------------------
    // State
    // -----------------------------------------------------------------------

    /**
     * Primary task store keyed by task UUID for O(1) lookup.
     * Uses {@code LinkedHashMap} to preserve the insertion order used in UI listings.
     */
    private final Map<UUID, Task> taskStore = new LinkedHashMap<>();

    // -----------------------------------------------------------------------
    // Create
    // -----------------------------------------------------------------------

    /**
     * Adds a new task to the manager.
     *
     * <p>The task's {@code id} must be unique — if a task with the same UUID
     * already exists an exception is thrown.</p>
     *
     * @param task the task to add; must not be null
     * @return the added task (same object reference)
     * @throws IllegalArgumentException if {@code task} is null
     * @throws IllegalStateException    if a task with the same id already exists
     */
    public Task addTask(Task task) {
        if (task == null) {
            throw new IllegalArgumentException("Task must not be null.");
        }
        if (taskStore.containsKey(task.getId())) {
            throw new IllegalStateException(
                    "A task with id=" + task.getId() + " already exists.");
        }
        taskStore.put(task.getId(), task);
        return task;
    }

    // -----------------------------------------------------------------------
    // Read
    // -----------------------------------------------------------------------

    /**
     * Retrieves a task by its unique identifier.
     *
     * @param id the UUID of the task; must not be null
     * @return an {@link Optional} containing the task if found, or empty
     * @throws IllegalArgumentException if {@code id} is null
     */
    public Optional<Task> getTask(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("Task ID must not be null.");
        }
        return Optional.ofNullable(taskStore.get(id));
    }

    /**
     * Returns all tasks sorted according to their natural ordering
     * (by priority descending, then deadline ascending).
     *
     * @return a new, sorted, mutable list of all tasks
     */
    public List<Task> getAllTasks() {
        return taskStore.values().stream()
                .sorted()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Returns all tasks that have the specified {@link Status}.
     *
     * @param status the status filter; must not be null
     * @return a sorted list of matching tasks (may be empty)
     * @throws IllegalArgumentException if {@code status} is null
     */
    public List<Task> getTasksByStatus(Status status) {
        if (status == null) {
            throw new IllegalArgumentException("Status filter must not be null.");
        }
        return taskStore.values().stream()
                .filter(t -> t.getStatus() == status)
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Returns all tasks that have the specified {@link Priority}.
     *
     * @param priority the priority filter; must not be null
     * @return a sorted list of matching tasks (may be empty)
     * @throws IllegalArgumentException if {@code priority} is null
     */
    public List<Task> getTasksByPriority(Priority priority) {
        if (priority == null) {
            throw new IllegalArgumentException("Priority filter must not be null.");
        }
        return taskStore.values().stream()
                .filter(t -> t.getPriority() == priority)
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Returns all tasks whose deadline falls before or at the specified cutoff.
     *
     * <p>Tasks with no deadline are excluded from the result.</p>
     *
     * @param cutoff the upper bound (inclusive); must not be null
     * @return a sorted list of tasks due on or before {@code cutoff}
     * @throws IllegalArgumentException if {@code cutoff} is null
     */
    public List<Task> getTasksDueBefore(LocalDateTime cutoff) {
        if (cutoff == null) {
            throw new IllegalArgumentException("Cutoff date-time must not be null.");
        }
        return taskStore.values().stream()
                .filter(t -> t.getDeadline() != null && !t.getDeadline().isAfter(cutoff))
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Returns all overdue tasks, i.e., non-completed tasks whose deadline
     * has already passed.
     *
     * @return a sorted list of overdue tasks (may be empty)
     */
    public List<Task> getOverdueTasks() {
        LocalDateTime now = LocalDateTime.now();
        return taskStore.values().stream()
                .filter(t -> t.getDeadline() != null
                          && t.getDeadline().isBefore(now)
                          && t.getStatus() != Status.COMPLETED)
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Returns the total number of tasks currently managed.
     *
     * @return non-negative task count
     */
    public int getTaskCount() {
        return taskStore.size();
    }

    // -----------------------------------------------------------------------
    // Update
    // -----------------------------------------------------------------------

    /**
     * Transitions a task's status to {@link Status#IN_PROGRESS}.
     *
     * @param id the UUID of the target task; must not be null
     * @throws NoSuchElementException if no task with the given id exists
     * @throws IllegalStateException  if the task is already completed
     */
    public void startTask(UUID id) {
        Task task = requireTask(id);
        task.setStatus(Status.IN_PROGRESS);
    }

    /**
     * Transitions a task's status to {@link Status#COMPLETED}.
     *
     * @param id the UUID of the target task; must not be null
     * @throws NoSuchElementException if no task with the given id exists
     */
    public void completeTask(UUID id) {
        Task task = requireTask(id);
        task.setStatus(Status.COMPLETED);
    }

    /**
     * Updates a task's priority.
     *
     * @param id       the UUID of the target task; must not be null
     * @param priority the new priority; must not be null
     * @throws NoSuchElementException   if no task with the given id exists
     * @throws IllegalArgumentException if {@code priority} is null
     */
    public void updatePriority(UUID id, Priority priority) {
        requireTask(id).setPriority(priority);
    }

    /**
     * Updates a task's deadline.
     *
     * @param id       the UUID of the target task; must not be null
     * @param deadline the new deadline; must be in the future (or {@code null} to clear)
     * @throws NoSuchElementException   if no task with the given id exists
     * @throws IllegalArgumentException if {@code deadline} is not in the future
     */
    public void updateDeadline(UUID id, LocalDateTime deadline) {
        requireTask(id).setDeadline(deadline);
    }

    // -----------------------------------------------------------------------
    // Delete
    // -----------------------------------------------------------------------

    /**
     * Removes a task from the manager by its id.
     *
     * @param id the UUID of the task to remove; must not be null
     * @return the removed {@link Task}
     * @throws NoSuchElementException if no task with the given id exists
     */
    public Task removeTask(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("Task ID must not be null.");
        }
        Task removed = taskStore.remove(id);
        if (removed == null) {
            throw new NoSuchElementException("No task found with id=" + id);
        }
        return removed;
    }

    /**
     * Removes all tasks from the manager.
     */
    public void clearAll() {
        taskStore.clear();
    }

    // -----------------------------------------------------------------------
    // Internal Helpers
    // -----------------------------------------------------------------------

    /**
     * Retrieves a task by id or throws {@link NoSuchElementException}.
     *
     * @param id the UUID to look up
     * @return the found {@link Task}
     * @throws NoSuchElementException if no matching task exists
     */
    private Task requireTask(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("Task ID must not be null.");
        }
        Task task = taskStore.get(id);
        if (task == null) {
            throw new NoSuchElementException("No task found with id=" + id);
        }
        return task;
    }
}
