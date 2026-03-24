package com.taskmanager.search;

import com.taskmanager.model.Task;

import java.util.*;
import java.util.stream.Collectors;

/**
 * High-level service that provides a unified search experience.
 *
 * <p>It manages separate tries for name and description indexing,
 * a tag index, and an LRU cache for frequent search terms.</p>
 */
public class SearchService {

    private final Trie nameTrie = new Trie();
    private final Trie descriptionTrie = new Trie();
    private final TagIndex tagIndex = new TagIndex();

    /** Maximum capacity for the LRU search cache. */
    private static final int CACHE_CAPACITY = 100;

    /** LRU cache for frequent search terms to improve response times for repeat queries. */
    private final Map<String, List<Task>> searchCache = new LinkedHashMap<>(CACHE_CAPACITY, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<Task>> eldest) {
            return size() > CACHE_CAPACITY;
        }
    };

    /**
     * Indexes a task into both tries and the tag index.
     */
    public void indexTask(Task task) {
        if (task == null) return;

        // Index name words
        tokenizer(task.getName()).forEach(word -> nameTrie.insert(word, task));

        // Index description words
        tokenizer(task.getDescription()).forEach(word -> descriptionTrie.insert(word, task));

        // Index tags
        task.getTags().forEach(tag -> tagIndex.addTag(task, tag));

        // Clear cache on new indexing
        searchCache.clear();
    }

    /**
     * Searches for tasks matching a query in the name or description.
     */
    public List<Task> search(String query) {
        if (query == null || query.isBlank()) return Collections.emptyList();
        String normalized = query.trim().toLowerCase();

        // Check cache
        if (searchCache.containsKey(normalized)) {
            return searchCache.get(normalized);
        }

        Set<Task> results = new HashSet<>();
        results.addAll(nameTrie.search(normalized));
        results.addAll(descriptionTrie.search(normalized));

        List<Task> resultList = results.stream()
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.toList());

        // Update cache
        searchCache.put(normalized, resultList);
        return resultList;
    }

    /**
     * Searches for tasks matching a query with ranking and fuzzy options.
     */
    public List<Task> advancedSearch(String query, boolean ranking, int maxFuzzyDist) {
        if (query == null || query.isBlank()) return Collections.emptyList();
        String normalized = query.trim().toLowerCase();

        Set<Task> results = new HashSet<>();
        if (ranking) {
            results.addAll(nameTrie.searchWithRanking(normalized));
            results.addAll(descriptionTrie.searchWithRanking(normalized));
        } else {
            results.addAll(nameTrie.search(normalized));
            results.addAll(descriptionTrie.search(normalized));
        }

        if (maxFuzzyDist > 0) {
            results.addAll(nameTrie.fuzzySearch(normalized, maxFuzzyDist));
            results.addAll(descriptionTrie.fuzzySearch(normalized, maxFuzzyDist));
        }

        return new ArrayList<>(results);
    }

    /**
     * Returns tag-based search results.
     */
    public Set<Task> searchByTag(String tag) {
        return tagIndex.searchByTag(tag);
    }

    private List<String> tokenizer(String input) {
        if (input == null) return Collections.emptyList();
        return Arrays.asList(input.split("\\P{L}+")); // Split by non-letter characters
    }
}
