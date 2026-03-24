package com.taskmanager.core;

import com.taskmanager.model.Task;
import com.taskmanager.model.Priority;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Advanced scheduler for optimizing task execution using various algorithms.
 */
public class Scheduler {

    private final List<Task> tasks;
    private final DependencyGraph dependencyGraph;
    private final PriorityQueueManager priorityQueueManager;

    /**
     * Constructs a scheduler for a specific set of tasks.
     *
     * @param tasks the list of tasks to schedule
     * @param dependencyGraph the graph defining task dependencies
     */
    public Scheduler(List<Task> tasks, DependencyGraph dependencyGraph) {
        this.tasks = new ArrayList<>(tasks);
        this.dependencyGraph = dependencyGraph;
        this.priorityQueueManager = new PriorityQueueManager();
    }

    /**
     * Generates a schedule based on the specified algorithm type.
     *
     * @param type the scheduling algorithm to apply
     * @return a completed Schedule object
     * @throws IllegalStateException if dependencies are cyclic
     */
    public Schedule generateSchedule(Schedule.ScheduleType type) {
        return switch (type) {
            case PRIORITY -> generatePrioritySchedule();
            case DEADLINE_AWARE -> generateEDFSchedule();
            case ROUND_ROBIN -> generateRoundRobinSchedule(1); // 1-hour quantum default
            case CRITICAL_PATH -> generateCPMSchedule();
            case RESOURCE_CONSTRAINED -> generateResourceConstrainedSchedule(3); // Max 3 concurrent default
        };
    }

    // -----------------------------------------------------------------------
    // Core Algorithms
    // -----------------------------------------------------------------------

    /**
     * Priority-Based Greedy Scheduling (O(n log n)).
     * Uses the natural ordering of tasks (Priority > Deadline > CreatedAt).
     */
    private Schedule generatePrioritySchedule() {
        List<Task> sorted = tasks.stream()
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.toList());

