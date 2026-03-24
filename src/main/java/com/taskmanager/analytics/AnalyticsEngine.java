package com.taskmanager.analytics;

import com.taskmanager.model.Priority;
import com.taskmanager.model.Status;
import com.taskmanager.model.Task;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Advanced analytics engine for generating deep insights and predictive metrics.
 */
public class AnalyticsEngine {

    private final List<Task> tasks;

    public AnalyticsEngine(List<Task> tasks) {
        this.tasks = (tasks == null) ? Collections.emptyList() : new ArrayList<>(tasks);
    }

    // -----------------------------------------------------------------------
    // Core Reporting (Aggregations)
    // -----------------------------------------------------------------------

    /**
     * Calculates completion rate grouped by priority.
     */
    public Map<Priority, Double> completionRateByPriority() {
        Map<Priority, List<Task>> grouped = tasks.stream()
                .collect(Collectors.groupingBy(Task::getPriority));

        Map<Priority, Double> rates = new HashMap<>();
        grouped.forEach((priority, taskList) -> {
            long completed = taskList.stream().filter(t -> t.getStatus() == Status.COMPLETED).count();
            rates.put(priority, (completed * 100.0) / taskList.size());
        });
        return rates;
    }

    /**
     * Calculates average completion time (Duration) per priority level.
     */
    public Map<Priority, Duration> averageCompletionTimeByPriority() {
        Map<Priority, Duration> result = new HashMap<>();
        
        for (Priority p : Priority.values()) {
            List<Task> completedTasks = tasks.stream()
                    .filter(t -> t.getPriority() == p && t.getStatus() == Status.COMPLETED && t.getCompletedAt() != null)
                    .collect(Collectors.toList());
            
            if (!completedTasks.isEmpty()) {
                long totalSeconds = completedTasks.stream()
                        .mapToLong(t -> Duration.between(t.getCreatedAt(), t.getCompletedAt()).getSeconds())
                        .sum();
                result.put(p, Duration.ofSeconds(totalSeconds / completedTasks.size()));
            }
        }
        return result;
    }

    /**
     * Daily trend of task creation.
     */
    public TreeMap<LocalDate, Long> dailyCreationTrend() {
        return tasks.stream()
                .collect(Collectors.groupingBy(t -> t.getCreatedAt().toLocalDate(), TreeMap::new, Collectors.counting()));
    }

    /**
     * Productivity (tasks completed) grouped by Day of the Week.
     */
    public Map<DayOfWeek, Double> productivityByDayOfWeek() {
        List<Task> completed = tasks.stream()
                .filter(t -> t.getStatus() == Status.COMPLETED && t.getCompletedAt() != null)
                .collect(Collectors.toList());

        if (completed.isEmpty()) return Collections.emptyMap();

        Map<DayOfWeek, Long> counts = completed.stream()
                .collect(Collectors.groupingBy(t -> t.getCompletedAt().getDayOfWeek(), Collectors.counting()));

        Map<DayOfWeek, Double> percentages = new HashMap<>();
        counts.forEach((day, count) -> percentages.put(day, (count * 100.0) / completed.size()));
        return percentages;
    }

    // -----------------------------------------------------------------------
    // Time-Series & Velocity
    // -----------------------------------------------------------------------

    /**
     * Calculates task completion velocity (completed tasks per day).
     */
    public double calculateVelocity() {
        List<Task> completed = tasks.stream()
                .filter(t -> t.getStatus() == Status.COMPLETED && t.getCompletedAt() != null)
                .collect(Collectors.toList());
        
        if (completed.isEmpty()) return 0.0;
        
        LocalDate start = tasks.stream().map(t -> t.getCreatedAt().toLocalDate()).min(LocalDate::compareTo).orElse(LocalDate.now());
        LocalDate end = LocalDate.now();
        long days = Duration.between(start.atStartOfDay(), end.atStartOfDay()).toDays() + 1;
        
        return (double) completed.size() / days;
    }

    /**
     * Identifies top K tasks that took the longest relative to their estimates.
     */
    public List<Task> getTopBottlenecks(int k) {
        PriorityQueue<Task> pq = new PriorityQueue<>((a, b) -> {
            double devA = (a.getActualHours() != null) ? a.getActualHours() - a.getEstimatedHours() : 0;
            double devB = (b.getActualHours() != null) ? b.getActualHours() - b.getEstimatedHours() : 0;
            return Double.compare(devB, devA); // Max-heap based on deviation
        });

        tasks.stream()
                .filter(t -> t.getStatus() == Status.COMPLETED && t.getActualHours() != null)
                .forEach(pq::add);

        List<Task> bottlenecks = new ArrayList<>();
        for (int i = 0; i < k && !pq.isEmpty(); i++) {
            bottlenecks.add(pq.poll());
        }
        return bottlenecks;
    }

    // -----------------------------------------------------------------------
    // Predictive Analysis
    // -----------------------------------------------------------------------

    /**
     * Predicts the actual duration of a task based on historical performance ratios.
     */
    public double predictDuration(Task target) {
        // Average multiplier: Actual / Estimated
        double globalMultiplier = tasks.stream()
                .filter(t -> t.getStatus() == Status.COMPLETED && t.getActualHours() != null && t.getEstimatedHours() > 0)
                .mapToDouble(t -> (double) t.getActualHours() / t.getEstimatedHours())
                .average()
                .orElse(1.2); // Default 20% overhead

        return target.getEstimatedHours() * globalMultiplier;
    }

    // -----------------------------------------------------------------------
    // Export & Visualization
    // -----------------------------------------------------------------------

    /**
     * Generates a CSV export of the analytics data.
     */
    public String exportToCSV() {
        StringBuilder csv = new StringBuilder("ID,Name,Priority,Status,Estimated,Actual,Deviation\n");
        for (Task t : tasks) {
            int est = t.getEstimatedHours();
            Integer act = t.getActualHours();
            String dev = (act != null) ? String.valueOf(act - est) : "N/A";
            csv.append(String.format("%s,\"%s\",%s,%s,%d,%s,%s%n",
                    t.getId(), t.getName(), t.getPriority(), t.getStatus(), est, (act != null ? act : ""), dev));
        }
        return csv.toString();
    }

    /**
     * Prints a simple ASCII bar chart for completion trends.
     */
    public String generateASCIIChart(Map<LocalDate, Long> data) {
        if (data.isEmpty()) return "No data for chart.";
        long max = data.values().stream().max(Long::compare).orElse(1L);
        StringBuilder chart = new StringBuilder("\n--- Activity Chart ---\n");
        data.forEach((date, val) -> {
            int bars = (int) ((val * 30) / max);
            chart.append(String.format("%s | %-30s (%d)%n", date, "█".repeat(bars), val));
        });
        return chart.toString();
    }
}
