package com.taskmanager;

import com.taskmanager.core.PriorityQueueManager;
import com.taskmanager.model.Priority;
import com.taskmanager.model.Task;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link PriorityQueueManager}.
 */
@DisplayName("PriorityQueueManager Tests")
class PriorityQueueManagerTest {

    private PriorityQueueManager manager;

    @BeforeEach
    void setUp() {
        manager = new PriorityQueueManager();
    }

    @Test
    @DisplayName("addTask() should add tasks correctly and report correct size")
    void addTaskTest() {
        Task t = new Task.Builder("Test Task").priority(Priority.HIGH).build();
        manager.addTask(t);
        assertEquals(1, manager.size());
        assertFalse(manager.isEmpty());
    }

    @Test
    @DisplayName("addTask() should throw exception for duplicate IDs")
    void addDuplicateTaskTest() {
        Task t = new Task.Builder("Test Task").build();
        manager.addTask(t);
        assertThrows(IllegalArgumentException.class, () -> manager.addTask(t));
    }

    @Test
    @DisplayName("Retrieval should follow priority rules: High > Medium > Low")
    void correctOrderRetrievalTest() {
        Task low = new Task.Builder("Low").priority(Priority.LOW).build();
        Task medium = new Task.Builder("Med").priority(Priority.MEDIUM).build();
        Task high = new Task.Builder("High").priority(Priority.HIGH).build();

        manager.addTask(low);
        manager.addTask(medium);
        manager.addTask(high);

        assertEquals(high, manager.getHighestPriorityTask());
        assertEquals(medium, manager.getHighestPriorityTask());
        assertEquals(low, manager.getHighestPriorityTask());
    }

    @Test
    @DisplayName("Earlier deadline should break ties for equal priority")
    void deadlineTiebreakerTest() {
        LocalDateTime now = LocalDateTime.now();
        Task medLater = new Task.Builder("Later")
                .priority(Priority.MEDIUM)
                .deadline(now.plusDays(10))
                .build();
        Task medEarlier = new Task.Builder("Earlier")
                .priority(Priority.MEDIUM)
                .deadline(now.plusDays(2))
                .build();

        manager.addTask(medLater);
        manager.addTask(medEarlier);

        assertEquals(medEarlier, manager.getHighestPriorityTask());
        assertEquals(medLater, manager.getHighestPriorityTask());
    }

    @Test
    @DisplayName("peekHighestPriority() should return without removing")
    void peekTest() {
        Task high = new Task.Builder("High").priority(Priority.HIGH).build();
        manager.addTask(high);
        assertEquals(high, manager.peekHighestPriority());
        assertEquals(1, manager.size());
    }

    @Test
    @DisplayName("updatePriority() should correctly reheapify")
    void updatePriorityTest() {
        Task low = new Task.Builder("Low").priority(Priority.LOW).build();
        Task high = new Task.Builder("High").priority(Priority.HIGH).build();
        manager.addTask(low);
        manager.addTask(high);

        // Current highest is high
        assertEquals(high, manager.peekHighestPriority());

        // Update low to HIGH (new highest?) - actually they both have HIGH
        // But for equal priority, earlier deadline wins.
        // Let's make "low" have an earlier deadline.
        Task lowEarlier = new Task.Builder("Low Earlier")
                .priority(Priority.LOW)
                .deadline(LocalDateTime.now().plusDays(1))
                .build();
        Task highLater = new Task.Builder("High Later")
                .priority(Priority.HIGH)
                .deadline(LocalDateTime.now().plusDays(5))
                .build();
        
        manager.addTask(lowEarlier);
        manager.addTask(highLater);

        // Before update: highLater is polled first because HIGH > LOW
        assertEquals(highLater, manager.peekHighestPriority());

        // Update lowEarlier to HIGH. Now lowEarlier should be better than highLater (earlier deadline)
        manager.updatePriority(lowEarlier.getId(), Priority.HIGH);
        assertEquals(lowEarlier, manager.peekHighestPriority());
    }

    @Test
    @DisplayName("updatePriority() should throw when task not found")
    void updateNonExistentTaskTest() {
        assertThrows(NoSuchElementException.class, 
                () -> manager.updatePriority(UUID.randomUUID(), Priority.HIGH));
    }

    @Test
    @DisplayName("removeTask() should successfully remove existing task")
    void removeTaskTest() {
        Task t = new Task.Builder("T").build();
        manager.addTask(t);
        assertTrue(manager.removeTask(t.getId()));
        assertTrue(manager.isEmpty());
    }

    @Test
    @DisplayName("getAllTasksSorted() should return all tasks in order")
    void getAllTasksSortedTest() {
        Task low = new Task.Builder("L").priority(Priority.LOW).build();
        Task med = new Task.Builder("M").priority(Priority.MEDIUM).build();
        Task high = new Task.Builder("H").priority(Priority.HIGH).build();
        manager.addTask(low);
        manager.addTask(med);
        manager.addTask(high);

        List<Task> sorted = manager.getAllTasksSorted();
        assertEquals(3, sorted.size());
        assertEquals(high, sorted.get(0));
        assertEquals(med, sorted.get(1));
        assertEquals(low, sorted.get(2));
    }

    @Test
    @DisplayName("Edge Cases: Empty Heap")
    void emptyHeapTest() {
        assertNull(manager.getHighestPriorityTask());
        assertNull(manager.peekHighestPriority());
        assertEquals(0, manager.size());
        assertTrue(manager.isEmpty());
    }

    @Test
    @DisplayName("Edge Cases: Null values")
    void nullValueTest() {
        assertThrows(IllegalArgumentException.class, () -> manager.addTask(null));
    }
}
