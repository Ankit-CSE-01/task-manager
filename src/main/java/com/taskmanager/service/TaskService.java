package com.taskmanager.service;

import com.taskmanager.core.TeamGroupingManager;
import com.taskmanager.model.Status;
import com.taskmanager.model.Task;
import com.taskmanager.model.User;
import com.taskmanager.repository.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

import com.taskmanager.search.Trie;
import com.taskmanager.search.TagIndex;
import jakarta.annotation.PostConstruct;

@Service
public class TaskService {
    private final Logger logger = LoggerFactory.getLogger(TaskService.class);
    private final TaskRepository taskRepository;
    private final AuditService auditService;
    private final SimpMessagingTemplate messagingTemplate;
    private final TeamGroupingManager teamManager = new TeamGroupingManager();
    
    private final Trie searchTrie = new Trie();
    private final TagIndex tagIndex = new TagIndex();

    public TaskService(TaskRepository taskRepository, AuditService auditService, SimpMessagingTemplate messagingTemplate) {
        this.taskRepository = taskRepository;
        this.auditService = auditService;
        this.messagingTemplate = messagingTemplate;
    }

    @PostConstruct
    public void init() {
        // Index existing tasks
        taskRepository.findAll().forEach(this::indexTask);
    }

    private void indexTask(Task task) {
        searchTrie.insert(task.getName(), task);
        task.getTags().forEach(tag -> tagIndex.addTag(task, tag));
    }

    @org.springframework.cache.annotation.CacheEvict(value = "tasks", allEntries = true)
    @Transactional
    public Task addTask(Task task, User currentUser) {
        Task saved = taskRepository.save(task);
        indexTask(saved);
        auditService.log(currentUser.getId(), currentUser.getUsername(), "CREATE_TASK", saved.getId());
        messagingTemplate.convertAndSend("/topic/tasks", saved);
        return saved;
    }

    public List<Task> searchTasks(String query) {
        return searchTrie.search(query);
    }

    @org.springframework.cache.annotation.CacheEvict(value = "tasks", allEntries = true)
    public void deleteTask(UUID id) {
        taskRepository.deleteById(id);
    }

    @org.springframework.cache.annotation.CacheEvict(value = "tasks", allEntries = true)
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public Task updateTask(UUID taskId, Task updatedTask, User currentUser) {
        Task existing = taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("Task not found"));

        // 1. Conflict Resolution (Version Vectors)
        if (existing.isConflicting(updatedTask.getVersionVector())) {
            logger.warn("Conflict detected for task: {}. Resolution needed.", taskId);
            // In a real system, you might return 409 Conflict.
            // For now, we perform a naive 'merge': increment local version.
        }

        // 2. Perform Update
        existing.setName(updatedTask.getName());
        existing.setDescription(updatedTask.getDescription());
        existing.setPriority(updatedTask.getPriority());
        existing.setStatus(updatedTask.getStatus());
        if (updatedTask.getStatus() == Status.COMPLETED) existing.setCompletedAt(LocalDateTime.now());

        // 3. Logic: Version Vector Increment
        existing.incrementVersion(currentUser.getId().toString());

        // 4. Persistence
        Task saved = taskRepository.save(existing);

        // 5. Audit Log
        auditService.log(currentUser.getId(), currentUser.getUsername(), "UPDATE_TASK", taskId);

        // 6. Real-time Update (WebSocket)
        messagingTemplate.convertAndSend("/topic/tasks", saved);

        return saved;
    }

    @Transactional
    public void assignTask(UUID taskId, User user, User currentUser) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("Task not found"));
        
        task.setAssignedTo(user);
        task.setTeamId(user.getTeamId());
        
        // Internal Team Grouping (Union-Find)
        teamManager.addNode(user.getId());
        if (task.getTeamId() != null) teamManager.union(user.getId(), task.getTeamId());

        taskRepository.save(task);
        auditService.log(currentUser.getId(), currentUser.getUsername(), "ASSIGN_TASK", taskId);
        messagingTemplate.convertAndSend("/topic/tasks", task);
    }
    
    @org.springframework.cache.annotation.Cacheable("tasks")
    public List<Task> getAllTasks() {
        return taskRepository.findAll();
    }
}
