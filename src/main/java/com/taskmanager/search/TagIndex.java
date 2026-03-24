package com.taskmanager.search;

import com.taskmanager.model.Task;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Secondary index for fast task retrieval based on user-defined tags.
 */
public class TagIndex {

    /** Maps a tag to the set of tasks containing it. */
    private final Map<String, Set<Task>> tagToTasks = new HashMap<>();

    /**
     * Adds a tag to a task and indexes it.
     */
    public void addTag(Task task, String tag) {
        if (task == null || tag == null || tag.isBlank()) return;
        tagToTasks.computeIfAbsent(tag.trim().toLowerCase(), k -> new HashSet<>()).add(task);
    }

    /**
     * Removes a tag from a task and updates the index.
     */
    public void removeTag(Task task, String tag) {
        if (task == null || tag == null) return;
        Set<Task> tasks = tagToTasks.get(tag.trim().toLowerCase());
        if (tasks != null) {
            tasks.remove(task);
        }
    }

    /**
     * Searches for tasks matching a single tag.
     */
    public Set<Task> searchByTag(String tag) {
        if (tag == null) return Collections.emptySet();
        return Collections.unmodifiableSet(tagToTasks.getOrDefault(tag.trim().toLowerCase(), Collections.emptySet()));
    }

    /**
     * Searches for tasks matching a set of tags.
     *
     * @param tags tasks to search for
     * @param matchAll if true, returned tasks must have ALL specified tags; 
     *                 if false, any single tag match is sufficient.
     */
    public Set<Task> searchByTags(Set<String> tags, boolean matchAll) {
        if (tags == null || tags.isEmpty()) return Collections.emptySet();

        List<Set<Task>> matchLists = tags.stream()
                .map(String::toLowerCase)
                .map(t -> tagToTasks.getOrDefault(t, Collections.emptySet()))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());

        if (matchLists.isEmpty()) return Collections.emptySet();

        Set<Task> result = new HashSet<>(matchLists.get(0));
        for (int i = 1; i < matchLists.size(); i++) {
            if (matchAll) {
                result.retainAll(matchLists.get(i));
            } else {
                result.addAll(matchLists.get(i));
            }
        }
        return result;
    }
}
