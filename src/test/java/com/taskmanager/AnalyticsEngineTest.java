package com.taskmanager;

import com.taskmanager.analytics.AnalyticsEngine;
import com.taskmanager.model.Priority;
import com.taskmanager.model.Status;
import com.taskmanager.model.Task;
import org.junit.jupiter.api.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("AnalyticsEngine Advanced Reporting Tests")
class AnalyticsEngineTest {

    private AnalyticsEngine engine;
    private Task t1;
    private Task t2;

    @BeforeEach
    void setUp() {
        t1 = new Task.Builder("High Priority Task")
                .priority(Priority.HIGH)
                .estimatedHours(10)
                .actualHours(12) // Deviation +2
                .status(Status.COMPLETED)
                .createdAt(LocalDateTime.now().minusDays(5))
                .completedAt(LocalDateTime.now())
                .build();
        
        t2 = new Task.Builder("Medium Priority Task")
                .priority(Priority.MEDIUM)
                .estimatedHours(5)
                .actualHours(3) // Deviation -2
                .status(Status.COMPLETED)
                .createdAt(LocalDateTime.now().minusDays(2))
                .completedAt(LocalDateTime.now())
                .build();
                
        engine = new AnalyticsEngine(List.of(t1, t2));
    }

    @Test
    @DisplayName("Calculate completion rate by priority")
    void completionRateTest() {
        Map<Priority, Double> rates = engine.completionRateByPriority();
        assertEquals(100.0, rates.get(Priority.HIGH));
        assertEquals(100.0, rates.get(Priority.MEDIUM));
    }

    @Test
    @DisplayName("Identify top bottlenecks via deviation")
    void bottleneckTest() {
        List<Task> bottlenecks = engine.getTopBottlenecks(1);
        assertEquals(1, bottlenecks.size());
        assertEquals(t1, bottlenecks.get(0), "Task with +2 deviation should be the top bottleneck");
    }

    @Test
    @DisplayName("Daily creation trend using TreeMap")
    void dailyCreationTrendTest() {
        TreeMap<LocalDate, Long> trend = engine.dailyCreationTrend();
        assertEquals(2, trend.size());
        assertTrue(trend.containsKey(LocalDate.now().minusDays(5)));
        assertTrue(trend.containsKey(LocalDate.now().minusDays(2)));
    }

    @Test
    @DisplayName("Duration prediction based on historical performance")
    void predictiveAnalysisTest() {
        Task futureTask = new Task.Builder("Future Task").estimatedHours(10).build();
        double predicted = engine.predictDuration(futureTask);
        
        // Multiplier = (12/10 + 3/5) / 2 = (1.2 + 0.6) / 2 = 0.9
        // Predicted = 10 * 0.9 = 9
        assertEquals(9.0, predicted, 0.01);
    }

    @Test
    @DisplayName("ASCII activity chart generation check")
    void chartGenerationTest() {
        TreeMap<LocalDate, Long> data = new TreeMap<>();
        data.put(LocalDate.now(), 10L);
        data.put(LocalDate.now().minusDays(1), 5L);
        
        String chart = engine.generateASCIIChart(data);
        assertTrue(chart.contains("█"));
        assertTrue(chart.contains(LocalDate.now().toString()));
    }

    @Test
    @DisplayName("Velocity calculation (tasks/day)")
    void velocityExtractionTest() {
        double velocity = engine.calculateVelocity();
        assertTrue(velocity > 0, "Velocity should be positive since 2 tasks were completed");
    }
}
