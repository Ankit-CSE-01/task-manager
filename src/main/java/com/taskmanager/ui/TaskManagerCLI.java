package com.taskmanager.ui;

import com.taskmanager.analytics.TaskAnalytics;
import com.taskmanager.core.TaskManager;
import com.taskmanager.model.Priority;
import com.taskmanager.model.Task;
import com.taskmanager.search.TaskSearchEngine;
import com.taskmanager.storage.TaskStorage;

import java.io.IOException;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Interactive command-line interface for the Smart Task Manager.
 *
 * <p>Provides a text menu for creating, viewing, searching, updating and
 * deleting tasks. Persistence is handled via {@link TaskStorage} and analytics
 * via {@link TaskAnalytics}.</p>
 *
 * <h2>Launching</h2>
 * <pre>{@code
 * java -jar smart-task-manager.jar
 * }</pre>
 *
 * @author Smart Task Manager
 * @version 1.0
 */
public class TaskManagerCLI {

    private static final String DATA_FILE = "tasks.csv";
    private static final DateTimeFormatter DT_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final TaskManager   manager   = new TaskManager();
    private final TaskStorage   storage   = new TaskStorage(Paths.get(DATA_FILE));
    private final TaskAnalytics analytics = new TaskAnalytics();
    private final Scanner       scanner   = new Scanner(System.in);

    // -----------------------------------------------------------------------
    // Entry Point
    // -----------------------------------------------------------------------

    /**
     * Application entry point.
     *
     * @param args command-line arguments (not used)
     */
    public static void main(String[] args) {
        new TaskManagerCLI().run();
    }

