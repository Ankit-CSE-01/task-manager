package com.taskmanager;

import com.taskmanager.model.Priority;
import com.taskmanager.model.Status;
import com.taskmanager.model.Task;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the {@link Task} domain class and its {@link Task.Builder}.
 */
@DisplayName("Task Model Tests")
class TaskTest {

    private static final LocalDateTime FUTURE = LocalDateTime.now().plusDays(7);

    // -----------------------------------------------------------------------
    // Builder Tests
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Builder")
    class BuilderTests {

        @Test
        @DisplayName("Creates task with all default values when only name supplied")
        void defaults() {
            Task task = new Task.Builder("Fix bug").build();

            assertNotNull(task.getId(),          "ID should be auto-generated");
            assertEquals("Fix bug", task.getName());
            assertEquals("", task.getDescription());
            assertEquals(Priority.MEDIUM, task.getPriority());
            assertEquals(Status.PENDING, task.getStatus());
            assertNull(task.getDeadline());
            assertTrue(task.getTags().isEmpty());
            assertEquals(0, task.getEstimatedHours());
            assertNotNull(task.getCreatedAt());
        }

        @Test
        @DisplayName("Builder respects all optional fields when explicitly set")
        void allFields() {
            UUID id = UUID.randomUUID();
            Set<String> tags = new HashSet<>(Set.of("backend", "api"));
            LocalDateTime created = LocalDateTime.now().minusDays(1);

            Task task = new Task.Builder("Deploy service")
                    .id(id)
                    .description("Deploy to prod")
                    .priority(Priority.HIGH)
                    .status(Status.IN_PROGRESS)
                    .deadline(FUTURE)
                    .tags(tags)
                    .estimatedHours(8)
                    .createdAt(created)
                    .build();

            assertEquals(id,            task.getId());
            assertEquals("Deploy to prod", task.getDescription());
            assertEquals(Priority.HIGH, task.getPriority());
            assertEquals(Status.IN_PROGRESS, task.getStatus());
            assertEquals(FUTURE, task.getDeadline());
            assertTrue(task.getTags().containsAll(Set.of("backend", "api")));
            assertEquals(8,     task.getEstimatedHours());
            assertEquals(created, task.getCreatedAt());
        }

        @Test
        @DisplayName("Builder trims name whitespace")
        void nameTrimmed() {
            Task task = new Task.Builder("  Write tests  ").build();
            assertEquals("Write tests", task.getName());
        }

        @Test
        @DisplayName("Builder throws when name is null")
        void nullNameThrows() {
            assertThrows(IllegalArgumentException.class, () -> new Task.Builder(null));
        }

        @Test
        @DisplayName("Builder throws when name is blank")
        void blankNameThrows() {
            assertThrows(IllegalArgumentException.class, () -> new Task.Builder("   "));
        }

        @Test
        @DisplayName("Builder throws when deadline is in the past")
        void pastDeadlineThrows() {
            LocalDateTime past = LocalDateTime.now().minusDays(1);
            Task.Builder b = new Task.Builder("Late task");
            assertThrows(IllegalArgumentException.class, () -> b.deadline(past));
        }

        @Test
        @DisplayName("Builder throws when estimatedHours is negative")
        void negativeHoursThrows() {
            Task.Builder b = new Task.Builder("Negative");
            assertThrows(IllegalArgumentException.class, () -> b.estimatedHours(-1));
        }

        @Test
        @DisplayName("Individual tag() is normalised to lowercase")
        void tagNormalised() {
            Task task = new Task.Builder("T").tag("BACKEND").build();
            assertTrue(task.getTags().contains("backend"));
        }
    }

    // -----------------------------------------------------------------------
    // Setter Validation Tests
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Setter Validation")
    class SetterValidationTests {

        private Task task;

        @BeforeEach
        void setUp() {
            task = new Task.Builder("Base task").build();
        }

        @Test
        @DisplayName("setName throws on blank input")
        void setNameBlank() {
            assertThrows(IllegalArgumentException.class, () -> task.setName("  "));
        }

        @Test
        @DisplayName("setPriority throws on null")
        void setPriorityNull() {
            assertThrows(IllegalArgumentException.class, () -> task.setPriority(null));
        }

        @Test
        @DisplayName("setStatus throws on null")
        void setStatusNull() {
            assertThrows(IllegalArgumentException.class, () -> task.setStatus(null));
        }

        @Test
        @DisplayName("setStatus throws when reopening a completed task")
        void cannotReopenCompleted() {
            task.setStatus(Status.COMPLETED);
            assertThrows(IllegalStateException.class,
                    () -> task.setStatus(Status.PENDING));
        }

        @Test
        @DisplayName("setDeadline accepts null (removes deadline)")
        void deadlineCanBeNull() {
            assertDoesNotThrow(() -> task.setDeadline(null));
            assertNull(task.getDeadline());
        }

        @Test
        @DisplayName("setDeadline throws when date is in the past")
        void deadlinePastThrows() {
            assertThrows(IllegalArgumentException.class,
                    () -> task.setDeadline(LocalDateTime.now().minusSeconds(1)));
        }

        @Test
        @DisplayName("setEstimatedHours throws when negative")
        void negativeHoursThrows() {
            assertThrows(IllegalArgumentException.class,
                    () -> task.setEstimatedHours(-5));
        }

