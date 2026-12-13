package models;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Immutable log record for audit history tracking.
 * Strictly stores only safe, non-sensitive contextual information.
 */
public class ActivityLogEntry implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Category {
        AUTHENTICATION,
        BACKUP,
        VAULT
    }

    private final String id;
    private final Category category;
    private final String action;
    private final String details;
    private final LocalDateTime timestamp;

    public ActivityLogEntry(Category category, String action, String details) {
        this.id = java.util.UUID.randomUUID().toString();
        this.category = category;
        this.action = action;
        this.details = details != null ? details : "";
        this.timestamp = LocalDateTime.now();
    }

    public ActivityLogEntry(String id, Category category, String action, String details, LocalDateTime timestamp) {
        this.id = id != null ? id : java.util.UUID.randomUUID().toString();
        this.category = category;
        this.action = action;
        this.details = details != null ? details : "";
        this.timestamp = timestamp != null ? timestamp : LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public Category getCategory() {
        return category;
    }

    public String getAction() {
        return action;
    }

    public String getDetails() {
        return details;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s - %s (%s)", timestamp, category, action, details);
    }
}