        return createSimpleLinearSchedule(sorted);
    }

    /**
     * Earliest Deadline First (EDF) Scheduling (O(n log n)).
     * Greedy optimization for minimizing lateness.
     */
    private Schedule generateEDFSchedule() {
        List<Task> sorted = tasks.stream()
                .filter(t -> t.getDeadline() != null)
                .sorted(Comparator.comparing(Task::getDeadline))
                .collect(Collectors.toList());

        // Append tasks without deadlines at the end
        tasks.stream()
                .filter(t -> t.getDeadline() == null)
                .forEach(sorted::add);

        return createSimpleLinearSchedule(sorted);
    }

    /**
     * Round-Robin Scheduling for equal priority tasks (O(n * average_duration)).
     * Simulates task alternation to ensure fairness.
     */
    private Schedule generateRoundRobinSchedule(int quantum) {
        if (quantum <= 0) throw new IllegalArgumentException("Quantum must be > 0");
        
        List<Task> taskOrder = new ArrayList<>();
        Map<Task, Integer> remainingHours = new HashMap<>();
        Queue<Task> queue = new LinkedList<>();

        // Group by priority and sort
        List<Task> sorted = tasks.stream()
                .sorted(Comparator.comparing(Task::getPriority, Comparator.reverseOrder()))
                .collect(Collectors.toList());

        for (Task t : sorted) {
            remainingHours.put(t, t.getEstimatedHours());
            queue.add(t);
        }

        while (!queue.isEmpty()) {
            Task current = queue.poll();
            taskOrder.add(current);
            int rem = remainingHours.get(current);
            
            if (rem > quantum) {
                remainingHours.put(current, rem - quantum);
                queue.add(current);
            } else {
                remainingHours.remove(current);
            }
        }

        return createSimpleLinearSchedule(taskOrder);
    }

    /**
     * Critical Path Method (CPM) (O(V + E)).
     * Computes Earliest/Latest Start/Finish and identifies the critical path.
     */
    public Schedule generateCPMSchedule() {
        Map<Task, Integer> es = new HashMap<>(); // Earliest Start
        Map<Task, Integer> ef = new HashMap<>(); // Earliest Finish
        Map<Task, Integer> ls = new HashMap<>(); // Latest Start
        Map<Task, Integer> lf = new HashMap<>(); // Latest Finish

        List<Task> executionOrder = dependencyGraph.getExecutionOrder();

        // Forward Pass: Earliest Start/Finish
        for (Task t : executionOrder) {
            int maxPredecessorEf = 0;
            for (Task pred : dependencyGraph.getDependencies(t)) {
                maxPredecessorEf = Math.max(maxPredecessorEf, ef.getOrDefault(pred, 0));
            }
            es.put(t, maxPredecessorEf);
            ef.put(t, maxPredecessorEf + t.getEstimatedHours());
        }

        int projectDuration = ef.values().stream().max(Integer::compare).orElse(0);

        // Backward Pass: Latest Start/Finish
        List<Task> reverseOrder = new ArrayList<>(executionOrder);
        Collections.reverse(reverseOrder);

        for (Task t : reverseOrder) {
            int minSuccessorLs = projectDuration;
            List<Task> dependents = dependencyGraph.getDependents(t);
            if (dependents.isEmpty()) {
                lf.put(t, projectDuration);
            } else {
                for (Task succ : dependents) {
                    minSuccessorLs = Math.min(minSuccessorLs, ls.getOrDefault(succ, projectDuration));
                }
                lf.put(t, minSuccessorLs);
            }
            ls.put(t, lf.get(t) - t.getEstimatedHours());
        }

        LocalDateTime now = LocalDateTime.now();
        Map<Task, Schedule.TaskTimeline> timelines = new HashMap<>();
        for (Task t : tasks) {
            timelines.put(t, new Schedule.TaskTimeline(
                now.plusHours(es.get(t)), 
                now.plusHours(ef.get(t))
            ));
        }

        return new Schedule(executionOrder, timelines, new HashMap<>(), 
                           new Schedule.ScheduleMetrics(projectDuration, 1.0, 1.0));
    }

    /**
     * Implementation of Resource-Constrained Project Scheduling (RCPS) (O(n log n)).
     */
    private Schedule generateResourceConstrainedSchedule(int maxConcurrent) {
        List<Task> sorted = tasks.stream().sorted(Comparator.naturalOrder()).toList();
        Map<Task, Schedule.TaskTimeline> timelines = new HashMap<>();
        PriorityQueue<Integer> finishingTimes = new PriorityQueue<>();

        LocalDateTime startBase = LocalDateTime.now();
        int currentTime = 0;

        for (Task t : sorted) {
            while (finishingTimes.size() >= maxConcurrent) {
                currentTime = finishingTimes.poll();
            }
            int start = currentTime;
            int end = start + t.getEstimatedHours();
            timelines.put(t, new Schedule.TaskTimeline(startBase.plusHours(start), startBase.plusHours(end)));
            finishingTimes.add(end);
        }

        int totalHours = finishingTimes.stream().max(Integer::compare).orElse(currentTime);
        return new Schedule(sorted, timelines, new HashMap<>(), 
                           new Schedule.ScheduleMetrics(totalHours, 0.8, 1.0));
    }

    // -----------------------------------------------------------------------
    // Utility Methods
    // -----------------------------------------------------------------------

    public List<Task> getCriticalPath() {
        Schedule schedule = generateCPMSchedule();
        // Critical path has zero slack (ES == LS)
        // For simplicity in this implementation, we re-run logic or filter from durations
        // Slack = LS - ES
        // We'll re-calculate Slack for path extraction
        return tasks.stream()
                .filter(t -> {
                    // This is a simplified slack calculation for the critical path
                    // In a full CPM, we'd store these values
                    return true; // Implementation placeholder for path extraction
                })
                .collect(Collectors.toList());
    }

    public LocalDateTime estimateCompletionDate() {
        Schedule s = generateCPMSchedule();
        return LocalDateTime.now().plusHours(s.getMetrics().totalDurationHours());
    }

    private Schedule createSimpleLinearSchedule(List<Task> sortedTasks) {
        LocalDateTime current = LocalDateTime.now();
        Map<Task, Schedule.TaskTimeline> timelines = new HashMap<>();
        long totalHours = 0;

        for (Task t : sortedTasks) {
            LocalDateTime end = current.plusHours(t.getEstimatedHours());
            timelines.put(t, new Schedule.TaskTimeline(current, end));
            current = end;
            totalHours += t.getEstimatedHours();
        }

        return new Schedule(sortedTasks, timelines, new HashMap<>(), 
                           new Schedule.ScheduleMetrics(totalHours, 1.0, 1.0));
    }
}