        @Test
        @DisplayName("addTag normalises and stores tag")
        void addTag() {
            task.addTag("  Frontend  ");
            assertTrue(task.getTags().contains("frontend"));
        }

        @Test
        @DisplayName("removeTag removes existing tag")
        void removeTag() {
            task.addTag("devops");
            task.removeTag("devops");
            assertFalse(task.getTags().contains("devops"));
        }
    }

    // -----------------------------------------------------------------------
    // equals / hashCode Tests
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("equals and hashCode")
    class EqualityTests {

        @Test
        @DisplayName("Two Task objects with the same UUID are equal")
        void equalsBySameId() {
            UUID id = UUID.randomUUID();
            Task t1 = new Task.Builder("Task A").id(id).build();
            Task t2 = new Task.Builder("Task B").id(id).build();
            assertEquals(t1, t2);
            assertEquals(t1.hashCode(), t2.hashCode());
        }

        @Test
        @DisplayName("Two tasks with different UUIDs are not equal")
        void notEqualDifferentId() {
            Task t1 = new Task.Builder("Task A").build();
            Task t2 = new Task.Builder("Task A").build();
            assertNotEquals(t1, t2);
        }

        @Test
        @DisplayName("Task is equal to itself (reflexivity)")
        void reflexivity() {
            Task t = new Task.Builder("T").build();
            assertEquals(t, t);
        }

        @Test
        @DisplayName("Task is not equal to null")
        void notEqualNull() {
            Task t = new Task.Builder("T").build();
            assertNotEquals(null, t);
        }

        @Test
        @DisplayName("Tasks can be stored in a HashSet using UUID equality")
        void hashSetBehaviour() {
            UUID id = UUID.randomUUID();
            Task t1 = new Task.Builder("Task A").id(id).build();
            Task t2 = new Task.Builder("Task B").id(id).build();
            Set<Task> set = new HashSet<>();
            set.add(t1);
            set.add(t2);
            assertEquals(1, set.size(), "Duplicate UUID should not be added");
        }
    }

    // -----------------------------------------------------------------------
    // Comparable / Natural Ordering Tests
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Comparable (Natural Ordering)")
    class ComparableTests {

        @Test
        @DisplayName("HIGH priority task sorts before LOW priority task")
        void highBeforeLow() {
            Task high = new Task.Builder("H").priority(Priority.HIGH).build();
            Task low  = new Task.Builder("L").priority(Priority.LOW).build();
            assertTrue(high.compareTo(low) < 0, "HIGH should sort before LOW");
        }

        @Test
        @DisplayName("Same priority: earlier deadline sorts first")
        void earlierDeadlineFirst() {
            Task sooner = new Task.Builder("A")
                    .priority(Priority.MEDIUM)
                    .deadline(LocalDateTime.now().plusDays(1))
                    .build();
            Task later = new Task.Builder("B")
                    .priority(Priority.MEDIUM)
                    .deadline(LocalDateTime.now().plusDays(5))
                    .build();
            assertTrue(sooner.compareTo(later) < 0);
        }

        @Test
        @DisplayName("Task without deadline sorts after task with deadline")
        void noDeadlineSortsLast() {
            Task withDeadline = new Task.Builder("A")
                    .priority(Priority.MEDIUM)
                    .deadline(FUTURE)
                    .build();
            Task noDeadline = new Task.Builder("B")
                    .priority(Priority.MEDIUM)
                    .build();
            assertTrue(withDeadline.compareTo(noDeadline) < 0);
        }

        @Test
        @DisplayName("Sorted list of tasks respects priority-then-deadline order")
        void sortedList() {
            Task low   = new Task.Builder("Low").priority(Priority.LOW).build();
            Task high  = new Task.Builder("High").priority(Priority.HIGH).build();
            Task medA  = new Task.Builder("MedA").priority(Priority.MEDIUM).deadline(FUTURE).build();
            Task medB  = new Task.Builder("MedB").priority(Priority.MEDIUM).deadline(FUTURE.plusDays(3)).build();

            List<Task> tasks = new ArrayList<>(List.of(low, medB, high, medA));
            Collections.sort(tasks);

            assertEquals(high, tasks.get(0),  "HIGH first");
            assertEquals(medA, tasks.get(1),  "Earlier deadline second");
            assertEquals(medB, tasks.get(2),  "Later deadline third");
            assertEquals(low,  tasks.get(3),  "LOW last");
        }
    }

    // -----------------------------------------------------------------------
    // getTags Immutability
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("getTags() returns an unmodifiable view")
    void tagsUnmodifiable() {
        Task task = new Task.Builder("T").tag("test").build();
        assertThrows(UnsupportedOperationException.class,
                () -> task.getTags().add("extra"));
    }

    // -----------------------------------------------------------------------
    // Parameterised Tests
    // -----------------------------------------------------------------------

    @ParameterizedTest(name = "estimatedHours={0} is valid")
    @ValueSource(ints = {0, 1, 10, 100, 500})
    @DisplayName("Valid estimated hours are accepted")
    void validEstimatedHours(int hours) {
        assertDoesNotThrow(() -> new Task.Builder("T").estimatedHours(hours).build());
    }
}
