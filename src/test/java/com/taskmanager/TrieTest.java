package com.taskmanager;

import com.taskmanager.model.Task;
import com.taskmanager.search.Trie;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Trie Core Tests")
class TrieTest {

    private Trie trie;
    private Task t1;
    private Task t2;

    @BeforeEach
    void setUp() {
        trie = new Trie();
        t1 = new Task.Builder("Implement Search").build();
        t2 = new Task.Builder("Search bug fix").build();
    }

    @Test
    @DisplayName("insert() and search() should work correctly")
    void insertionAndSearchTest() {
        trie.insert("Search", t1);
        trie.insert("Search", t2);
        
        List<Task> results = trie.search("Search");
        assertEquals(2, results.size());
        assertTrue(results.contains(t1));
        assertTrue(results.contains(t2));
    }

    @Test
    @DisplayName("Prefix search should return matching tasks")
    void prefixSearchTest() {
        trie.insert("Searching", t1);
        trie.insert("Search", t2);
        
        List<Task> results = trie.search("Search");
        assertEquals(2, results.size(), "Prefix 'Search' should return both tasks");
    }

    @Test
    @DisplayName("Case-insensitivity search")
    void caseInsensitiveSearch() {
        trie.insert("SEARCH", t1);
        List<Task> result = trie.search("search");
        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("Ranking test (searchWithRanking)")
    void rankingTest() {
        trie.insert("apple", t1);
        trie.insert("apple", t2);
        
        // Search twice to increment frequency
        trie.search("apple");
        trie.search("apple");
        
        List<Task> ranked = trie.searchWithRanking("apple");
        assertEquals(2, ranked.size());
    }

    @Test
    @DisplayName("getSuggestions() test")
    void autocompleteSuggestionsTest() {
        trie.insert("app", t1);
        trie.insert("apple", t1);
        trie.insert("apply", t1);
        trie.insert("bat", t2);
        
        List<String> suggestions = trie.getSuggestions("app");
        assertEquals(3, suggestions.size());
        assertTrue(suggestions.contains("app"));
        assertTrue(suggestions.contains("apple"));
        assertTrue(suggestions.contains("apply"));
    }

    @Test
    @DisplayName("delete() task from trie")
    void deletionTest() {
        trie.insert("test", t1);
        trie.delete("test", t1);
        assertTrue(trie.search("test").isEmpty());
    }

    @Test
    @DisplayName("Fuzzy search with Levenshtein distance 1")
    void fuzzySearchTest() {
        trie.insert("database", t1);
        
        // typo 'datbase' with 1 deletion
        List<Task> results = trie.fuzzySearch("datbase", 1);
        assertEquals(1, results.size());
        assertTrue(results.contains(t1));
    }

    @Test
    @DisplayName("Fuzzy search with distance 2")
    void fuzzySearchDist2() {
        trie.insert("searchable", t1);
        // 'sarchabl' with 2 deletions
        List<Task> results = trie.fuzzySearch("sarchabl", 2);
        assertEquals(1, results.size());
        assertTrue(results.contains(t1));
    }
}
