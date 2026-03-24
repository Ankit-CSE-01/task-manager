package com.taskmanager.core;

import com.taskmanager.model.Task;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages task dependencies using a directed graph.
 *
 * <p>The graph is represented as an adjacency list where the key is a dependent task
 * and the values are its prerequisite tasks (those it depends on).</p>
 */
public class DependencyGraph {

    /** Maps a task to the set of tasks it depends on (prerequisites). */
    private final Map<Task, Set<Task>> adjacencyList;

    /** Maps a task to the set of tasks that depend on it (reverse index). */
    private final Map<Task, Set<Task>> reverseAdjacencyList;

    /** The set of all tasks known to the graph. */
    private final Set<Task> nodes;

    private enum State { UNVISITED, VISITING, VISITED }

    /**
     * Constructs an empty dependency graph.
     */
    public DependencyGraph() {
        this.adjacencyList = new HashMap<>();
        this.reverseAdjacencyList = new HashMap<>();
        this.nodes = new HashSet<>();
    }

    /**
     * Registers a task with the graph.
     *
     * @param task the task to register
     */
    public void addTask(Task task) {
        if (task != null) {
            nodes.add(task);
            adjacencyList.putIfAbsent(task, new HashSet<>());
            reverseAdjacencyList.putIfAbsent(task, new HashSet<>());
        }
    }

    /**
     * Adds a dependency between two tasks.
     *
     * @param task the dependent task (depends on dependsOn)
     * @param dependsOn the prerequisite task
     * @return true if added successfully, false if it creates a cycle
     * @throws IllegalArgumentException if either task is not registered or null
     */
    public boolean addDependency(Task task, Task dependsOn) {
        if (task == null || dependsOn == null) {
            throw new IllegalArgumentException("Tasks must not be null.");
        }
        if (!nodes.contains(task) || !nodes.contains(dependsOn)) {
            throw new IllegalArgumentException("Both tasks must be registered in the graph first.");
        }
        if (task.equals(dependsOn)) {
            return false; // Self-loop is a cycle
        }

        // Tentatively add
        adjacencyList.get(task).add(dependsOn);
        reverseAdjacencyList.get(dependsOn).add(task);

        if (hasCycle()) {
            // Roll back
            removeDependency(task, dependsOn);
            return false;
        }

        return true;
    }

    /**
     * Removes a dependency between two tasks.
     *
     * @param task the dependent task
     * @param dependsOn the prerequisite task
     * @return true if the dependency was present and removed
     */
    public boolean removeDependency(Task task, Task dependsOn) {
        if (task == null || dependsOn == null) return false;
        
        Set<Task> prerequisites = adjacencyList.get(task);
        if (prerequisites != null && prerequisites.remove(dependsOn)) {
            reverseAdjacencyList.get(dependsOn).remove(task);
            return true;
        }
        return false;
    }

    /**
     * Returns a list of prerequisites for a given task.
     *
     * @param task the task to query
     * @return list of tasks this task depends on
     */
    public List<Task> getDependencies(Task task) {
        Set<Task> deps = adjacencyList.get(task);
        return deps == null ? Collections.emptyList() : new ArrayList<>(deps);
    }

    /**
     * Returns a list of tasks that depend on the given task.
     *
     * @param task the prerequisite task
     * @return list of tasks depending on this task
     */
    public List<Task> getDependents(Task task) {
        Set<Task> deps = reverseAdjacencyList.get(task);
        return deps == null ? Collections.emptyList() : new ArrayList<>(deps);
    }

