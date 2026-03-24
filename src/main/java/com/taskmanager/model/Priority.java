package com.taskmanager.model;

/**
 * Represents the priority level of a {@link Task}.
 *
 * <p>Priority levels are ordered from highest to lowest:
 * {@code HIGH > MEDIUM > LOW}. Each level carries a numeric
 * value that facilitates natural ordering and comparison.</p>
 *
 * @author Smart Task Manager
 * @version 1.0
 */
public enum Priority {

    /**
     * Highest priority — tasks that are urgent and critical.
     * Numeric level: 3.
     */
    HIGH(3),

    /**
     * Standard priority — tasks that are important but not urgent.
     * Numeric level: 2.
     */
    MEDIUM(2),

    /**
     * Lowest priority — tasks that can be deferred.
     * Numeric level: 1.
     */
    LOW(1);

    /** Numeric value representing relative importance (higher = more important). */
    private final int level;

    /**
     * Constructs a {@code Priority} with the specified numeric level.
     *
     * @param level the numeric priority level
     */
    Priority(int level) {
        this.level = level;
    }

    /**
     * Returns the numeric priority level.
     *
     * @return an integer where higher values indicate greater importance
     */
    public int getLevel() {
        return level;
    }

    /**
     * Returns a human-readable display name for this priority.
     *
     * @return capitalised priority name (e.g., {@code "High"})
     */
    public String getDisplayName() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }
}
