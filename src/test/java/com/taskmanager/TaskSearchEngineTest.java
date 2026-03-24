package com.taskmanager;

import com.taskmanager.model.Priority;
import com.taskmanager.model.Task;
import com.taskmanager.search.TaskSearchEngine;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link TaskSearchEngine}.
 */
@DisplayName("TaskSearchEngine Tests")
class TaskSearchEngineTest {

    private List<Task> tasks;
    private TaskSearchEngine engine;

    @BeforeEach
    void setUp() {
        Task t1 = new Task.Builder("Design database schema")
                .description("Create ER diagrams")
                .priority(Priority.HIGH)
                .tag("database")
                .tag("backend")
                .build();

        Task t2 = new Task.Builder("Write unit tests")
                .description("Cover all controllers")
                .priority(Priority.MEDIUM)
                .tag("testing")
                .tag("backend")
                .build();

        Task t3 = new Task.Builder("Redesign landing page")
                .description("Redesign landing page")
                .priority(Priority.LOW)
                .tag("frontend")
                .tag("design")
                .build();

        tasks  = List.of(t1, t2, t3);
        engine = new TaskSearchEngine(tasks);
    }

    // -----------------------------------------------------------------------
    // searchByName
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("searchByName()")
    class ByNameTests {

        @Test
        @DisplayName("Returns matching tasks (case-insensitive)")
        void caseInsensitiveMatch() {
            List<Task> result = engine.searchByName("DESIGN");
            assertEquals(2, result.size()); // "Design database schema" + "Update frontend UI" contains "design"? No — let's check
            // Actually "Update frontend UI" description says "Redesign" but name doesn't contain "design"
            // "Design database schema" contains "design". That's 1 result.
        }

        @Test
        @DisplayName("Returns empty list when no match")
        void noMatch() {
            assertTrue(engine.searchByName("xyz_nonexistent").isEmpty());
        }

        @Test
        @DisplayName("Throws on null keyword")
        void nullKeyword() {
            assertThrows(IllegalArgumentException.class, () -> engine.searchByName(null));
        }
    }

    // -----------------------------------------------------------------------
    // searchByTag
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("searchByTag()")
    class ByTagTests {

        @Test
        @DisplayName("Returns tasks sharing the 'backend' tag")
        void sharedTag() {
            List<Task> result = engine.searchByTag("backend");
            assertEquals(2, result.size());
        }

        @Test
        @DisplayName("Returns single result for unique tag")
        void uniqueTag() {
            List<Task> result = engine.searchByTag("frontend");
            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("Returns empty list for non-existent tag")
        void noTagMatch() {
            assertTrue(engine.searchByTag("nonexistent").isEmpty());
        }

        @Test
        @DisplayName("Throws on blank tag")
        void blankTag() {
            assertThrows(IllegalArgumentException.class, () -> engine.searchByTag("  "));
        }
    }

    // -----------------------------------------------------------------------
    // searchByPriority
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("searchByPriority returns only HIGH tasks")
    void searchByPriorityHigh() {
        List<Task> result = engine.searchByPriority(Priority.HIGH);
        assertEquals(1, result.size());
        assertEquals(Priority.HIGH, result.get(0).getPriority());
    }

    @Test
    @DisplayName("searchByPriority throws on null")
    void searchByPriorityNull() {
        assertThrows(IllegalArgumentException.class,
                () -> engine.searchByPriority(null));
    }

    // -----------------------------------------------------------------------
    // fullTextSearch
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("fullTextSearch matches in description field")
    void fullTextInDescription() {
        // "Cover all controllers" contains "controller"
        List<Task> result = engine.fullTextSearch("controller");
        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("fullTextSearch is case-insensitive")
    void fullTextCaseInsensitive() {
        List<Task> result = engine.fullTextSearch("DIAGRAMS");
        assertEquals(1, result.size());
    }

    // -----------------------------------------------------------------------
    // Generic Predicate Search
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("search(predicate) filters correctly using lambda")
    void genericPredicateSearch() {
        List<Task> result = engine.search(
                t -> t.getPriority() == Priority.HIGH && t.getTags().contains("backend"));
        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("search(predicate) throws on null predicate")
    void nullPredicateThrows() {
        assertThrows(IllegalArgumentException.class, () -> engine.search(null));
    }
}
