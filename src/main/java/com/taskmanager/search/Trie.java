package com.taskmanager.search;

import com.taskmanager.model.Task;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Prefix-tree (Trie) for indexing and searching tasks by keywords.
 */
public class Trie {

    private final TrieNode root = new TrieNode();

    /**
     * Inserts a word and its associated task into the trie.
     * Complextiy: O(L) where L is the word length.
     */
    public void insert(String word, Task task) {
        if (word == null || word.isBlank() || task == null) return;
        TrieNode current = root;
        String lowercaseWord = word.toLowerCase();

        for (char c : lowercaseWord.toCharArray()) {
            current = current.getChildren().computeIfAbsent(c, k -> new TrieNode());
        }
        current.setEndOfWord(true);
        if (!current.getTasks().contains(task)) {
            current.getTasks().add(task);
        }
    }

    /**
     * Searches for tasks matching a specific prefix.
     * Complexity: O(L + S) where L is prefix length and S is number of descendant tasks.
     */
    public List<Task> search(String prefix) {
        if (prefix == null) return Collections.emptyList();
        TrieNode current = findNode(prefix.toLowerCase());
        if (current == null) return Collections.emptyList();

        // Increment frequency for ranking purposes
        current.incrementFrequency();

        Set<Task> resultTasks = new HashSet<>();
        findAllTasks(current, resultTasks);
        return new ArrayList<>(resultTasks);
    }

    /**
     * Returns matching tasks sorted by frequency and natural ordering.
     */
    public List<Task> searchWithRanking(String prefix) {
        if (prefix == null) return Collections.emptyList();
        TrieNode current = findNode(prefix.toLowerCase());
        if (current == null) return Collections.emptyList();

        current.incrementFrequency();

        Map<Task, Integer> taskFrequencyMap = new HashMap<>();
        findAllTasksWithFrequency(current, taskFrequencyMap);

        return taskFrequencyMap.keySet().stream()
                .sorted(Comparator.comparing((Task t) -> taskFrequencyMap.get(t)).reversed()
                        .thenComparing(Comparator.naturalOrder()))
                .collect(Collectors.toList());
    }

    /**
     * Returns a list of autocomplete suggestions for a given prefix.
     */
    public List<String> getSuggestions(String prefix) {
        if (prefix == null) return Collections.emptyList();
        TrieNode current = findNode(prefix.toLowerCase());
        if (current == null) return Collections.emptyList();

        List<String> suggestions = new ArrayList<>();
        findAllSuggestions(current, prefix.toLowerCase(), suggestions);
        return suggestions;
    }

    /**
     * Removes a task from the indexing of a specific word.
     */
    public void delete(String word, Task task) {
        if (word == null || task == null) return;
        TrieNode current = findNode(word.toLowerCase());
        if (current != null) {
            current.getTasks().remove(task);
            if (current.getTasks().isEmpty()) {
                current.setEndOfWord(false);
            }
        }
    }

    /**
     * Fuzzy search based on Levenshtein distance.
     * Complexity: O(N * L) where N is nodes and L is max length.
     */
    public List<Task> fuzzySearch(String word, int maxDist) {
        if (word == null || maxDist < 0) return Collections.emptyList();
        String target = word.toLowerCase();
        Set<Task> resultTasks = new HashSet<>();

        // Initialize edit distance matrix row for root (empty prefix)
        int[] currentRow = new int[target.length() + 1];
        for (int i = 0; i < currentRow.length; i++) {
            currentRow[i] = i;
        }

        for (Map.Entry<Character, TrieNode> entry : root.getChildren().entrySet()) {
            searchRecursive(entry.getValue(), entry.getKey(), target, currentRow, resultTasks, maxDist);
        }
        return new ArrayList<>(resultTasks);
    }

    private void searchRecursive(TrieNode node, char character, String target, int[] prevRow, 
                               Set<Task> results, int maxDist) {
        int[] currentRow = new int[target.length() + 1];
        currentRow[0] = prevRow[0] + 1;

        for (int i = 1; i < currentRow.length; i++) {
            int insertDist = currentRow[i - 1] + 1;
            int deleteDist = prevRow[i] + 1;
            int replaceDist = (target.charAt(i - 1) == character) ? prevRow[i - 1] : prevRow[i - 1] + 1;
            currentRow[i] = Math.min(Math.min(insertDist, deleteDist), replaceDist);
        }

        if (currentRow[target.length()] <= maxDist && node.isEndOfWord()) {
            results.addAll(node.getTasks());
        }

        if (Arrays.stream(currentRow).min().getAsInt() <= maxDist) {
            for (Map.Entry<Character, TrieNode> entry : node.getChildren().entrySet()) {
                searchRecursive(entry.getValue(), entry.getKey(), target, currentRow, results, maxDist);
            }
        }
    }

    private TrieNode findNode(String prefix) {
        TrieNode current = root;
        for (char c : prefix.toCharArray()) {
            current = current.getChildren().get(c);
            if (current == null) return null;
        }
        return current;
    }

    private void findAllTasks(TrieNode node, Set<Task> results) {
        if (node.isEndOfWord()) {
            results.addAll(node.getTasks());
        }
        for (TrieNode child : node.getChildren().values()) {
            findAllTasks(child, results);
        }
    }

    private void findAllTasksWithFrequency(TrieNode node, Map<Task, Integer> freqMap) {
        if (node.isEndOfWord()) {
            for (Task t : node.getTasks()) {
                freqMap.merge(t, node.getFrequency(), (a, b) -> a + b);
            }
        }
        for (TrieNode child : node.getChildren().values()) {
            findAllTasksWithFrequency(child, freqMap);
        }
    }

    private void findAllSuggestions(TrieNode node, String prefix, List<String> suggestions) {
        if (node.isEndOfWord()) {
            suggestions.add(prefix);
        }
        for (Map.Entry<Character, TrieNode> entry : node.getChildren().entrySet()) {
            findAllSuggestions(entry.getValue(), prefix + entry.getKey(), suggestions);
        }
    }
}
