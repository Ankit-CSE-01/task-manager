package com.taskmanager;

import com.taskmanager.core.DependencyGraph;
import com.taskmanager.core.TaskManager;
import com.taskmanager.model.Priority;
import com.taskmanager.model.Task;
import com.taskmanager.search.SearchService;
import org.junit.jupiter.api.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Performance Stress Test: 100K Tasks Baseline")
@Tag("slow")
class PerformanceBenchmark {

    private static final int TASK_COUNT = 100_000;
    private final TaskManager manager = new TaskManager();
    private final SearchService search = new SearchService();
    private final DependencyGraph graph = new DependencyGraph();

    @Test
    @DisplayName("Stress test 100K task indexing and topological sorting")
    void test100kTasksPerformance() {
        Runtime runtime = Runtime.getRuntime();
        runtime.gc();
        long initialMemory = runtime.totalMemory() - runtime.freeMemory();
        long startTime = System.currentTimeMillis();

        Random random = new Random(42);
        List<Task> tasks = new ArrayList<>(TASK_COUNT);
        
        // 1. Bulk Insertion & Indexing
        for (int i = 0; i < TASK_COUNT; i++) {
            Task task = new Task.Builder("Performance Task " + i)
                    .description("High-volume analysis number " + i)
                    .priority(Priority.values()[random.nextInt(Priority.values().length)])
                    .estimatedHours(random.nextInt(20))
                    .build();
            manager.addTask(task);
            search.indexTask(task);
            graph.addTask(task);
            tasks.add(task);
        }

        long insertionTime = System.currentTimeMillis() - startTime;
        System.out.printf("[PERF] Inserted & Indexed %d tasks in %d ms%n", TASK_COUNT, insertionTime);
        
        // 2. Memory Footprint
        runtime.gc();
        long finalMemory = (runtime.totalMemory() - runtime.freeMemory()) - initialMemory;
        System.out.printf("[PERF] Approximate Heap Usage: %d MB%n", finalMemory / (1024 * 1024));
        
        // 3. Search Performance
        long searchStart = System.nanoTime();
        search.search("Task 9999");
        long searchDuration = System.nanoTime() - searchStart;
        System.out.printf("[PERF] Indexed Search took %.4f ms%n", searchDuration / 1_000_000.0);
        
        // 4. Graph Density & Sort (Adding some dependencies)
        for (int i = 0; i < 5000; i++) {
            graph.addDependency(tasks.get(i), tasks.get(i + 5000));
        }
        long sortStart = System.currentTimeMillis();
        graph.getExecutionOrder();
        long sortTime = System.currentTimeMillis() - sortStart;
        System.out.printf("[PERF] Topological Sort (100K nodes, 5K edges) took %d ms%n", sortTime);

        // 5. Assertions
        assertThat(insertionTime).isLessThan(10000); // Expecting < 10s for 100k insertions
        assertThat(searchDuration / 1_000_000).isLessThan(50); // Expecting < 50ms for search
    }
}
