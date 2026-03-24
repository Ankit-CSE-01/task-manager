package com.taskmanager;

import com.taskmanager.model.Priority;
import com.taskmanager.model.Task;
import com.taskmanager.search.SearchService;
import org.junit.jupiter.api.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Performance benchmarks for the Trie-based search system.
 */
@DisplayName("Search Performance Benchmarks")
public class SearchPerformanceTest {

    private SearchService searchService;
    private static final int TASK_COUNT = 10000;

    @BeforeEach
    void setUp() {
        searchService = new SearchService();
    }

    @Test
    @DisplayName("Measure insertion time for 10,000 tasks")
    void insertionBenchmark() {
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < TASK_COUNT; i++) {
            Task task = new Task.Builder("Task Name " + i)
                    .description("Detailed description for task numbered " + i)
                    .tag("tag" + (i % 10))
                    .build();
            searchService.indexTask(task);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        System.out.println("Inserted 10,000 tasks in " + duration + " ms.");
        assertTrue(duration < 5000, "Insertion of 10k tasks should be under 5 seconds.");
    }

    @Test
    @DisplayName("Partial match search benchmarks")
    void searchBenchmark() {
        // Pre-fill
        for (int i = 0; i < 5000; i++) {
            searchService.indexTask(new Task.Builder("Searchable Task " + i).build());
        }

        long startTime = System.nanoTime();
        List<Task> results = searchService.search("searchable");
        long duration = System.nanoTime() - startTime;

        System.out.println("Search for 'searchable' returned " + results.size() + " matches in " + (duration / 1_000_000.0) + " ms.");
        assertTrue(results.size() >= 5000);
    }

    @Test
    @DisplayName("Memory usage analysis")
    void memoryAnalysis() {
        Runtime runtime = Runtime.getRuntime();
        runtime.gc();
        long memBefore = runtime.totalMemory() - runtime.freeMemory();

        for (int i = 0; i < TASK_COUNT; i++) {
            searchService.indexTask(new Task.Builder("Memory Test Task " + i).build());
        }

        runtime.gc();
        long memAfter = runtime.totalMemory() - runtime.freeMemory();
        long usedMem = (memAfter - memBefore) / (1024 * 1024);

        System.out.println("Approximate memory usage for 10,000 indexed tasks: " + usedMem + " MB.");
        assertTrue(usedMem < 100, "10k tasks should consume less than 100MB of index memory.");
    }

    @Test
    @DisplayName("Fuzzy search benchmarks")
    void fuzzySearchBenchmark() {
        searchService.indexTask(new Task.Builder("Database").build());
        searchService.indexTask(new Task.Builder("Database Setup").build());

        long startTime = System.nanoTime();
        // search for 'datbase' (typo) with dist 1
        List<Task> results = searchService.advancedSearch("datbase", false, 1);
        long duration = System.nanoTime() - startTime;

        System.out.println("Fuzzy search (dist=1) for 'datbase' took " + (duration / 1_000_000.0) + " ms.");
        assertFalse(results.isEmpty());
        assertTrue(results.stream().anyMatch(t -> t.getName().contains("Database")));
    }
}
