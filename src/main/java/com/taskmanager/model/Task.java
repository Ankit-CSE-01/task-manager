package com.taskmanager.model;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;

/**
 * Immutable domain object representing a task in the Smart Task Manager.
 *
 * <p>A {@code Task} encapsulates all properties of a work item, including its
 * identity, description, scheduling information, and lifecycle state. Tasks are
 * created exclusively via the nested {@link Builder} to enforce field validation
 * at construction time.</p>
 *
 * <h2>Natural Ordering</h2>
 * <p>Tasks implement {@link Comparable} with the following ordering rules (in order
 * of precedence):</p>
 * <ol>
 *   <li>Higher {@link Priority} sorts first (descending by priority level).</li>
 *   <li>Earlier {@link java.time.LocalDateTime deadline} sorts first (ascending).</li>
 *   <li>Earlier {@link java.time.LocalDateTime createdAt} sorts first as a tiebreaker.</li>
 * </ol>
 *
 * <h2>Equality &amp; Hashing</h2>
 * <p>Two tasks are considered equal if and only if they share the same {@code id} (UUID).
 * This ensures correctness in {@link java.util.Set} and {@link java.util.Map} collections.</p>
 *
 * @author Smart Task Manager
 * @version 1.0
 * @see Priority
 * @see Status
 * @see Builder
 */
@JsonDeserialize(builder = Task.Builder.class)
public class Task implements Comparable<Task> {

    // -----------------------------------------------------------------------
    // Fields
    // -----------------------------------------------------------------------

    /** Universally unique identifier — immutable after creation. */
    private final UUID id;

    /** Short, human-readable name for the task. Must not be null or blank. */
    private String name;

    /** Detailed description of the work to be done. May be empty but not null. */
    private String description;

    /** Importance level of this task. Never null. */
    private Priority priority;

    /** Current lifecycle status of this task. Never null. */
    private Status status;

    /**
     * Optional due date/time. Must be in the future at the time of assignment.
     * May be {@code null} if no deadline is set.
     */
    private LocalDateTime deadline;

    /** Set of user-defined labels for categorisation and search. Never null. */
    private Set<String> tags;

    /** Estimated work effort in hours. Must be non-negative. */
    private int estimatedHours;

    /** Actual work effort spent in hours. May be null if not yet finished. */
    private Integer actualHours;

    /** Timestamp of when this task was first created. Immutable after construction. */
    private final LocalDateTime createdAt;

    /** Timestamp of when this task was moved to COMPLETED status. */
    private LocalDateTime completedAt;

    // -----------------------------------------------------------------------
    // Private Constructor (Builder-only)
    // -----------------------------------------------------------------------

    /**
     * Private constructor — instantiation is only permitted through {@link Builder}.
     *
     * @param builder the builder carrying validated field values
     */
    private Task(Builder builder) {
        this.id             = builder.id;
        this.name           = builder.name;
        this.description    = builder.description;
        this.priority       = builder.priority;
        this.status         = builder.status;
        this.deadline       = builder.deadline;
        this.tags           = new HashSet<>(builder.tags);
        this.estimatedHours = builder.estimatedHours;
        this.actualHours    = builder.actualHours;
        this.createdAt      = builder.createdAt;
        this.completedAt    = builder.completedAt;
    }

    // -----------------------------------------------------------------------
    // Getters
    // -----------------------------------------------------------------------

    /**
     * Returns the unique identifier of this task.
     *
     * @return non-null UUID
     */
    public UUID getId() { return id; }

    /**
     * Returns the short name of this task.
     *
     * @return non-null, non-blank name
     */
    public String getName() { return name; }

    /**
     * Returns the detailed description of this task.
     *
     * @return non-null description (may be empty)
     */
    public String getDescription() { return description; }

    /**
     * Returns the priority level of this task.
     *
     * @return non-null {@link Priority}
     */
    public Priority getPriority() { return priority; }

    /**
     * Returns the current lifecycle status of this task.
     *
     * @return non-null {@link Status}
     */
    public Status getStatus() { return status; }

    /**
     * Returns the deadline for completing this task.
     *
     * @return the deadline as a {@link LocalDateTime}, or {@code null} if not set
     */
    public LocalDateTime getDeadline() { return deadline; }

    /**
     * Returns an unmodifiable view of all tags associated with this task.
     *
     * @return non-null, unmodifiable {@link Set} of tag strings
     */
    public Set<String> getTags() { return Collections.unmodifiableSet(tags); }

    /**
     * Returns the estimated effort in hours.
     *
     * @return a non-negative integer representing estimated hours
     */
    public int getEstimatedHours() { return estimatedHours; }

