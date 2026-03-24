package com.taskmanager;

import com.taskmanager.core.TaskManager;
import com.taskmanager.model.Priority;
import com.taskmanager.model.Status;
import com.taskmanager.model.Task;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link TaskManager}.
 */
@DisplayName("TaskManager Tests")
class TaskManagerTest {

    private TaskManager manager;
    private Task        sampleTask;

    @BeforeEach
    void setUp() {
        manager    = new TaskManager();
        sampleTask = new Task.Builder("Sample Task")
                .priority(Priority.HIGH)
                .estimatedHours(3)
                .build();
    }

    // -----------------------------------------------------------------------
    // addTask
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("addTask()")
    class AddTaskTests {

        @Test
        @DisplayName("Returns the same task object that was added")
        void returnsSameTask() {
            Task returned = manager.addTask(sampleTask);
            assertSame(sampleTask, returned);
        }

        @Test
        @DisplayName("Throws on null task")
        void nullThrows() {
            assertThrows(IllegalArgumentException.class, () -> manager.addTask(null));
        }

        @Test
        @DisplayName("Throws when task with same UUID already exists")
        void duplicateIdThrows() {
            manager.addTask(sampleTask);
            Task duplicate = new Task.Builder("Dup").id(sampleTask.getId()).build();
            assertThrows(IllegalStateException.class, () -> manager.addTask(duplicate));
        }

        @Test
        @DisplayName("Count increments after adding a task")
        void countIncrements() {
            assertEquals(0, manager.getTaskCount());
            manager.addTask(sampleTask);
            assertEquals(1, manager.getTaskCount());
        }
    }

    // -----------------------------------------------------------------------
    // getTask / getAll
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getTask() / getAllTasks()")
    class RetrievalTests {

        @Test
        @DisplayName("getTask returns empty Optional for unknown id")
        void unknownIdReturnsEmpty() {
            assertTrue(manager.getTask(UUID.randomUUID()).isEmpty());
        }

        @Test
        @DisplayName("getTask returns correct task after addTask")
        void getTaskFound() {
            manager.addTask(sampleTask);
            Optional<Task> found = manager.getTask(sampleTask.getId());
            assertTrue(found.isPresent());
            assertEquals(sampleTask, found.get());
        }

        @Test
        @DisplayName("getAllTasks returns sorted list")
        void getAllSorted() {
            Task low  = new Task.Builder("Low").priority(Priority.LOW).build();
            Task high = new Task.Builder("High").priority(Priority.HIGH).build();
            manager.addTask(low);
            manager.addTask(high);
            List<Task> all = manager.getAllTasks();
            assertEquals(high, all.get(0));
            assertEquals(low,  all.get(1));
        }
    }

    // -----------------------------------------------------------------------
    // Status Transitions
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Status Transitions")
    class StatusTransitionTests {

        @BeforeEach
        void addSample() { manager.addTask(sampleTask); }

        @Test
        @DisplayName("startTask sets status to IN_PROGRESS")
        void startTask() {
            manager.startTask(sampleTask.getId());
            assertEquals(Status.IN_PROGRESS, sampleTask.getStatus());
        }

        @Test
        @DisplayName("completeTask sets status to COMPLETED")
        void completeTask() {
            manager.completeTask(sampleTask.getId());
            assertEquals(Status.COMPLETED, sampleTask.getStatus());
        }

        @Test
        @DisplayName("startTask on unknown id throws NoSuchElementException")
        void startUnknown() {
            assertThrows(NoSuchElementException.class,
                    () -> manager.startTask(UUID.randomUUID()));
        }

        @Test
        @DisplayName("completeTask on unknown id throws NoSuchElementException")
        void completeUnknown() {
            assertThrows(NoSuchElementException.class,
                    () -> manager.completeTask(UUID.randomUUID()));
        }
    }

    // -----------------------------------------------------------------------
    // Filters
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Filtered Queries")
    class FilterTests {

        @Test
        @DisplayName("getTasksByStatus returns only matching tasks")
        void tasksByStatus() {
            manager.addTask(sampleTask);                                   // PENDING
            Task t2 = new Task.Builder("T2").build();
            manager.addTask(t2);
            manager.startTask(t2.getId());                                 // IN_PROGRESS

            List<Task> pending = manager.getTasksByStatus(Status.PENDING);
            assertEquals(1, pending.size());
            assertTrue(pending.contains(sampleTask));
        }

        @Test
        @DisplayName("getTasksByPriority returns only matching tasks")
        void tasksByPriority() {
            manager.addTask(sampleTask);             // HIGH
            manager.addTask(new Task.Builder("Low").priority(Priority.LOW).build());
            assertEquals(1, manager.getTasksByPriority(Priority.HIGH).size());
        }

        @Test
        @DisplayName("getOverdueTasks returns only non-completed tasks past deadline")
        void overdueTasks() throws Exception {
            Task overdue = new Task.Builder("O").build();
            manager.addTask(overdue);
            // Force deadline in the past via reflection for testing
            java.lang.reflect.Field f = Task.class.getDeclaredField("deadline");
            f.setAccessible(true);
            f.set(overdue, LocalDateTime.now().minusHours(1));

            List<Task> result = manager.getOverdueTasks();
            assertTrue(result.contains(overdue));
        }
    }

    // -----------------------------------------------------------------------
    // Remove
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("removeTask()")
    class RemoveTests {

        @Test
        @DisplayName("Removes task successfully and decrements count")
        void removeSuccess() {
            manager.addTask(sampleTask);
            manager.removeTask(sampleTask.getId());
            assertEquals(0, manager.getTaskCount());
        }

        @Test
        @DisplayName("Throws NoSuchElementException for unknown id")
        void removeUnknown() {
            assertThrows(NoSuchElementException.class,
                    () -> manager.removeTask(UUID.randomUUID()));
        }

        @Test
        @DisplayName("clearAll removes all tasks")
        void clearAll() {
            manager.addTask(sampleTask);
            manager.clearAll();
            assertEquals(0, manager.getTaskCount());
        }
    }
}
