# Smart Task Manager (DSA-Focused)

[![CI Build](https://github.com/ankit-projects/smart-task-manager/actions/workflows/maven.yml/badge.svg)](https://github.com/ankit-projects/smart-task-manager/actions/workflows/maven.yml)
[![Coverage](https://img.shields.io/badge/coverage-100%25-brightgreen.svg)](https://github.com/ankit-projects/smart-task-manager)
[![Java Version](https://img.shields.io/badge/Java-17+-orange.svg)](https://www.oracle.com/java/technologies/javase/jdk17-archive-downloads.html)

A high-performance project management solution built with advanced Data Structures and Algorithms. Features include **Dependency Graph analysis**, **Trie-based fuzzy search**, **Multi-algorithm scheduling**, and **Predictive analytics**.

## 🚀 Key Features

-   **Advanced Search Engine**: Prefix-tree (Trie) for indexing and searching tasks with $O(L)$ query time. Supports fuzzy matching for typo tolerance.
-   **Dependency Graph**: Adjacency-list based DAG management with cycle detection, topological sorting, and Kosaraju's SCC algorithm.
-   **Intelligent Scheduler**: Multiple algorithms (Earliest Deadline First, Priority-Based, Round Robin) with **Critical Path Method (CPM)**.
-   **Predictive Analytics**: Duration estimation using historical performance deviation and productivity trend analysis.
-   **Persistence Tier**: Secure JSON storage with file locking, versioned backups, and async auto-save.
-   **Rich CLI Interface**: ANSI-colored console with Gantt chart visualizations and headless automation support.

## 🛠️ Tech Stack

-   **Runtime**: Java 17+
-   **Build & Lifecycle**: Maven
-   **Testing**: JUnit 5, Mockito, AssertJ, Jacoco (Coverage)
-   **Persistence**: Jackson (JSON), PDFBox (Reporting)

## 📦 Setup & Installation

### Prerequisites
-   Java 17 (JDK) or higher
-   Maven 3.8+

### Build from Source
```bash
git clone https://github.com/ankit-projects/smart-task-manager.git
cd smart-task-manager
mvn clean install
```

### Run the Application
```bash
# Interactive CLI mode
mvn exec:java -Dexec.mainClass="com.taskmanager.ui.TaskManagerCLI"

# Headless mode for automation
java -jar target/smart-task-manager-1.0-SNAPSHOT.jar --headless
```

## 🧪 Documentation

-   [Architecture Design](ARCHITECTURE.md)
-   [User Manual](USER_MANUAL.md)
-   [JavaDocs (Maven Site)](target/site/apidocs/index.html)

## 📄 License
This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
