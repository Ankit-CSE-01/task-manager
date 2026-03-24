package com.taskmanager.core;

import com.taskmanager.model.Priority;
import com.taskmanager.model.Task;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages a collection of tasks using a Heap-based priority queue.
 *
 * <p>Tasks are prioritized first by their {@link Priority} level (Max-Heap behavior),
 * and then by their deadline (earlier deadlines have higher priority).
 * This class ensures thread-safety through internal synchronization.</p>
 */
public class PriorityQueueManager {

    /** The underlying heap structure. */
    private final PriorityQueue<Task> taskHeap;

    /** Secondary index for O(1) task lookup by ID. */
    private final Map<UUID, Task> taskMap;

    /** Custom comparator defined by the requirements. */
    private final Comparator<Task> taskComparator;

    /**
     * Constructs a new PriorityQueueManager.
     */
    public PriorityQueueManager() {
        // Higher level first, then earlier deadline first.
        // PriorityQueue is a min-heap by default, so we make "highest priority" 
        // tasks appear "smallest" to the queue.
        this.taskComparator = Comparator
                .comparing(Task::getPriority, Comparator.comparingInt(Priority::getLevel).reversed())
                .thenComparing(Task::getDeadline, Comparator.nullsLast(Comparator.naturalOrder()));

        this.taskHeap = new PriorityQueue<>(taskComparator);
        this.taskMap = new HashMap<>();
    }

    /**
     * Adds a task to the priority queue.
     * Complexity: O(log n) for heap insertion, O(1) for map insertion.
     *
     * @param task the task to add; must not be null
     * @throws IllegalArgumentException if task is null or already exists
     */
    public synchronized void addTask(Task task) {
        if (task == null) {
            throw new IllegalArgumentException("Task must not be null.");
        }
        if (taskMap.containsKey(task.getId())) {
            throw new IllegalArgumentException("Task with ID " + task.getId() + " already exists.");
        }
        taskHeap.offer(task);
        taskMap.put(task.getId(), task);
    }

    /**
     * Retrieves and removes the highest priority task.
     * Complexity: O(log n) for heap extraction, O(1) for map removal.
     *
     * @return the highest priority task, or null if empty
     */
    public synchronized Task getHighestPriorityTask() {
        Task task = taskHeap.poll();
        if (task != null) {
            taskMap.remove(task.getId());
        }
        return task;
    }

    /**
     * Returns the highest priority task without removing it.
     * Complexity: O(1).
     *
     * @return the highest priority task, or null if empty
     */
    public synchronized Task peekHighestPriority() {
        return taskHeap.peek();
    }

    /**
     * Updates the priority of a specific task and restores heap property.
     * Complexity: O(n) due to removal from PriorityQueue.
     *
     * @param taskId the ID of the task to update
     * @param newPriority the new priority level
     * @throws NoSuchElementException if task is not found
     */
    public synchronized void updatePriority(UUID taskId, Priority newPriority) {
        Task task = taskMap.get(taskId);
        if (task == null) {
            throw new NoSuchElementException("Task not found: " + taskId);
        }

        // Must remove and re-add to maintain heap invariants because priority changed
        taskHeap.remove(task);
        task.setPriority(newPriority);
        taskHeap.offer(task);
    }

    /**
     * Removes a specific task from the manager.
     * Complexity: O(n) due to removal from PriorityQueue.
     *
     * @param taskId the ID of the task to remove
     * @return true if the task was removed, false if not found
     */
    public synchronized boolean removeTask(UUID taskId) {
        Task task = taskMap.remove(taskId);
        if (task == null) {
            return false;
        }
        return taskHeap.remove(task);
    }

    /**
     * Returns the number of tasks currently managed.
     *
     * @return current size
     */
    public synchronized int size() {
        return taskHeap.size();
    }

    /**
     * Checks if the manager contains no tasks.
     *
     * @return true if empty
     */
    public synchronized boolean isEmpty() {
        return taskHeap.isEmpty();
    }

    /**
     * Returns all tasks sorted by their priority.
     * Complexity: O(n log n).
     *
     * @return an unmodifiable list of sorted tasks
     */
    public synchronized List<Task> getAllTasksSorted() {
        return taskHeap.stream()
                .sorted(taskComparator)
                .collect(Collectors.collectingAndThen(Collectors.toList(), Collections::unmodifiableList));
    }
}
