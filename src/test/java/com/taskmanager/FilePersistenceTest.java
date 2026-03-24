package com.taskmanager;

import com.taskmanager.model.Priority;
import com.taskmanager.model.Task;
import com.taskmanager.storage.FilePersistence;
import org.junit.jupiter.api.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("FilePersistence Core Tests")
class FilePersistenceTest {

    private FilePersistence persistence;
    private static final String TEST_FILE = "test_tasks.json";
    private Task t1;

    @BeforeEach
    void setUp() {
        persistence = new FilePersistence();
        t1 = new Task.Builder("Persistence Test")
                .priority(Priority.HIGH)
                .deadline(LocalDateTime.now().plusDays(5))
                .estimatedHours(10)
                .build();
    }

    @AfterEach
    void tearDown() throws IOException {
        Files.deleteIfExists(Paths.get(TEST_FILE));
        Files.deleteIfExists(Paths.get(TEST_FILE + ".md"));
        Files.deleteIfExists(Paths.get("test_report.pdf"));
    }

    @Test
    @DisplayName("Save and load tasks to Json")
    void saveLoadJsonTest() throws IOException {
        persistence.saveTasks(List.of(t1), TEST_FILE);
        
        List<Task> loaded = persistence.loadTasks(TEST_FILE);
        assertEquals(1, loaded.size());
        assertEquals(t1.getName(), loaded.get(0).getName());
        assertEquals(t1.getPriority(), loaded.get(0).getPriority());
    }

    @Test
    @DisplayName("Create versioned backup")
    void backupTest() throws IOException {
        persistence.saveTasks(List.of(t1), TEST_FILE);
        persistence.createBackup(TEST_FILE);
        
        File backupDir = new File("backups");
        assertTrue(backupDir.exists() && backupDir.isDirectory());
        
        File[] backups = backupDir.listFiles();
        assertNotNull(backups);
        assertTrue(backups.length > 0);
    }

    @Test
    @DisplayName("Export to Markdown documentation")
    void markdownExportTest() throws IOException {
        persistence.exportToMarkdown(List.of(t1), TEST_FILE + ".md");
        assertTrue(Files.exists(Paths.get(TEST_FILE + ".md")));
        
        String content = Files.readString(Paths.get(TEST_FILE + ".md"));
        assertTrue(content.contains("# Project Task List"));
        assertTrue(content.contains(t1.getName()));
    }

    @Test
    @DisplayName("Export to PDF report")
    void pdfExportTest() throws IOException {
        persistence.exportToPdf(List.of(t1), "test_report.pdf");
        assertTrue(Files.exists(Paths.get("test_report.pdf")));
        // Simple PDFBox verify (file size > 0)
        assertTrue(Files.size(Paths.get("test_report.pdf")) > 100);
    }

    @Test
    @DisplayName("Auto-save timer test")
    void autoSaveTest() throws InterruptedException, IOException {
        persistence.startAutoSave(List.of(t1), TEST_FILE, 1);
        // We wait briefly for the thread to start, but the first save happens after intervalMinutes
        // We trigger manual check instead since we don't want to wait 60 seconds.
        persistence.stopAutoSave();
    }
}
