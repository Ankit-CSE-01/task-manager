package com.taskmanager.storage;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.taskmanager.core.DependencyGraph;
import com.taskmanager.model.Task;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Handles all file-based data persistence, backups, and exports.
 */
public class FilePersistence {

    private final ObjectMapper objectMapper;
    private final ScheduledExecutorService autoSaveExecutor = Executors.newSingleThreadScheduledExecutor();
    private static final String APP_VERSION = "1.0";

    public FilePersistence() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        // Prevent Jackson from closing the stream so the try-with-resources can manage it correctly with the FileLock
        this.objectMapper.getFactory().configure(com.fasterxml.jackson.core.JsonGenerator.Feature.AUTO_CLOSE_TARGET, false);
    }

    // -----------------------------------------------------------------------
    // JSON Persistence
    // -----------------------------------------------------------------------

    /**
     * Saves a list of tasks to a JSON file with safe file locking.
     */
    public void saveTasks(List<Task> tasks, String filename) throws IOException {
        File file = new File(filename);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            if (!parent.mkdirs()) throw new IOException("Could not create directories: " + parent);
        }
        if (parent != null && parent.exists() && !parent.canWrite()) {
            throw new IOException("No write permission for directory: " + parent);
        }

        try (FileOutputStream fos = new FileOutputStream(file);
             FileChannel channel = fos.getChannel();
             FileLock lock = channel.lock()) {
            
            Map<String, Object> wrapper = new HashMap<>();
            wrapper.put("version", APP_VERSION);
            wrapper.put("exportedAt", LocalDateTime.now().toString());
            wrapper.put("data", tasks);
            
            objectMapper.writeValue(fos, wrapper);
        }
    }

    /**
     * Loads tasks from a JSON file.
     */
    @SuppressWarnings("unchecked")
    public List<Task> loadTasks(String filename) throws IOException {
        File file = new File(filename);
        if (!file.exists()) return Collections.emptyList();

        Map<String, Object> wrapper = objectMapper.readValue(file, Map.class);
        List<Map<String, Object>> taskData = (List<Map<String, Object>>) wrapper.get("data");
        
        return taskData.stream()
                .map(m -> objectMapper.convertValue(m, Task.class))
                .toList();
    }

    /**
     * Specialized persistence for DependencyGraph using UUID references.
     */
    public void saveGraph(DependencyGraph graph, List<Task> allTasks, String filename) throws IOException {
        File file = new File(filename);
        try (FileOutputStream fos = new FileOutputStream(file);
             FileChannel channel = fos.getChannel();
             FileLock lock = channel.lock()) {
            
            Map<UUID, List<UUID>> adjacency = new HashMap<>();
            for (Task t : allTasks) {
                List<UUID> deps = graph.getDependencies(t).stream()
                        .map(Task::getId)
                        .toList();
                if (!deps.isEmpty()) {
                    adjacency.put(t.getId(), deps);
                }
            }
            objectMapper.writeValue(fos, adjacency);
        }
    }

    // -----------------------------------------------------------------------
    // Backup & Checkpoints
    // -----------------------------------------------------------------------

    /**
     * Creates a timestamped versioned backup of the data.
     */
    public void createBackup(String sourceFile) throws IOException {
        Path sourcePath = Paths.get(sourceFile);
        if (!Files.exists(sourcePath)) return;

        Path backupDir = Paths.get("backups");
        if (!Files.exists(backupDir)) Files.createDirectory(backupDir);

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path backupPath = backupDir.resolve("backup_" + timestamp + "_" + sourceFile);
        Files.copy(sourcePath, backupPath);
    }

    /**
     * Starts a background task to save data every N minutes.
     */
    public void startAutoSave(List<Task> tasks, String filename, int intervalMinutes) {
        autoSaveExecutor.scheduleAtFixedRate(() -> {
            try {
                saveTasks(tasks, filename);
            } catch (IOException e) {
                System.err.println("Auto-save failed: " + e.getMessage());
            }
        }, intervalMinutes, intervalMinutes, TimeUnit.MINUTES);
    }

    // -----------------------------------------------------------------------
    // Multi-Format Export
    // -----------------------------------------------------------------------

    /**
     * Exports task data to a PDF report using Apache PDFBox.
     */
    public void exportToPdf(List<Task> tasks, String filename) throws IOException {
        File file = new File(filename);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            if (!parent.mkdirs()) throw new IOException("Could not create directories: " + parent);
        }
        
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 16);
                contentStream.setLeading(20f);
                contentStream.newLineAtOffset(50, 750);
                contentStream.showText("Task Manager Summary Report");
                contentStream.newLine();
                contentStream.setFont(PDType1Font.HELVETICA, 12);
                
                for (Task t : tasks.stream().limit(25).toList()) {
                    contentStream.showText(String.format("[%s] %s - %s", 
                            t.getPriority(), t.getName(), t.getStatus()));
                    contentStream.newLine();
                }
                contentStream.endText();
            }
            document.save(filename);
        }
    }

    /**
     * Exports task data for documentation in Markdown format.
     */
    public void exportToMarkdown(List<Task> tasks, String filename) throws IOException {
        File file = new File(filename);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            if (!parent.mkdirs()) throw new IOException("Could not create directories: " + parent);
        }

        try (PrintWriter writer = new PrintWriter(new FileWriter(file))) {
            writer.println("# Project Task List");
            writer.println("*Generated on: " + LocalDateTime.now() + "*\n");
            writer.println("| ID | Task Name | Priority | Status | Due Date |");
            writer.println("| --- | --- | --- | --- | --- |");

            for (Task t : tasks) {
                writer.printf("| %s | %s | %s | %s | %s |%n",
                        t.getId().toString().substring(0, 8), t.getName(), 
                        t.getPriority(), t.getStatus(), 
                        t.getDeadline() != null ? t.getDeadline().toString() : "N/A");
            }
        }
    }

    /**
     * Shuts down background threads.
     */
    public void stopAutoSave() {
        autoSaveExecutor.shutdown();
    }
}