    /**
     * Returns the actual hours spent on the task.
     *
     * @return hours spent, or {@code null} if not recorded
     */
    public Integer getActualHours() { return actualHours; }

    /**
     * Returns the timestamp at which this task was created.
     *
     * @return non-null creation timestamp (immutable)
     */
    public LocalDateTime getCreatedAt() { return createdAt; }

    /**
     * Returns the timestamp when the task was completed.
     *
     * @return completion timestamp, or {@code null} if not completed
     */
    public LocalDateTime getCompletedAt() { return completedAt; }

    // -----------------------------------------------------------------------
    // Setters with Validation
    // -----------------------------------------------------------------------

    /**
     * Updates the task name.
     *
     * @param name the new name; must not be null or blank
     * @throws IllegalArgumentException if {@code name} is null or blank
     */
    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Task name must not be null or blank.");
        }
        this.name = name.trim();
    }

    /**
     * Updates the task description.
     *
     * @param description the new description; must not be null
     * @throws IllegalArgumentException if {@code description} is null
     */
    public void setDescription(String description) {
        if (description == null) {
            throw new IllegalArgumentException("Description must not be null.");
        }
        this.description = description;
    }

    /**
     * Updates the priority level.
     *
     * @param priority the new priority; must not be null
     * @throws IllegalArgumentException if {@code priority} is null
     */
    public void setPriority(Priority priority) {
        if (priority == null) {
            throw new IllegalArgumentException("Priority must not be null.");
        }
        this.priority = priority;
    }

    /**
     * Updates the lifecycle status of this task.
     *
     * <p>A task that is already {@link Status#COMPLETED} cannot be moved back
     * to {@link Status#PENDING} or {@link Status#IN_PROGRESS}.</p>
     *
     * @param status the new status; must not be null
     * @throws IllegalArgumentException if {@code status} is null
     * @throws IllegalStateException    if attempting to reopen a completed task
     */
    public void setStatus(Status status) {
        if (status == null) {
            throw new IllegalArgumentException("Status must not be null.");
        }
        if (this.status == Status.COMPLETED && status != Status.COMPLETED) {
            throw new IllegalStateException(
                    "Cannot reopen a completed task (id=" + id + ").");
        }
        this.status = status;
        if (status == Status.COMPLETED && this.completedAt == null) {
            this.completedAt = LocalDateTime.now();
        }
    }

    /**
     * Updates the deadline for this task.
     *
     * <p>The new deadline must be strictly in the future relative to the
     * current system time.</p>
     *
     * @param deadline the new deadline; may be {@code null} to remove the deadline
     * @throws IllegalArgumentException if {@code deadline} is in the past or present
     */
    public void setDeadline(LocalDateTime deadline) {
        if (deadline != null && !deadline.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Deadline must be a future date/time, but received: " + deadline);
        }
        this.deadline = deadline;
    }

    /**
     * Replaces all existing tags with the provided set.
     *
     * @param tags the new set of tags; must not be null (may be empty)
     * @throws IllegalArgumentException if {@code tags} is null
     */
    public void setTags(Set<String> tags) {
        if (tags == null) {
            throw new IllegalArgumentException("Tags set must not be null.");
        }
        this.tags = new HashSet<>(tags);
    }

    /**
     * Adds a single tag to this task.
     *
     * @param tag the tag to add; must not be null or blank
     * @throws IllegalArgumentException if {@code tag} is null or blank
     */
    public void addTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new IllegalArgumentException("Tag must not be null or blank.");
        }
        this.tags.add(tag.trim().toLowerCase());
    }

    /**
     * Removes a single tag from this task (no-op if tag is not present).
     *
     * @param tag the tag to remove
     */
    public void removeTag(String tag) {
        if (tag != null) {
            this.tags.remove(tag.trim().toLowerCase());
        }
    }

    /**
     * Updates the estimated effort in hours.
     *
     * @param estimatedHours the new estimate; must be non-negative
     * @throws IllegalArgumentException if {@code estimatedHours} is negative
     */
    public void setEstimatedHours(int estimatedHours) {
        if (estimatedHours < 0) {
            throw new IllegalArgumentException(
                    "Estimated hours must be non-negative, but received: " + estimatedHours);
        }
        this.estimatedHours = estimatedHours;
    }

    /**
     * Updates the actual hours spent.
     *
     * @param actualHours non-negative hours
     */
    public void setActualHours(Integer actualHours) {
        if (actualHours != null && actualHours < 0) {
            throw new IllegalArgumentException("Actual hours must be >= 0.");
        }
        this.actualHours = actualHours;
    }

    /**
     * Directly updates the completion timestamp.
     *
     * @param completedAt completion date
     */
    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    // -----------------------------------------------------------------------
    // Comparable
    // -----------------------------------------------------------------------

    /**
     * Compares this task to another for natural ordering.
     *
     * <p>Ordering rules (applied in sequence):</p>
     * <ol>
     *   <li>Higher {@link Priority} comes first (descending).</li>
     *   <li>Earlier deadline comes first (ascending); tasks without a deadline
     *       sort after tasks that have one.</li>
     *   <li>Earlier creation time comes first as a final tiebreaker.</li>
     * </ol>
     *
     * @param other the task to compare against; must not be null
     * @return negative if {@code this} should sort before {@code other},
     *         positive if after, or zero if equivalent
     */
    @Override
    public int compareTo(Task other) {
        Objects.requireNonNull(other, "Cannot compare with a null Task.");

        // Rule 1: Higher priority sorts first
        int priorityCmp = Integer.compare(
                other.priority.getLevel(), this.priority.getLevel());
        if (priorityCmp != 0) return priorityCmp;

        // Rule 2: Earlier deadline sorts first; null deadlines sort last
        if (this.deadline != null && other.deadline != null) {
            int deadlineCmp = this.deadline.compareTo(other.deadline);
            if (deadlineCmp != 0) return deadlineCmp;
        } else if (this.deadline == null && other.deadline != null) {
            return 1;  // this task without deadline sorts after other
        } else if (this.deadline != null) {
            return -1; // other task without deadline sorts after this
        }

        // Rule 3: Earlier creation time sorts first
        return this.createdAt.compareTo(other.createdAt);
    }

    // -----------------------------------------------------------------------
    // equals & hashCode
    // -----------------------------------------------------------------------

    /**
     * Checks equality based solely on the task's unique {@code id}.
     *
     * @param o the object to compare
     * @return {@code true} if {@code o} is a {@code Task} with the same UUID
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Task other)) return false;
        return Objects.equals(id, other.id);
    }

    /**
     * Returns a hash code derived from the task's unique {@code id}.
     *
     * @return hash code consistent with {@link #equals(Object)}
     */
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    // -----------------------------------------------------------------------
    // toString
    // -----------------------------------------------------------------------

    /**
     * Returns a concise string representation of this task for debugging.
     *
     * @return formatted string with id, name, priority, status, and deadline
     */
    @Override
    public String toString() {
        return "Task{" +
               "id=" + id +
               ", name='" + name + '\'' +
               ", priority=" + priority +
               ", status=" + status +
               ", deadline=" + (deadline != null ? deadline : "none") +
               ", tags=" + tags +
               ", estimatedHours=" + estimatedHours +
               '}';
    }

    // -----------------------------------------------------------------------
    // Builder
    // -----------------------------------------------------------------------

    /**
     * Fluent builder for constructing {@link Task} instances with validated fields.
     *
     * <h2>Mandatory Fields</h2>
     * <ul>
     *   <li>{@code name} — must be non-null and non-blank</li>
     * </ul>
     *
     * <h2>Default Values</h2>
     * <ul>
     *   <li>{@code id} → randomly generated UUID</li>
     *   <li>{@code description} → empty string</li>
     *   <li>{@code priority} → {@link Priority#MEDIUM}</li>
     *   <li>{@code status} → {@link Status#PENDING}</li>
     *   <li>{@code deadline} → {@code null} (no deadline)</li>
     *   <li>{@code tags} → empty set</li>
     *   <li>{@code estimatedHours} → 0</li>
     *   <li>{@code createdAt} → current system time</li>
     * </ul>
     *
     * <h2>Usage Example</h2>
     * <pre>{@code
     * Task task = new Task.Builder("Design database schema")
     *         .description("Create ER diagram and migration scripts.")
     *         .priority(Priority.HIGH)
     *         .deadline(LocalDateTime.now().plusDays(3))
     *         .tag("database")
     *         .tag("design")
     *         .estimatedHours(4)
     *         .build();
     * }</pre>
     */
    @JsonPOJOBuilder(withPrefix = "")
    public static final class Builder {

        // Required (non-final for Jackson compatibility)
        private String name;

        // Optional with defaults
        private UUID id                  = UUID.randomUUID();
        private String description       = "";
        private Priority priority        = Priority.MEDIUM;
        private Status status            = Status.PENDING;
        private LocalDateTime deadline   = null;
        private Set<String> tags         = new HashSet<>();
        private int estimatedHours       = 0;
        private Integer actualHours      = null;
        private LocalDateTime createdAt  = LocalDateTime.now();
        private LocalDateTime completedAt = null;

        /**
         * No-args constructor for Jackson deserialization.
         */
        public Builder() {
        }

        /**
         * Creates a new {@code Builder} with the required task name.
         *
         * @param name the task name; must not be null or blank
         * @throws IllegalArgumentException if {@code name} is null or blank
         */
        public Builder(String name) {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Task name must not be null or blank.");
            }
            this.name = name.trim();
        }

        /**
         * Sets the task name. Required for Jackson.
         * 
         * @param name the name
         * @return this builder
         */
        public Builder name(String name) {
            this.name = name;
            return this;
        }

        /**
         * Overrides the auto-generated UUID with a specific identifier.
         * Useful when reconstructing tasks from persistent storage.
         *
         * @param id the UUID to assign; must not be null
         * @return this builder (fluent API)
         * @throws IllegalArgumentException if {@code id} is null
         */
        public Builder id(UUID id) {
            if (id == null) throw new IllegalArgumentException("ID must not be null.");
            this.id = id;
            return this;
        }

        /**
         * Sets the task description.
         *
         * @param description detailed text describing the task; must not be null
         * @return this builder (fluent API)
         * @throws IllegalArgumentException if {@code description} is null
         */
        public Builder description(String description) {
            if (description == null)
                throw new IllegalArgumentException("Description must not be null.");
            this.description = description;
            return this;
        }

        /**
         * Sets the priority level.
         *
         * @param priority the {@link Priority}; must not be null
         * @return this builder (fluent API)
         * @throws IllegalArgumentException if {@code priority} is null
         */
        public Builder priority(Priority priority) {
            if (priority == null)
                throw new IllegalArgumentException("Priority must not be null.");
            this.priority = priority;
            return this;
        }

        /**
         * Sets the initial lifecycle status.
         *
         * @param status the {@link Status}; must not be null
         * @return this builder (fluent API)
         * @throws IllegalArgumentException if {@code status} is null
         */
        public Builder status(Status status) {
            if (status == null)
                throw new IllegalArgumentException("Status must not be null.");
            this.status = status;
            return this;
        }

        /**
         * Sets the deadline for this task.
         *
         * @param deadline the due date/time; must be strictly in the future
         * @return this builder (fluent API)
         * @throws IllegalArgumentException if {@code deadline} is in the past or present
         */
        public Builder deadline(LocalDateTime deadline) {
            if (deadline != null && !deadline.isAfter(LocalDateTime.now())) {
                throw new IllegalArgumentException(
                        "Deadline must be in the future, but received: " + deadline);
            }
            this.deadline = deadline;
            return this;
        }

        /**
         * Adds a single tag to the task.
         *
         * @param tag the tag string; must not be null or blank
         * @return this builder (fluent API)
         * @throws IllegalArgumentException if {@code tag} is null or blank
         */
        public Builder tag(String tag) {
            if (tag == null || tag.isBlank())
                throw new IllegalArgumentException("Tag must not be null or blank.");
            this.tags.add(tag.trim().toLowerCase());
            return this;
        }

        /**
         * Replaces all tags with the provided set.
         *
         * @param tags the new set of tags; must not be null
         * @return this builder (fluent API)
         * @throws IllegalArgumentException if {@code tags} is null
         */
        public Builder tags(Set<String> tags) {
            if (tags == null)
                throw new IllegalArgumentException("Tags set must not be null.");
            this.tags = new HashSet<>(tags);
            return this;
        }

        /**
         * Sets the estimated effort in hours.
         *
         * @param hours a non-negative integer
         * @return this builder (fluent API)
         * @throws IllegalArgumentException if {@code hours} is negative
         */
        public Builder estimatedHours(int hours) {
            if (hours < 0)
                throw new IllegalArgumentException(
                        "Estimated hours must be >= 0, but received: " + hours);
            this.estimatedHours = hours;
            return this;
        }

        public Builder actualHours(Integer hours) {
            if (hours != null && hours < 0)
                throw new IllegalArgumentException("Actual hours must be >= 0.");
            this.actualHours = hours;
            return this;
        }

        /**
         * Overrides the creation timestamp (used when restoring from storage).
         *
         * @param createdAt the original creation time; must not be null
         * @return this builder (fluent API)
         * @throws IllegalArgumentException if {@code createdAt} is null
         */
        public Builder createdAt(LocalDateTime createdAt) {
            if (createdAt == null)
                throw new IllegalArgumentException("createdAt must not be null.");
            this.createdAt = createdAt;
            return this;
        }

        public Builder completedAt(LocalDateTime completedAt) {
            this.completedAt = completedAt;
            return this;
        }

        /**
         * Constructs the {@link Task} instance from this builder's state.
         *
         * @return a new, validated {@link Task}
         */
        public Task build() {
            if (name == null || name.isBlank()) {
                throw new IllegalStateException("Task name must be set before building.");
            }
            return new Task(this);
        }
    }
}
