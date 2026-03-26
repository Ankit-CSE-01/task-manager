package com.taskmanager;

import com.taskmanager.core.DependencyGraph;
import com.taskmanager.core.Schedule;
import com.taskmanager.core.Scheduler;
import com.taskmanager.core.TaskManager;
import com.taskmanager.model.Priority;
import com.taskmanager.model.Task;
import com.taskmanager.search.SearchService;
import com.taskmanager.storage.FilePersistence;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("System Integration: End-to-End Workflow")
class SystemIntegrationTest {

    @TempDir
    Path tempDir;

    private TaskManager manager;
    private DependencyGraph graph;
    private SearchService search;
    private FilePersistence persistence;
    private String dbPath;

    @BeforeEach
    void setUp() {
        manager = new TaskManager();
        graph = new DependencyGraph();
        search = new SearchService();
        persistence = new FilePersistence();
        dbPath = tempDir.resolve("system_test.json").toString();
    }

    @Test
    @DisplayName("Verify full lifecycle: Create -> Graph -> Schedule -> Persistence -> Reload")
    void fullLifecycleIntegrationTest() throws IOException {
        // 1. Task Creation & Dependency setup
        Task pr = new Task.Builder("Prerequisite").priority(Priority.HIGH).estimatedHours(2).build();
        Task main = new Task.Builder("Main Task").priority(Priority.MEDIUM).estimatedHours(5).build();
        
        manager.addTask(pr);
        manager.addTask(main);
        graph.addTask(pr);
        graph.addTask(main);
        graph.addDependency(main, pr); // main depends on pr
        search.indexTask(pr);
        search.indexTask(main);

        // 2. Validate Search
        List<Task> searchResults = search.search("Main");
        assertThat(searchResults).contains(main);

        // 3. Generate Schedule
        Scheduler scheduler = new Scheduler(manager.getAllTasks(), graph);
        Schedule schedule = scheduler.generateSchedule(Schedule.ScheduleType.DEADLINE_AWARE);
        assertThat(schedule.getTaskOrder()).containsExactly(pr, main);

        // 4. Persistence Cycle
        persistence.saveTasks(manager.getAllTasks(), dbPath);
        
        // Clear and Reload
        manager = new TaskManager();
        List<Task> reloadedTasks = persistence.loadTasks(dbPath);
        reloadedTasks.forEach(manager::addTask);

        // 5. Final Integrity Check
        assertThat(manager.getAllTasks()).hasSize(2);
        Task reloadedMain = manager.getAllTasks().stream()
                .filter(t -> t.getName().contains("Main"))
                .findFirst().orElseThrow();
        
        assertThat(reloadedMain.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(reloadedMain.getEstimatedHours()).isEqualTo(5);
    }
}
