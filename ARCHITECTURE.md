# Architecture Overview

The Smart Task Manager follows a **Modular Separation of Concerns (SoC)** approach, where business logic is strictly decoupled from the persistence and UI layers.

## 🏗️ System Diagram (Mermaid)

```mermaid
graph TD
    UI[TaskManagerCLI] -->|Menu Loop| Core[TaskManager]
    UI -->|Visualization| Analytics[AnalyticsEngine]
    
    Core -->|Adjacency List| Graph[DependencyGraph]
    Core -->|Scheduling Logic| Scheduler[Scheduler]
    Core -->|Search Index| SearchService[SearchService]
    
    SearchService -->|Prefix Tree| Trie[Trie.java]
    SearchService -->|Keyword Map| TagIndex[TagIndex.java]
    SearchService -->|Performance| LRUCache[LinkedHashMap Cache]
    
    Graph -->|Order| Kahn[Kahn's Algo]
    Graph -->|Cycle Detect| DFS[DFS/Kosaraju]
    
    Analytics -->|Time-Series| TreeMap[TreeMap Trends]
    Analytics -->|Bottlenecks| PQ[PriorityQueue Max-Heap]
    
    UI -->|Persistence| Storage[FilePersistence]
    Storage -->|JSON Serialization| Jackson[ObjectMapper with JavaTime]
    Storage -->|Threading| ScheduledExecutor[Auto-Save Timer]
    Storage -->|Integrity| FileLock[NIO FileChannel Locking]
    
    Storage -->|Reports| PDFBox[Apache PDFBox Export]
```

## 🧠 Key Data Structures & Algorithms

### 1. Unified Search Service
-   **Trie (Prefix Tree)**: Provides $O(L)$ insertion and lookup, where $L$ is word length.
-   **Levenshtein Distance**: Dynamic programming approach used for fuzzy matching.
-   **Frequency Ranking**: Each TrieNode tracks "hits", allowing the search to prioritize frequently accessed terms.

### 2. Dependency Resolution
-   **Topological Sort (Kahn's)**: Calculates task execution order by iteratively removing nodes with zero in-degree—ideal for project planning.
-   **Critical Path Method (CPM)**: Dynamic programming combined with graph traversal to find the longest path of dependent tasks, marking them as critical (zero slack).

### 3. Predictive Analytics
-   **Moving Average Distribution**: Analyzes the ratio of $\text{Actual Hours} / \text{Estimated Hours}$ to calibrate time predictions.
-   **Activity Trends**: Leverages `java.util.TreeMap` for efficient range-based queries of task creation and completion dates.

### 4. Thread-Safe Task Management
-   **Max-Heap (PriorityQueue)**: Used in the task manager to maintain tasks sorted by priority ($O(\log N)$ extraction).
-   **Synchronized Contexts**: All core manager methods are locked to prevent race conditions during heavy concurrent access.
