package com.taskmanager.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * AI-Enhanced Task Entity for Smart Prioritization.
 */
@Entity
@Table(name = "tasks")
public class Task implements Comparable<Task> {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(length = 1000)
    private String description = "";

    @Column(length = 2000)
    private String notes = "";

    @Enumerated(EnumType.STRING)
    private Priority priority = Priority.MEDIUM;

    @Enumerated(EnumType.STRING)
    private Status status = Status.PENDING;

    private LocalDateTime deadline;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "task_tags", joinColumns = @JoinColumn(name = "task_id"))
    private Set<String> tags = new HashSet<>();

    private int estimatedHours = 0;
    private Integer actualHours;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime completedAt;

    @ManyToOne
    @JoinColumn(name = "assignee_id")
    private User assignedTo;

    private UUID teamId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "task_version_vectors", joinColumns = @JoinColumn(name = "task_id"))
    @MapKeyColumn(name = "user_node_id")
    @Column(name = "logical_version")
    private Map<String, Long> versionVector = new HashMap<>();

    public Task() {
        this.id = UUID.randomUUID();
    }

    public Task(String name, Priority priority) {
        this();
        setName(name);
        setPriority(priority);
        this.status = Status.PENDING;
    }

    public void incrementVersion(String userId) {
        versionVector.merge(userId, 1L, (a, b) -> a + b);
    }

    public boolean isConflicting(Map<String, Long> otherVector) {
        boolean greater = false, smaller = false;
        Set<String> allKeys = new HashSet<>(versionVector.keySet());
        allKeys.addAll(otherVector.keySet());
        for (String key : allKeys) {
            long v1 = versionVector.getOrDefault(key, 0L);
            long v2 = otherVector.getOrDefault(key, 0L);
            if (v1 > v2) greater = true;
            if (v1 < v2) smaller = true;
        }
        return greater && smaller;
    }

    // Getters / Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Task name cannot be null or blank");
        }
        this.name = sanitize(name);
    }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = sanitize(description == null ? "" : description); }
    
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = sanitize(notes == null ? "" : notes); }

    private String sanitize(String input) {
        if (input == null) return "";
        // Basic XSS prevention: strip HTML tags
        return input.replaceAll("<[^>]*>", "").trim();
    }
    
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) {
        if (priority == null) {
            throw new IllegalArgumentException("Priority cannot be null");
        }
        this.priority = priority;
    }
    
    public Status getStatus() { return status; }
    public void setStatus(Status status) {
        if (status == null) {
            throw new IllegalArgumentException("Status cannot be null");
        }
        if (this.status == Status.COMPLETED && status != Status.COMPLETED) {
            throw new IllegalStateException("Cannot reopen a completed task");
        }
        this.status = status;
        if (status == Status.COMPLETED) {
            this.completedAt = LocalDateTime.now();
        }
    }
    
    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) {
        if (deadline != null && deadline.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Deadline cannot be in the past");
        }
        this.deadline = deadline;
    }
    
    public Set<String> getTags() { return Collections.unmodifiableSet(tags); }
    public void setTags(Set<String> tags) { this.tags = tags != null ? new HashSet<>(tags) : new HashSet<>(); }
    
    public int getEstimatedHours() { return estimatedHours; }
    public void setEstimatedHours(int estimatedHours) {
        if (estimatedHours < 0) {
            throw new IllegalArgumentException("Estimated hours cannot be negative");
        }
        this.estimatedHours = estimatedHours;
    }
    
    public Integer getActualHours() { return actualHours; }
    public void setActualHours(Integer actualHours) { this.actualHours = actualHours; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    
    public User getAssignedTo() { return assignedTo; }
    public void setAssignedTo(User assignedTo) { this.assignedTo = assignedTo; }
    
    public UUID getTeamId() { return teamId; }
    public void setTeamId(UUID teamId) { this.teamId = teamId; }
    
    public Map<String, Long> getVersionVector() { return versionVector; }
    public void setVersionVector(Map<String, Long> versionVector) { this.versionVector = versionVector; }

    public void addTag(String tag) {
        if (tag != null && !tag.isBlank()) {
            this.tags.add(tag.trim().toLowerCase());
        }
    }

    public void removeTag(String tag) {
        if (tag != null) {
            this.tags.remove(tag.trim().toLowerCase());
        }
    }

    @Override
    public int compareTo(Task other) {
        // 1. Priority (High to Low)
        int priorityCmp = Integer.compare(other.priority.getLevel(), this.priority.getLevel());
        if (priorityCmp != 0) return priorityCmp;

        // 2. Deadline (Soonest first, nulls last)
        if (this.deadline != null && other.deadline != null) {
            int deadlineCmp = this.deadline.compareTo(other.deadline);
            if (deadlineCmp != 0) return deadlineCmp;
        } else if (this.deadline != null) {
            return -1; // this comes first
        } else if (other.deadline != null) {
            return 1; // other comes first
        }

        // 3. CreatedAt (Earliest first)
        return this.createdAt.compareTo(other.createdAt);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Task task = (Task) o;
        return Objects.equals(id, task.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    // --- Builder ---

    public static class Builder {
        private final Task task = new Task();

        public Builder(String name) {
            task.setName(name);
        }

        public Builder description(String d) { task.setDescription(d); return this; }
        public Builder notes(String n) { task.setNotes(n); return this; }
        public Builder priority(Priority p) { task.setPriority(p); return this; }
        public Builder status(Status s) { task.setStatus(s); return this; }
        public Builder deadline(LocalDateTime d) { task.setDeadline(d); return this; }
        public Builder tag(String t) { task.addTag(t); return this; }
        public Builder tags(Set<String> ts) { task.setTags(ts); return this; }
        public Builder estimatedHours(int h) { task.setEstimatedHours(h); return this; }
        public Builder actualHours(Integer h) { task.setActualHours(h); return this; }
        public Builder id(UUID id) { task.setId(id); return this; }
        public Builder createdAt(LocalDateTime t) { task.setCreatedAt(t); return this; }
        public Builder completedAt(LocalDateTime t) { task.setCompletedAt(t); return this; }
        public Task build() { return task; }
    }
}
