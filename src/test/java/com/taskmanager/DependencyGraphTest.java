package com.taskmanager;

import com.taskmanager.core.DependencyGraph;
import com.taskmanager.model.Task;
import org.junit.jupiter.api.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("DependencyGraph Tests")
class DependencyGraphTest {

    private DependencyGraph graph;
    private Task t1;
    private Task t2;
    private Task t3;
    private Task t4;

    @BeforeEach
    void setUp() {
        graph = new DependencyGraph();
        t1 = new Task.Builder("Task 1").build();
        t2 = new Task.Builder("Task 2").build();
        t3 = new Task.Builder("Task 3").build();
        t4 = new Task.Builder("Task 4").build();
        
        graph.addTask(t1);
        graph.addTask(t2);
        graph.addTask(t3);
        graph.addTask(t4);
    }

    @Test
    @DisplayName("Simple linear dependency (t2 depends on t1)")
    void linearDependency() {
        // T2 -> T1 (T2 depends on T1)
        assertTrue(graph.addDependency(t2, t1));
        
        List<Task> deps = graph.getDependencies(t2);
        assertTrue(deps.contains(t1));
        
        List<Task> executionOrder = graph.getExecutionOrder();
        // Execution order should have T1 before T2
        int t1Idx = executionOrder.indexOf(t1);
        int t2Idx = executionOrder.indexOf(t2);
        assertTrue(t1Idx < t2Idx, "Prerequisite T1 must come before T2 in execution order");
    }

    @Test
    @DisplayName("Detect and reject cycles (t1->t2, t2->t1)")
    void cycleDetection() {
        assertTrue(graph.addDependency(t1, t2));
        assertFalse(graph.addDependency(t2, t1), "Should not allow adding dependency that creates cycle");
        
        // Ensure the problematic dependency wasn't added
        assertTrue(graph.getDependencies(t2).isEmpty());
        assertFalse(graph.hasCycle());
    }

    @Test
    @DisplayName("Complex DAG with multiple paths")
    void complexDAG() {
        /*
           T4
           | \
           T2  T3
            \ /
             T1
           T1 has no dependencies
           T2, T3 depend on T1
           T4 depends on T2 and T3
        */
        assertTrue(graph.addDependency(t2, t1));
        assertTrue(graph.addDependency(t3, t1));
        assertTrue(graph.addDependency(t4, t2));
        assertTrue(graph.addDependency(t4, t3));
        
        assertFalse(graph.hasCycle());
        
        List<Task> order = graph.getExecutionOrder();
        assertEquals(4, order.size());
        
        // T1 must be first
        assertEquals(t1, order.get(0));
        // T4 must be last
        assertEquals(t4, order.get(3));
        
        // T2 and T3 in any order in between
        assertTrue(order.contains(t2) && order.contains(t3));
    }

    @Test
    @DisplayName("Dependency removal")
    void removalTest() {
        graph.addDependency(t2, t1);
        assertTrue(graph.removeDependency(t2, t1));
        assertTrue(graph.getDependencies(t2).isEmpty());
        assertTrue(graph.getDependents(t1).isEmpty());
    }

    @Test
    @DisplayName("Kosaraju's SCC discovery")
    void sccTest() {
        // Since we prevent cycles in addDependency, SCCs in our graph are always size 1.
        // However, I can still check if it returns one SCC per task.
        List<Set<Task>> sccs = graph.getStronglyConnectedComponents();
        assertEquals(4, sccs.size());
        
        // Let's test a case with 0 dependencies
        for (Set<Task> scc : sccs) {
            assertEquals(1, scc.size());
        }
    }

    @Test
    @DisplayName("DOT format generation")
    void dotExportTest() {
        graph.addDependency(t2, t1);
        String dot = graph.toDotFormat();
        
        assertTrue(dot.contains("digraph TaskDependencies"));
        assertTrue(dot.contains(t1.getId().toString()));
        assertTrue(dot.contains(t2.getId().toString()));
        assertTrue(dot.contains("depends on"));
    }

    @Test
    @DisplayName("Adding dependency with unregistered task throws")
    void unregisteredTaskThrows() {
        Task unregistered = new Task.Builder("Unregistered").build();
        assertThrows(IllegalArgumentException.class, () -> graph.addDependency(t1, unregistered));
    }
}
