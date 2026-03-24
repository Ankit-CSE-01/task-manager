package com.taskmanager.search;

import com.taskmanager.model.Task;

import java.util.*;

/**
 * Node in a Trie structure for fast prefix-based task searching.
 */
public class TrieNode {
    /** Maps a character to its corresponding child node. */
    private final Map<Character, TrieNode> children = new HashMap<>();

    /** True if this node represents the end of a valid word. */
    private boolean isEndOfWord = false;

    /** List of tasks whose name/description contains this word. */
    private final List<Task> tasks = new ArrayList<>();

    /** Numeric frequency of searches for this specific word (for ranking). */
    private int frequency = 0;

    protected Map<Character, TrieNode> getChildren() {
        return children;
    }

    protected boolean isEndOfWord() {
        return isEndOfWord;
    }

    protected void setEndOfWord(boolean endOfWord) {
        isEndOfWord = endOfWord;
    }

    protected List<Task> getTasks() {
        return tasks;
    }

    protected int getFrequency() {
        return frequency;
    }

    protected void incrementFrequency() {
        this.frequency++;
    }
}
