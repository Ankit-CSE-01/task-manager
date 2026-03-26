package com.taskmanager.ui;


import com.taskmanager.model.Priority;

import com.taskmanager.model.Task;
import com.taskmanager.model.User;
import com.taskmanager.service.TaskService;
import com.taskmanager.core.SmartAIService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;




import java.util.*;

@Component
public class TaskManagerCLI implements CommandLineRunner {
    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String BLUE = "\u001B[34m";
    private static final String CYAN = "\u001B[36m";
    private static final String BOLD = "\u001B[1m";




    private final TaskService taskService;
    private final SmartAIService aiService;
    private final Scanner scanner = new Scanner(System.in);
    
    // Mock user for CLI session
    private User currentUser;

    public TaskManagerCLI(TaskService taskService, SmartAIService aiService) {
        this.taskService = taskService;
        this.aiService = aiService;
    }

    @Override
    public void run(String... args) {
        this.currentUser = new User("admin", "password", Set.of());
        this.currentUser.setId(UUID.randomUUID());

        if (args.length > 0 && args[0].equals("--headless")) return;
        
        printBanner();
        while (true) {
            printMenu();
            String choice = scanner.nextLine().trim();
            if (choice.equals("0")) break;
            handleChoice(choice);
        }
    }

    private void printBanner() {
        System.out.println(BLUE + BOLD + "   ╔═══════════════════════════════════════╗" + RESET);
        System.out.println(BLUE + BOLD + "   ║       SMART TASK MANAGER PRO v2.0     ║" + RESET);
        System.out.println(BLUE + BOLD + "   ╚═══════════════════════════════════════╝" + RESET);
    }

    private void printMenu() {
        System.out.println("\n " + BOLD + "[1]" + RESET + " Add Task        " + BOLD + "[2]" + RESET + " View All       " + BOLD + "[3]" + RESET + " Search");
        System.out.println(" " + BOLD + "[4]" + RESET + " AI Prioritize   " + BOLD + "[5]" + RESET + " Prediction     " + BOLD + "[0]" + RESET + " Exit");
        System.out.print(CYAN + "\nChoice> " + RESET);
    }

    private void handleChoice(String choice) {
        switch (choice) {
            case "1" -> addTask();
            case "2" -> viewTasks(taskService.getAllTasks());
            case "3" -> searchTasks();
            case "4" -> viewTasks(aiService.prioritizeByContext(taskService.getAllTasks()));
            case "5" -> predictTime();
            default -> System.out.println(RED + "Invalid choice." + RESET);
        }
    }

    private void addTask() {
        String name = prompt("Name: ");
        Task task = new Task.Builder(name)
                .priority(Priority.HIGH)
                .build();
        taskService.addTask(task, currentUser);
        System.out.println(GREEN + "Task added!" + RESET);
    }

    private void viewTasks(List<Task> tasks) {
        System.out.println("\n" + BOLD + String.format("%-30s | %-10s | %-12s", "Task Name", "Priority", "Status") + RESET);
        tasks.forEach(t -> System.out.printf("%-30s | %-10s | %-12s\n", t.getName(), t.getPriority(), t.getStatus()));
    }

    private void searchTasks() {
        String query = prompt("Search: ");
        viewTasks(taskService.searchTasks(query));
    }

    private void predictTime() {
        int est = promptInt("Estimate (hours): ");
        double pred = aiService.predictHours(est, taskService.getAllTasks());
        System.out.printf(YELLOW + "AI Prediction: %.2f hours\n" + RESET, pred);
    }

    private String prompt(String m) {
        System.out.print("  " + m);
        return scanner.nextLine().trim();
    }

    private int promptInt(String m) {
        try { return Integer.parseInt(prompt(m)); } catch (Exception e) { return 0; }
    }
}
