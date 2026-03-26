package com.taskmanager.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private UUID userId;
    private String username;
    private String action;
    private UUID taskId;
    private LocalDateTime timestamp;

    public AuditLog() {}

    public AuditLog(UUID userId, String username, String action, UUID taskId) {
        this.userId = userId;
        this.username = username;
        this.action = action;
        this.taskId = taskId;
        this.timestamp = LocalDateTime.now();
    }

    // Getters
    public Long getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getAction() { return action; }
    public UUID getTaskId() { return taskId; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
