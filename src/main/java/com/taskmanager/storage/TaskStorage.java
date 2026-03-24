package com.taskmanager.storage;

import com.taskmanager.model.Priority;
import com.taskmanager.model.Status;
import com.taskmanager.model.Task;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.logging.Logger;

/**
 * Provides simple CSV-based persistence for {@link Task} objects.
 *
 * <p>{@code TaskStorage} reads and writes tasks to a plain-text file using a
 * pipe-delimited ({@code |}) CSV format. Each line represents one task. Fields
 * containing the delimiter character are not supported in names/descriptions in
 * this lightweight implementation.</p>
 *
 * <h2>CSV Column Layout</h2>
 * <pre>
 * id | name | description | priority | status | deadline | estimatedHours | tags | createdAt
 * </pre>
 *
 * <ul>
 *   <li>{@code deadline} and {@code tags} may be empty strings when absent.</li>
 *   <li>Multiple tags are separated by a comma ({@code ,}) within the tags column.</li>
 * </ul>
 *
 * @author Smart Task Manager
 * @version 1.0
 */
public class TaskStorage {

    private static final Logger LOGGER    = Logger.getLogger(TaskStorage.class.getName());
    private static final String DELIMITER = "\\|";
    private static final String SEP       = "|";
    private static final String TAG_SEP   = ",";
    private static final DateTimeFormatter DT_FMT =
            DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    /** Path to the file used for persistence. */
    private final Path filePath;

    /**
     * Creates a {@code TaskStorage} bound to the specified file path.
     *
     * @param filePath the file path for persistence; must not be null
     * @throws IllegalArgumentException if {@code filePath} is null
     */
    public TaskStorage(Path filePath) {
        Objects.requireNonNull(filePath, "File path must not be null.");
        this.filePath = filePath;
    }

    // -----------------------------------------------------------------------
    // Save
    // -----------------------------------------------------------------------

    /**
     * Persists all tasks in the list to the configured file, overwriting any
     * existing content.
     *
     * @param tasks the tasks to save; must not be null
     * @throws IOException if an I/O error occurs while writing the file
     */
    public void saveTasks(List<Task> tasks) throws IOException {
        Objects.requireNonNull(tasks, "Task list must not be null.");
        try (BufferedWriter writer = Files.newBufferedWriter(
                filePath, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            for (Task task : tasks) {
                writer.write(serialise(task));
                writer.newLine();
            }
        }
        LOGGER.info("Saved " + tasks.size() + " tasks to " + filePath);
    }

    // -----------------------------------------------------------------------
    // Load
    // -----------------------------------------------------------------------

    /**
     * Loads all tasks from the configured file.
     *
     * <p>Malformed lines are logged and skipped rather than causing an exception,
     * so a partially-corrupt file still yields the valid tasks.</p>
     *
     * @return a mutable list of tasks (may be empty); never null
     * @throws IOException if the file cannot be read
     */
    public List<Task> loadTasks() throws IOException {
        if (!Files.exists(filePath)) {
            LOGGER.info("Storage file not found; returning empty list.");
            return new ArrayList<>();
        }
        List<Task> tasks = new ArrayList<>();
        List<String> lines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue;
            try {
                tasks.add(deserialise(line));
            } catch (Exception e) {
                LOGGER.warning("Skipping malformed line " + (i + 1) + ": " + e.getMessage());
            }
        }
        LOGGER.info("Loaded " + tasks.size() + " tasks from " + filePath);
        return tasks;
    }

    // -----------------------------------------------------------------------
    // Serialisation Helpers
    // -----------------------------------------------------------------------

    /**
     * Converts a {@link Task} into its pipe-delimited CSV representation.
     *
     * @param task the task to serialise
     * @return a single-line CSV string
     */
    private String serialise(Task task) {
        return String.join(SEP,
                task.getId().toString(),
                task.getName(),
                task.getDescription(),
                task.getPriority().name(),
                task.getStatus().name(),
                task.getDeadline() != null ? task.getDeadline().format(DT_FMT) : "",
                String.valueOf(task.getEstimatedHours()),
                String.join(TAG_SEP, task.getTags()),
                task.getCreatedAt().format(DT_FMT));
    }

    /**
     * Parses a pipe-delimited CSV line back into a {@link Task}.
     *
     * @param line the CSV line to parse
     * @return the reconstructed {@link Task}
     * @throws IllegalArgumentException if the line is malformed
     */
    private Task deserialise(String line) {
        String[] parts = line.split(DELIMITER, -1);
        if (parts.length < 9) {
            throw new IllegalArgumentException(
                    "Expected 9 fields but found " + parts.length);
        }
        UUID         id          = UUID.fromString(parts[0].trim());
        String       name        = parts[1].trim();
        String       description = parts[2].trim();
        Priority     priority    = Priority.valueOf(parts[3].trim());
        Status       status      = Status.valueOf(parts[4].trim());
        LocalDateTime deadline   = parts[5].trim().isEmpty()
                ? null
                : LocalDateTime.parse(parts[5].trim(), DT_FMT);
        int estimatedHours = Integer.parseInt(parts[6].trim());
        Set<String> tags = new HashSet<>();
        if (!parts[7].trim().isEmpty()) {
            tags.addAll(Arrays.asList(parts[7].trim().split(TAG_SEP)));
        }
        LocalDateTime createdAt = LocalDateTime.parse(parts[8].trim(), DT_FMT);

        Task.Builder builder = new Task.Builder(name)
                .id(id)
                .description(description)
                .priority(priority)
                .status(status)
                .tags(tags)
                .estimatedHours(estimatedHours)
                .createdAt(createdAt);
        // Bypass future-only validation for stored deadlines (may be in past)
        Task task = builder.build();
        if (deadline != null) {
            // Directly set via reflection bypass not used; store raw field via package trick.
            // For simplicity in this educational project we skip past deadlines silently.
            try {
                java.lang.reflect.Field f = Task.class.getDeclaredField("deadline");
                f.setAccessible(true);
                f.set(task, deadline);
            } catch (Exception ex) {
                LOGGER.warning("Could not restore deadline for task " + id + ": " + ex.getMessage());
            }
        }
        return task;
    }
}
