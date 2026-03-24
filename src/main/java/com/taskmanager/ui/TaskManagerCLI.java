package com.taskmanager.ui;

import com.taskmanager.analytics.AnalyticsEngine;
import com.taskmanager.core.DependencyGraph;
import com.taskmanager.core.Schedule;
import com.taskmanager.core.Scheduler;
import com.taskmanager.core.TaskManager;
import com.taskmanager.model.Priority;
import com.taskmanager.model.Status;
import com.taskmanager.model.Task;
import com.taskmanager.search.SearchService;
import com.taskmanager.storage.FilePersistence;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Advanced Console UI for the Smart Task Manager.
 */
public class TaskManagerCLI {

    // --- ANSI Colors ---
    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String BLUE = "\u001B[34m";
    private static final String CYAN = "\u001B[36m";
    private static final String BOLD = "\u001B[1m";

    private static final String DATA_FILE = "task_database.json";
    private static final String GRAPH_FILE = "dependency_graph.json";
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Logger LOGGER = Logger.getLogger(TaskManagerCLI.class.getName());

    private final TaskManager manager = new TaskManager();
    private final SearchService searchService = new SearchService();
    private final FilePersistence persistence = new FilePersistence();
    private final DependencyGraph dependencyGraph = new DependencyGraph();
    private final Scanner scanner = new Scanner(System.in);

    static {
        try {
            FileHandler fh = new FileHandler("app_log.txt", true);
            fh.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(fh);
        } catch (IOException e) {
            System.err.println("Could not initialize logging: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        TaskManagerCLI cli = new TaskManagerCLI();
        cli.handleArgs(args);
        cli.run();
    }

    private void handleArgs(String[] args) {
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--load") && i + 1 < args.length) {
                // Custom load path logic
                System.out.println("Loading custom data from: " + args[i+1]);
            } else if (args[i].equals("--headless")) {
                runHeadless();
                System.exit(0);
            }
        }
    }

