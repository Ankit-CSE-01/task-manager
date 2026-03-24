package com.taskmanager.model;

/**
 * Represents the lifecycle status of a {@link Task}.
 *
 * <p>A task transitions through statuses in the following order:
 * {@code PENDING → IN_PROGRESS → COMPLETED}.</p>
 *
 * @author Smart Task Manager
 * @version 1.0
 */
public enum Status {

    /**
     * The task has been created but work has not yet started.
     */
    PENDING("Pending"),

    /**
     * The task is actively being worked on.
     */
    IN_PROGRESS("In Progress"),

    /**
     * The task has been finished successfully.
     */
    COMPLETED("Completed");

    /** Human-readable display label for this status. */
    private final String displayName;

    /**
     * Constructs a {@code Status} with the specified display name.
     *
     * @param displayName the human-readable label for this status
     */
    Status(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Returns the human-readable display name of this status.
     *
     * @return the display name (e.g., {@code "In Progress"})
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Indicates whether this status represents a terminal state
     * (i.e., the task lifecycle has ended).
     *
     * @return {@code true} if the task is {@code COMPLETED}
     */
    public boolean isTerminal() {
        return this == COMPLETED;
    }
}