    /**
     * Detects if there are any cycles in the dependency graph using DFS with 3 states.
     *
     * @return true if a cycle exists
     */
    public boolean hasCycle() {
        Map<Task, State> states = new HashMap<>();
        for (Task task : nodes) {
            states.put(task, State.UNVISITED);
        }

        for (Task task : nodes) {
            if (states.get(task) == State.UNVISITED) {
                if (checkCycleDFS(task, states)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean checkCycleDFS(Task u, Map<Task, State> states) {
        states.put(u, State.VISITING);

        for (Task v : adjacencyList.getOrDefault(u, Collections.emptySet())) {
            State vState = states.get(v);
            if (vState == State.VISITING) {
                return true; // Back edge detected
            }
            if (vState == State.UNVISITED) {
                if (checkCycleDFS(v, states)) {
                    return true;
                }
            }
        }

        states.put(u, State.VISITED);
        return false;
    }

    /**
     * Computes a valid execution order for all tasks in the graph using Kahn's algorithm.
     *
     * @return a list of tasks in topological order
     * @throws IllegalStateException if a cycle is detected
     */
    public List<Task> topologicalSort() {
        Map<Task, Integer> inDegree = new HashMap<>();
        for (Task task : nodes) {
            // In our graph, edges go Dependent -> Prerequisite (A -> B means A depends on B)
            // For topological sort (execution order), we want Prerequisites before Dependents.
            // So we use the reverseAdjacencyList (Prerequisite -> list of Dependents)
            // and in-degree counts prerequisites.
            inDegree.put(task, adjacencyList.getOrDefault(task, Collections.emptySet()).size());
        }

        Queue<Task> queue = new LinkedList<>();
        for (Task task : nodes) {
            if (inDegree.get(task) == 0) {
                queue.add(task);
            }
        }

        List<Task> result = new ArrayList<>();
        while (!queue.isEmpty()) {
            Task u = queue.poll();
            result.add(u);

            for (Task v : reverseAdjacencyList.getOrDefault(u, Collections.emptySet())) {
                int newDegree = inDegree.get(v) - 1;
                inDegree.put(v, newDegree);
                if (newDegree == 0) {
                    queue.add(v);
                }
            }
        }

        if (result.size() != nodes.size()) {
            throw new IllegalStateException("Graph contains a cycle; execution order is impossible.");
        }

        return result;
    }

    /**
     * Returns the execution order of tasks. Synonym for topologicalSort().
     *
     * @return a sorted list of tasks
     * @throws IllegalStateException if a cycle exists
     */
    public List<Task> getExecutionOrder() {
        return topologicalSort();
    }

    /**
     * Finds Strongly Connected Components using Kosaraju's algorithm.
     *
     * @return a list of sets, where each set is an SCC
     */
    public List<Set<Task>> getStronglyConnectedComponents() {
        Stack<Task> finishStack = new Stack<>();
        Set<Task> visited = new HashSet<>();

        // Phase 1: DFS to get finish times
        for (Task task : nodes) {
            if (!visited.contains(task)) {
                fillOrderDFS(task, visited, finishStack);
            }
        }

        // Phase 2: Transpose graph (already have reverseAdjacencyList)
        // Phase 3: DFS on transposed graph in order of finish times
        List<Set<Task>> sccs = new ArrayList<>();
        visited.clear();
        while (!finishStack.isEmpty()) {
            Task u = finishStack.pop();
            if (!visited.contains(u)) {
                Set<Task> scc = new HashSet<>();
                dfsOnReverse(u, visited, scc);
                sccs.add(scc);
            }
        }

        return sccs;
    }

    private void fillOrderDFS(Task u, Set<Task> visited, Stack<Task> stack) {
        visited.add(u);
        for (Task v : adjacencyList.getOrDefault(u, Collections.emptySet())) {
            if (!visited.contains(v)) {
                fillOrderDFS(v, visited, stack);
            }
        }
        stack.push(u);
    }

    private void dfsOnReverse(Task u, Set<Task> visited, Set<Task> scc) {
        visited.add(u);
        scc.add(u);
        for (Task v : reverseAdjacencyList.getOrDefault(u, Collections.emptySet())) {
            if (!visited.contains(v)) {
                dfsOnReverse(v, visited, scc);
            }
        }
    }

    /**
     * Exports the dependency graph in DOT format.
     *
     * @return DOT representation string
     */
    public String toDotFormat() {
        StringBuilder sb = new StringBuilder();
        sb.append("digraph TaskDependencies {\n");
        sb.append("  rankdir=LR;\n");
        sb.append("  node [shape=box, style=filled, fillcolor=lightblue];\n\n");

        for (Task task : nodes) {
            String sanitizedName = task.getName().replace("\"", "\\\"");
            sb.append(String.format("  \"%s\" [label=\"%s\"];\n", task.getId(), sanitizedName));
        }

        sb.append("\n");

        for (Map.Entry<Task, Set<Task>> entry : adjacencyList.entrySet()) {
            Task dependent = entry.getKey();
            for (Task prerequisite : entry.getValue()) {
                // Dependency arrow from Dependent to Prerequisite
                sb.append(String.format("  \"%s\" -> \"%s\" [label=\"depends on\"];\n", 
                        dependent.getId(), prerequisite.getId()));
            }
        }

        sb.append("}\n");
        return sb.toString();
    }
}