    public void run() {
        loadData();
        printBanner();
        while (true) {
            printMenu();
            String choice = scanner.nextLine().trim();
            try {
                if (!handleChoice(choice)) break;
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "An error occurred in main loop", e);
                System.out.println(RED + "  [!] Error: " + e.getMessage() + RESET);
            }
        }
        saveData();
    }

    private boolean handleChoice(String choice) {
        switch (choice) {
            case "1" -> createTask();
            case "2" -> listTasks();
            case "3" -> setDependency();
            case "4" -> viewExecutionPlan();
            case "5" -> searchTasks();
            case "6" -> runScheduler();
            case "7" -> showAnalytics();
            case "8" -> exportMenu();
            case "0" -> { return false; }
            default -> System.out.println(YELLOW + "  Invalid option." + RESET);
        }
        return true;
    }

    // -----------------------------------------------------------------------
    // CLI Actions
    // -----------------------------------------------------------------------

    private void createTask() {
        System.out.println(CYAN + "\n--- Add New Task ---" + RESET);
        String name = prompt("Name: ");
        String desc = prompt("Description: ");
        Priority priority = choosePriority();
        LocalDateTime deadline = chooseDeadline();
        int hours = promptInt("Estimated Hours: ");

        Task task = new Task.Builder(name)
                .description(desc)
                .priority(priority)
                .estimatedHours(hours)
                .deadline(deadline)
                .build();
        
        manager.addTask(task);
        dependencyGraph.addTask(task);
        searchService.indexTask(task);
        System.out.println(GREEN + "  [✓] Task added successfully." + RESET);
    }

    private void listTasks() {
        List<Task> tasks = manager.getAllTasks();
        if (tasks.isEmpty()) {
            System.out.println(YELLOW + "No tasks available." + RESET);
            return;
        }
        printTaskTable(tasks.stream().sorted().toList());
    }

    private void setDependency() {
        System.out.println(CYAN + "\n--- Set Dependencies ---" + RESET);
        UUID depId = promptUUID("Dependent Task ID (UUID): ");
        UUID prId = promptUUID("Prerequisite Task ID (UUID): ");
        
        Optional<Task> dep = manager.getTask(depId);
        Optional<Task> pr = manager.getTask(prId);
        
        if (dep.isPresent() && pr.isPresent()) {
            if (dependencyGraph.addDependency(dep.get(), pr.get())) {
                System.out.println(GREEN + "  Dependency established!" + RESET);
            } else {
                System.out.println(RED + "  Failed: Cycle detected or already exists." + RESET);
            }
        } else {
            System.out.println(RED + "Tasks not found." + RESET);
        }
    }

    private void viewExecutionPlan() {
        System.out.println(CYAN + "\n--- Execution Order (Topological) ---" + RESET);
        try {
            List<Task> order = dependencyGraph.getExecutionOrder();
            for (int i = 0; i < order.size(); i++) {
                System.out.printf("  %d. %s [%s]%n", i + 1, order.get(i).getName(), order.get(i).getId());
            }
        } catch (IllegalStateException e) {
            System.out.println(RED + "Cannot calculate order: Cycle in graph." + RESET);
        }
    }

    private void searchTasks() {
        String query = prompt("Search query (autocomplete enabled): ");
        List<Task> results = searchService.search(query);
        if (results.isEmpty()) {
            System.out.println(YELLOW + "No matches found." + RESET);
        } else {
            printTaskTable(results);
        }
    }

    private void runScheduler() {
        System.out.println(CYAN + "\n--- Scheduler Results (Earliest Deadline First) ---" + RESET);
        Scheduler scheduler = new Scheduler(manager.getAllTasks(), dependencyGraph);
        Schedule schedule = scheduler.generateSchedule(Schedule.ScheduleType.DEADLINE_AWARE);
        
        printGanttChart(schedule);
    }

    private void showAnalytics() {
        AnalyticsEngine engine = new AnalyticsEngine(manager.getAllTasks());
        System.out.println(BOLD + "\n--- Productivity Dashboard ---" + RESET);
        System.out.println("Completion Velocity: " + String.format("%.2f", engine.calculateVelocity()) + " tasks/day");
        System.out.println(engine.generateASCIIChart(engine.dailyCreationTrend()));
    }

    private void exportMenu() {
        System.out.println("  1) PDF Report  2) Markdown Docs  3) CSV Spreadsheet");
        String choice = prompt("Select Format: ");
        try {
            switch (choice) {
                case "1" -> persistence.exportToPdf(manager.getAllTasks(), "report.pdf");
                case "2" -> persistence.exportToMarkdown(manager.getAllTasks(), "docs.md");
                case "3" -> persistence.saveTasks(manager.getAllTasks(), "data.csv");
                default -> System.out.println("Invalid format.");
            }
            System.out.println(GREEN + "  Done!" + RESET);
        } catch (IOException e) {
            System.out.println(RED + "Export failed: " + e.getMessage() + RESET);
        }
    }

    // -----------------------------------------------------------------------
    // UI Helpers & Visualizations
    // -----------------------------------------------------------------------

    private void printBanner() {
        System.out.println(BLUE + BOLD);
        System.out.println("  ╔═══════════════════════════════════════╗");
        System.out.println("  ║       SMART TASK MANAGER PRO v2.0     ║");
        System.out.println("  ╚═══════════════════════════════════════╝" + RESET);
    }

    private void printMenu() {
        System.out.println("\n" + BOLD + "[1]" + RESET + " Add Task        " + BOLD + "[2]" + RESET + " View Tasks      " + BOLD + "[3]" + RESET + " Dependencies");
        System.out.println(BOLD + "[4]" + RESET + " Execution Plan  " + BOLD + "[5]" + RESET + " Search          " + BOLD + "[6]" + RESET + " Run Scheduler");
        System.out.println(BOLD + "[7]" + RESET + " Analytics       " + BOLD + "[8]" + RESET + " Export          " + BOLD + "[0]" + RESET + " Save & Exit");
        System.out.print(BLUE + "\nChoice> " + RESET);
    }

    private void printTaskTable(List<Task> tasks) {
        System.out.println("\n" + BOLD + String.format("%-30s | %-10s | %-12s | %-15s", "Task Name", "Priority", "Status", "Deadline") + RESET);
        System.out.println("-".repeat(75));
        for (Task t : tasks) {
            String color = t.getDeadline() != null && t.getDeadline().isBefore(LocalDateTime.now()) && t.getStatus() != Status.COMPLETED ? RED : RESET;
            System.out.printf("%s%-30s | %-10s | %-12s | %-15s%n",
                    color, truncate(t.getName(), 29), t.getPriority(), t.getStatus(),
                    t.getDeadline() != null ? t.getDeadline().format(DT_FMT) : "—");
        }
        System.out.print(RESET);
    }

    private void printGanttChart(Schedule schedule) {
        System.out.println("\n" + BOLD + "Visual Timeline (Hours):" + RESET);
        long maxHours = schedule.getMetrics().totalDurationHours();
        for (Task t : schedule.getTaskOrder()) {
            Schedule.TaskTimeline tl = schedule.getTimelines().get(t);
            long start = java.time.Duration.between(LocalDateTime.now(), tl.start()).toHours();
            if (start < 0) start = 0;
            long dur = t.getEstimatedHours();
            
            System.out.printf("%-15s | %s%s%s%n", 
                truncate(t.getName(), 14), 
                " ".repeat((int)start), 
                GREEN + "█".repeat((int)dur) + RESET,
                " ".repeat(Math.max(0, (int)(maxHours - start - dur))));
        }
    }

    private void runHeadless() {
        loadData();
        Scheduler s = new Scheduler(manager.getAllTasks(), dependencyGraph);
        System.out.println("Automated Schedule Generated: " + s.estimateCompletionDate());
        saveData();
    }

    // -----------------------------------------------------------------------
    // Core Logic Glue
    // -----------------------------------------------------------------------

    private void loadData() {
        try {
            List<Task> loaded = persistence.loadTasks(DATA_FILE);
            loaded.forEach(t -> {
                manager.addTask(t);
                dependencyGraph.addTask(t);
                searchService.indexTask(t);
            });
            persistence.startAutoSave(manager.getAllTasks(), DATA_FILE, 5);
        } catch (Exception e) {
            System.out.println(YELLOW + "  [!] Initializing fresh database." + RESET);
        }
    }

    private void saveData() {
        try {
            persistence.saveTasks(manager.getAllTasks(), DATA_FILE);
            persistence.stopAutoSave();
            System.out.println(GREEN + "  Data persistent. Goodbye!" + RESET);
        } catch (IOException e) {
            System.out.println(RED + "  Critical Error: Could not save data!" + RESET);
        }
    }

    private String prompt(String m) { System.out.print("  " + m); return scanner.nextLine().trim(); }
    private int promptInt(String m) { 
        try { return Integer.parseInt(prompt(m)); } catch (Exception e) { return 0; }
    }
    private UUID promptUUID(String m) { 
        try { return UUID.fromString(prompt(m)); } catch (Exception e) { return null; }
    }
    private Priority choosePriority() {
        System.out.println("  1) High  2) Medium  3) Low");
        String p = prompt("Selection: ");
        return switch(p) { case "1" -> Priority.HIGH; case "3" -> Priority.LOW; default -> Priority.MEDIUM; };
    }
    private LocalDateTime chooseDeadline() {
        String d = prompt("Deadline (yyyy-MM-dd HH:mm or blank): ");
        try { return d.isEmpty() ? null : LocalDateTime.parse(d, DT_FMT); } catch (Exception e) { return null; }
    }
    private String truncate(String s, int n) { return s.length() > n ? s.substring(0, n-1) + "…" : s; }
}