    /**
     * Starts the main event loop of the CLI.
     */
    public void run() {
        loadFromDisk();
        printBanner();
        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            running = handleChoice(choice);
        }
        saveToDisk();
        System.out.println("Goodbye!");
    }

    // -----------------------------------------------------------------------
    // Menu Dispatch
    // -----------------------------------------------------------------------

    private boolean handleChoice(String choice) {
        switch (choice) {
            case "1"  -> createTask();
            case "2"  -> listAllTasks();
            case "3"  -> viewTask();
            case "4"  -> startTask();
            case "5"  -> completeTask();
            case "6"  -> deleteTask();
            case "7"  -> searchMenu();
            case "8"  -> showAnalytics();
            case "9"  -> saveToDisk();
            case "0"  -> { return false; }
            default   -> System.out.println("  [!] Invalid option, please try again.");
        }
        return true;
    }

    // -----------------------------------------------------------------------
    // Actions
    // -----------------------------------------------------------------------

    /** Guides the user through creating a new task. */
    private void createTask() {
        System.out.println("\n--- Create New Task ---");
        String name = prompt("Name: ");
        String desc = prompt("Description: ");
        Priority priority = choosePriority();
        LocalDateTime deadline = chooseDeadline();
        String tagsInput = prompt("Tags (comma-separated, or blank): ");
        int hours = promptInt("Estimated hours: ");

        Task.Builder builder = new Task.Builder(name)
                .description(desc)
                .priority(priority)
                .estimatedHours(hours);
        if (deadline != null) builder.deadline(deadline);
        for (String tag : tagsInput.split(",")) {
            String t = tag.trim();
            if (!t.isEmpty()) builder.tag(t);
        }
        Task task = manager.addTask(builder.build());
        System.out.println("  [✓] Task created: " + task.getId());
    }

    /** Lists all tasks with their key fields. */
    private void listAllTasks() {
        List<Task> tasks = manager.getAllTasks();
        if (tasks.isEmpty()) {
            System.out.println("\n  No tasks found.");
            return;
        }
        System.out.println("\n--- All Tasks ---");
        printTaskTable(tasks);
    }

    /** Shows full details for a single task. */
    private void viewTask() {
        UUID id = promptUUID("Task UUID: ");
        if (id == null) return;
        manager.getTask(id).ifPresentOrElse(
                t -> {
                    System.out.println("\n--- Task Detail ---");
                    System.out.println("  ID           : " + t.getId());
                    System.out.println("  Name         : " + t.getName());
                    System.out.println("  Description  : " + t.getDescription());
                    System.out.println("  Priority     : " + t.getPriority().getDisplayName());
                    System.out.println("  Status       : " + t.getStatus().getDisplayName());
                    System.out.println("  Deadline     : " + (t.getDeadline() != null ? t.getDeadline().format(DT_FMT) : "none"));
                    System.out.println("  Est. Hours   : " + t.getEstimatedHours());
                    System.out.println("  Tags         : " + t.getTags());
                    System.out.println("  Created At   : " + t.getCreatedAt().format(DT_FMT));
                },
                () -> System.out.println("  [!] Task not found.")
        );
    }

    /** Marks a task as IN_PROGRESS. */
    private void startTask() {
        UUID id = promptUUID("Task UUID to start: ");
        if (id == null) return;
        try {
            manager.startTask(id);
            System.out.println("  [✓] Task marked as In Progress.");
        } catch (Exception e) {
            System.out.println("  [!] " + e.getMessage());
        }
    }

    /** Marks a task as COMPLETED. */
    private void completeTask() {
        UUID id = promptUUID("Task UUID to complete: ");
        if (id == null) return;
        try {
            manager.completeTask(id);
            System.out.println("  [✓] Task marked as Completed.");
        } catch (Exception e) {
            System.out.println("  [!] " + e.getMessage());
        }
    }

    /** Deletes a task by UUID. */
    private void deleteTask() {
        UUID id = promptUUID("Task UUID to delete: ");
        if (id == null) return;
        try {
            manager.removeTask(id);
            System.out.println("  [✓] Task deleted.");
        } catch (Exception e) {
            System.out.println("  [!] " + e.getMessage());
        }
    }

    /** Sub-menu for search operations. */
    private void searchMenu() {
        System.out.println("\n--- Search ---");
        System.out.println("  a) By name keyword");
        System.out.println("  b) By tag");
        System.out.println("  c) By priority");
        System.out.println("  d) Full-text search");
        String sub = prompt("Choice: ");
        TaskSearchEngine engine = new TaskSearchEngine(manager.getAllTasks());
        List<Task> results;
        switch (sub.toLowerCase()) {
            case "a" -> results = engine.searchByName(prompt("Keyword: "));
            case "b" -> results = engine.searchByTag(prompt("Tag: "));
            case "c" -> results = engine.searchByPriority(choosePriority());
            case "d" -> results = engine.fullTextSearch(prompt("Keyword: "));
            default  -> { System.out.println("  [!] Invalid option."); return; }
        }
        if (results.isEmpty()) System.out.println("  No matching tasks.");
        else printTaskTable(results);
    }

    /** Prints the analytics report. */
    private void showAnalytics() {
        System.out.println(analytics.generateReport(manager.getAllTasks()));
    }

    // -----------------------------------------------------------------------
    // Persistence
    // -----------------------------------------------------------------------

    private void saveToDisk() {
        try {
            storage.saveTasks(manager.getAllTasks());
            System.out.println("  [✓] Tasks saved to " + DATA_FILE);
        } catch (IOException e) {
            System.out.println("  [!] Failed to save: " + e.getMessage());
        }
    }

    private void loadFromDisk() {
        try {
            List<Task> loaded = storage.loadTasks();
            loaded.forEach(manager::addTask);
            System.out.println("  Loaded " + loaded.size() + " task(s) from disk.");
        } catch (IOException e) {
            System.out.println("  [!] Could not load existing tasks: " + e.getMessage());
        }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private void printBanner() {
        System.out.println("===========================================");
        System.out.println("       Smart Task Manager v1.0            ");
        System.out.println("===========================================");
    }

    private void printMenu() {
        System.out.println("\n--- Main Menu ---");
        System.out.println("  1. Create task");
        System.out.println("  2. List all tasks");
        System.out.println("  3. View task detail");
        System.out.println("  4. Start task");
        System.out.println("  5. Complete task");
        System.out.println("  6. Delete task");
        System.out.println("  7. Search");
        System.out.println("  8. Analytics report");
        System.out.println("  9. Save to disk");
        System.out.println("  0. Exit");
        System.out.print("Choice: ");
    }

    private void printTaskTable(List<Task> tasks) {
        System.out.printf("%-36s %-25s %-8s %-12s %-18s%n",
                "ID", "Name", "Priority", "Status", "Deadline");
        System.out.println("-".repeat(105));
        for (Task t : tasks) {
            System.out.printf("%-36s %-25s %-8s %-12s %-18s%n",
                    t.getId(),
                    truncate(t.getName(), 24),
                    t.getPriority().getDisplayName(),
                    t.getStatus().getDisplayName(),
                    t.getDeadline() != null ? t.getDeadline().format(DT_FMT) : "—");
        }
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private String prompt(String message) {
        System.out.print("  " + message);
        return scanner.nextLine().trim();
    }

    private int promptInt(String message) {
        while (true) {
            try {
                return Integer.parseInt(prompt(message));
            } catch (NumberFormatException e) {
                System.out.println("  [!] Please enter a valid integer.");
            }
        }
    }

    private UUID promptUUID(String message) {
        try {
            return UUID.fromString(prompt(message));
        } catch (IllegalArgumentException e) {
            System.out.println("  [!] Invalid UUID format.");
            return null;
        }
    }

    private Priority choosePriority() {
        System.out.println("  Priority — 1) HIGH  2) MEDIUM  3) LOW");
        String p = prompt("Choice [default=MEDIUM]: ");
        return switch (p) {
            case "1" -> Priority.HIGH;
            case "3" -> Priority.LOW;
            default  -> Priority.MEDIUM;
        };
    }

    private LocalDateTime chooseDeadline() {
        String input = prompt("Deadline (yyyy-MM-dd HH:mm, or blank for none): ");
        if (input.isEmpty()) return null;
        try {
            return LocalDateTime.parse(input, DT_FMT);
        } catch (DateTimeParseException e) {
            System.out.println("  [!] Invalid date format — deadline skipped.");
            return null;
        }
    }
}
