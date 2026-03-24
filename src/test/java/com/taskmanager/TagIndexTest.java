package com.taskmanager;

import com.taskmanager.model.Task;
import com.taskmanager.search.TagIndex;
import org.junit.jupiter.api.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("TagIndex Core Tests")
class TagIndexTest {

    private TagIndex tagIndex;
    private Task t1;
    private Task t2;

    @BeforeEach
    void setUp() {
        tagIndex = new TagIndex();
        t1 = new Task.Builder("Task 1").build();
        t2 = new Task.Builder("Task 2").build();
    }

    @Test
    @DisplayName("addTag() and searchByTag() test")
    void addTagAndSearchTest() {
        tagIndex.addTag(t1, "backend");
        tagIndex.addTag(t2, "backend");
        tagIndex.addTag(t1, "database");

        Set<Task> backendTasks = tagIndex.searchByTag("backend");
        assertEquals(2, backendTasks.size());
        assertTrue(backendTasks.contains(t1) && backendTasks.contains(t2));

        Set<Task> databaseTasks = tagIndex.searchByTag("database");
        assertEquals(1, databaseTasks.size());
        assertTrue(databaseTasks.contains(t1));
    }

    @Test
    @DisplayName("searchByTags() with matchAll=true")
    void searchByTagsMatchAllTest() {
        tagIndex.addTag(t1, "tag1");
        tagIndex.addTag(t1, "tag2");
        tagIndex.addTag(t2, "tag1");

        Set<String> queryTags = Set.of("tag1", "tag2");
        Set<Task> results = tagIndex.searchByTags(queryTags, true);
        
        assertEquals(1, results.size());
        assertTrue(results.contains(t1));
        assertFalse(results.contains(t2));
    }

    @Test
    @DisplayName("searchByTags() with matchAll=false")
    void searchByTagsMatchAnyTest() {
        tagIndex.addTag(t1, "tag1");
        tagIndex.addTag(t2, "tag2");

        Set<String> queryTags = Set.of("tag1", "tag2");
        Set<Task> results = tagIndex.searchByTags(queryTags, false);

        assertEquals(2, results.size());
        assertTrue(results.contains(t1) && results.contains(t2));
    }

    @Test
    @DisplayName("removeTag() updates index correctly")
    void removeTagTest() {
        tagIndex.addTag(t1, "tag");
        tagIndex.removeTag(t1, "tag");
        assertTrue(tagIndex.searchByTag("tag").isEmpty());
    }
}
