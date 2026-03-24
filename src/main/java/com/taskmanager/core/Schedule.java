package com.taskmanager.core;

import com.taskmanager.model.Task;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Represents a generated execution plan for a set of tasks.
 */
public class Schedule {

    private final List<Task> taskOrder;
    private final Map<Task, TaskTimeline> timelines;
    private final Map<LocalDateTime, Integer> resourceAllocation;
    private final ScheduleMetrics metrics;

    public Schedule(List<Task> taskOrder, 
                    Map<Task, TaskTimeline> timelines, 
                    Map<LocalDateTime, Integer> resourceAllocation,
                    ScheduleMetrics metrics) {
        this.taskOrder = taskOrder;
        this.timelines = timelines;
        this.resourceAllocation = resourceAllocation;
        this.metrics = metrics;
    }

    public List<Task> getTaskOrder() {
        return Collections.unmodifiableList(taskOrder);
    }

    public Map<Task, TaskTimeline> getTimelines() {
        return Collections.unmodifiableMap(timelines);
    }

    public Map<LocalDateTime, Integer> getResourceAllocation() {
        return Collections.unmodifiableMap(resourceAllocation);
    }

    public ScheduleMetrics getMetrics() {
        return metrics;
    }

    /**
     * Data structure for a single task's start and end times.
     */
    public record TaskTimeline(LocalDateTime start, LocalDateTime end) {}

    /**
     * Performance and utilization metrics for the schedule.
     */
    public record ScheduleMetrics(long totalDurationHours, double utilizationRate, double completionRate) {}

    public enum ScheduleType {
        PRIORITY,
        DEADLINE_AWARE,
        ROUND_ROBIN,
        CRITICAL_PATH,
        RESOURCE_CONSTRAINED
    }
}
