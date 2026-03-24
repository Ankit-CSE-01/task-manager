package com.taskmanager.analytics;

import com.taskmanager.model.Priority;
import com.taskmanager.model.Status;
import com.taskmanager.model.Task;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Provides analytical reporting and statistical summaries over a collection of {@link Task}s.
 *
 * <p>{@code TaskAnalytics} is a stateless utility class — every method accepts a task list
 * and computes results on the fly using the Java Streams API. This makes the class easy to
 * combine with any data source (in-memory store, file, database result set, etc.).</p>
 *
 * @author Smart Task Manager
 * @version 1.0
 */
public class TaskAnalytics {

    // -----------------------------------------------------------------------
    // Completion Metrics
    // -----------------------------------------------------------------------

    /**
     * Calculates the percentage of tasks that have been completed.
     *
     * @param tasks the task collection to analyse; must not be null
     * @return completion percentage in [0.0, 100.0], or {@code 0.0} if {@code tasks} is empty
     */
    public double completionRate(List<Task> tasks) {
        Objects.requireNonNull(tasks, "Task list must not be null.");
        if (tasks.isEmpty()) return 0.0;
        long completed = tasks.stream()
                .filter(t -> t.getStatus() == Status.COMPLETED)
                .count();
        return (completed * 100.0) / tasks.size();
    }

    /**
     * Returns the total estimated hours across all tasks in the list.
     *
     * @param tasks the task collection; must not be null
     * @return sum of estimated hours (0 if list is empty)
     */
    public int totalEstimatedHours(List<Task> tasks) {
        Objects.requireNonNull(tasks, "Task list must not be null.");
        return tasks.stream().mapToInt(Task::getEstimatedHours).sum();
    }

    /**
     * Returns the average estimated hours per task.
     *
     * @param tasks the task collection; must not be null
     * @return average hours, or {@code 0.0} if the list is empty
     */
    public double averageEstimatedHours(List<Task> tasks) {
        Objects.requireNonNull(tasks, "Task list must not be null.");
        return tasks.stream().mapToInt(Task::getEstimatedHours).average().orElse(0.0);
    }

    // -----------------------------------------------------------------------
    // Distribution Reports
    // -----------------------------------------------------------------------

    /**
     * Returns a frequency map of tasks grouped by {@link Status}.
     *
     * @param tasks the task collection; must not be null
     * @return a map from {@link Status} to the count of tasks in that status
     */
    public Map<Status, Long> taskCountByStatus(List<Task> tasks) {
        Objects.requireNonNull(tasks, "Task list must not be null.");
        return tasks.stream()
                .collect(Collectors.groupingBy(Task::getStatus, Collectors.counting()));
    }

    /**
     * Returns a frequency map of tasks grouped by {@link Priority}.
     *
     * @param tasks the task collection; must not be null
     * @return a map from {@link Priority} to the count of tasks at that priority
     */
    public Map<Priority, Long> taskCountByPriority(List<Task> tasks) {
        Objects.requireNonNull(tasks, "Task list must not be null.");
        return tasks.stream()
                .collect(Collectors.groupingBy(Task::getPriority, Collectors.counting()));
    }

    /**
     * Computes the frequency of each tag across all tasks.
     *
     * @param tasks the task collection; must not be null
     * @return a map from tag string to how many tasks carry that tag,
     *         sorted by frequency (descending)
     */
    public Map<String, Long> tagFrequency(List<Task> tasks) {
        Objects.requireNonNull(tasks, "Task list must not be null.");
        return tasks.stream()
                .flatMap(t -> t.getTags().stream())
                .collect(Collectors.groupingBy(tag -> tag, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new));
    }

    // -----------------------------------------------------------------------
    // Deadline Metrics
    // -----------------------------------------------------------------------

    /**
     * Returns all non-completed tasks whose deadline has already passed.
     *
     * @param tasks the task collection; must not be null
     * @return a list of overdue tasks sorted by natural ordering
     */
    public List<Task> overdueTasks(List<Task> tasks) {
        Objects.requireNonNull(tasks, "Task list must not be null.");
        LocalDateTime now = LocalDateTime.now();
        return tasks.stream()
                .filter(t -> t.getDeadline() != null
                          && t.getDeadline().isBefore(now)
                          && t.getStatus() != Status.COMPLETED)
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Returns tasks whose deadline falls within the next {@code days} days
     * and are not yet completed.
     *
     * @param tasks the task collection; must not be null
     * @param days  the look-ahead window in days; must be positive
     * @return a list of tasks due soon, sorted by deadline ascending
     * @throws IllegalArgumentException if {@code days} &lt;= 0
     */
    public List<Task> tasksDueSoon(List<Task> tasks, int days) {
        Objects.requireNonNull(tasks, "Task list must not be null.");
        if (days <= 0) throw new IllegalArgumentException("days must be positive.");
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cutoff = now.plusDays(days);
        return tasks.stream()
                .filter(t -> t.getDeadline() != null
                          && !t.getDeadline().isBefore(now)
                          && !t.getDeadline().isAfter(cutoff)
                          && t.getStatus() != Status.COMPLETED)
                .sorted(Comparator.comparing(Task::getDeadline))
                .collect(Collectors.toList());
    }

    // -----------------------------------------------------------------------
    // Summary Report
    // -----------------------------------------------------------------------

    /**
     * Generates a multi-line human-readable summary report for the given task list.
     *
     * @param tasks the task collection; must not be null
     * @return a formatted report string
     */
    public String generateReport(List<Task> tasks) {
        Objects.requireNonNull(tasks, "Task list must not be null.");
        StringBuilder sb = new StringBuilder();
        sb.append("=== Task Manager Analytics Report ===\n");
        sb.append(String.format("Total tasks      : %d%n", tasks.size()));
        sb.append(String.format("Completion rate  : %.1f%%%n", completionRate(tasks)));
        sb.append(String.format("Total est. hours : %d h%n", totalEstimatedHours(tasks)));
        sb.append(String.format("Avg est. hours   : %.1f h%n", averageEstimatedHours(tasks)));
        sb.append("\n--- By Status ---\n");
        taskCountByStatus(tasks).forEach(
                (s, c) -> sb.append(String.format("  %-12s : %d%n", s.getDisplayName(), c)));
        sb.append("\n--- By Priority ---\n");
        taskCountByPriority(tasks).forEach(
                (p, c) -> sb.append(String.format("  %-8s : %d%n", p.getDisplayName(), c)));
        sb.append("\n--- Tag Frequency ---\n");
        tagFrequency(tasks).entrySet().stream().limit(10).forEach(
                e -> sb.append(String.format("  #%-20s : %d%n", e.getKey(), e.getValue())));
        sb.append("\n--- Overdue Tasks ---\n");
        List<Task> overdue = overdueTasks(tasks);
        if (overdue.isEmpty()) {
            sb.append("  None\n");
        } else {
            overdue.forEach(t -> sb.append(String.format("  [%s] %s (due: %s)%n",
                    t.getPriority(), t.getName(), t.getDeadline())));
        }
        sb.append("=====================================\n");
        return sb.toString();
    }
}
