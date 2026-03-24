package com.taskmanager;

import com.taskmanager.core.DependencyGraph;
import com.taskmanager.core.Schedule;
import com.taskmanager.core.Scheduler;
import com.taskmanager.model.Priority;
import com.taskmanager.model.Task;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Scheduler Core Tests")
class SchedulerTest {

    private Scheduler scheduler;
    private DependencyGraph graph;
    private Task t1;
    private Task t2;
    private Task t3;

    @BeforeEach
    void setUp() {
        graph = new DependencyGraph();
        
        t1 = new Task.Builder("Task 1")
                .estimatedHours(10)
                .priority(Priority.HIGH)
                .deadline(LocalDateTime.now().plusDays(1))
                .build();
        
        t2 = new Task.Builder("Task 2")
                .estimatedHours(5)
                .priority(Priority.MEDIUM)
                .deadline(LocalDateTime.now().plusDays(2))
                .build();
                
        t3 = new Task.Builder("Task 3")
                .estimatedHours(20)
                .priority(Priority.LOW)
                .build();

        graph.addTask(t1);
        graph.addTask(t2);
        graph.addTask(t3);
        
        scheduler = new Scheduler(List.of(t1, t2, t3), graph);
    }

    @Test
    @DisplayName("Generate Priority-Based Schedule")
    void priorityScheduleTest() {
        Schedule schedule = scheduler.generateSchedule(Schedule.ScheduleType.PRIORITY);
        
        List<Task> order = schedule.getTaskOrder();
        assertEquals(t1, order.get(0), "Task with highest priority (T1) should be first");
        assertEquals(t3, order.get(2), "Task with lowest priority (T3) should be last");
        
        long totalHours = schedule.getMetrics().totalDurationHours();
        assertEquals(35, totalHours, "Total duration should be sum of estimated hours");
    }

    @Test
    @DisplayName("Generate EDF (Earliest Deadline First) Schedule")
    void edfScheduleTest() {
        Schedule schedule = scheduler.generateSchedule(Schedule.ScheduleType.DEADLINE_AWARE);
        
        List<Task> order = schedule.getTaskOrder();
        // Since T1 has deadline < T2, and T3 has none (null last)
        assertEquals(t1, order.get(0));
        assertEquals(t2, order.get(1));
        assertEquals(t3, order.get(2));
    }

    @Test
    @DisplayName("Generate CPM (Critical Path Method) with Dependencies")
    void cpmScheduleTest() {
        // T2 depends on T1
        graph.addDependency(t2, t1);
        // T3 depends on T2
        graph.addDependency(t3, t2);
        
        Schedule schedule = scheduler.generateSchedule(Schedule.ScheduleType.CRITICAL_PATH);
        
        // Duration: T1(10) -> T2(5) -> T3(20) = 35 hours
        assertEquals(35, schedule.getMetrics().totalDurationHours());
        
        // Earliest start of T3 should be 15 (after T1 and T2)
        Schedule.TaskTimeline timelineT3 = schedule.getTimelines().get(t3);
        assertTrue(timelineT3.start().isAfter(LocalDateTime.now().plusHours(14)));
    }

    @Test
    @DisplayName("Round-Robin Schedule Simulation")
    void roundRobinTest() {
        Schedule schedule = scheduler.generateSchedule(Schedule.ScheduleType.ROUND_ROBIN);
        
        // Round Robin generates a linear schedule but alternates task order if preemption were real execution
        // Here we verify simple order consistency at the minimum
        List<Task> order = schedule.getTaskOrder();
        assertTrue(order.size() >= 3);
    }

    @Test
    @DisplayName("Resource-Constrained Scheduling (Parallelism limit)")
    void resourceConstrainedTest() {
        Schedule schedule = scheduler.generateSchedule(Schedule.ScheduleType.RESOURCE_CONSTRAINED);
        
        // Even with multiple tasks, if constrained, duration should still respect time windows
        assertTrue(schedule.getMetrics().totalDurationHours() <= 35);
        assertNotNull(schedule.getTimelines().get(t1));
    }
}
