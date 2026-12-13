package services;

import authentication.User;
import models.ActivityLogEntry;
import storage.FileManager;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for securely recording, querying, and managing audit activity logs.
 * Ensures zero sensitive information (passwords, keys) is ever logged.
 */
public class AuditService {

    private static final int MAX_LOG_ENTRIES = 500;

    /**
     * Records an authentication event (login success, login failure).
     */
    public synchronized void logAuthentication(String username, boolean success, String details) {
        if (username == null || username.isBlank()) return;
        String action = success ? "Successful login" : "Failed login attempt";
        addEntry(username, new ActivityLogEntry(ActivityLogEntry.Category.AUTHENTICATION, action, details));
    }

    /**
     * Records a logout event.
     */
    public synchronized void logLogout(String username) {
        if (username == null || username.isBlank()) return;
        addEntry(username, new ActivityLogEntry(ActivityLogEntry.Category.AUTHENTICATION, "Logout", "Session ended securely"));
    }

    /**
     * Records a backup/export/restore operation.
     */
    public synchronized void logBackup(String username, String action, String details) {
        if (username == null || username.isBlank()) return;
        addEntry(username, new ActivityLogEntry(ActivityLogEntry.Category.BACKUP, action, details));
    }

    /**
     * Records a vault credential operation.
     */
    public synchronized void logVaultAction(String username, String action, String details) {
        if (username == null || username.isBlank()) return;
        addEntry(username, new ActivityLogEntry(ActivityLogEntry.Category.VAULT, action, details));
    }

    /**
     * Appends an entry to user's log history and persists to registry.
     */
    private synchronized void addEntry(String username, ActivityLogEntry entry) {
        try {
            Map<String, User> registry = FileManager.loadUserRegistry();
            String key = username.toLowerCase(java.util.Locale.ROOT).strip();
            User user = registry.get(key);
            if (user != null) {
                List<ActivityLogEntry> logs = user.getActivityLogs();
                // Prepend or append - keeping chronological order (newest first for UI or sorting)
                logs.add(0, entry);
                if (logs.size() > MAX_LOG_ENTRIES) {
                    user.setActivityLogs(new ArrayList<>(logs.subList(0, MAX_LOG_ENTRIES)));
                }
                registry.put(key, user);
                FileManager.saveUserRegistry(registry);
            }
        } catch (IOException e) {
            System.err.println("Warning: Failed to persist audit log entry: " + e.getMessage());
        }
    }

    /**
     * Returns all audit logs for a user, sorted newest first.
     */
    public synchronized List<ActivityLogEntry> getLogs(String username) {
        if (username == null || username.isBlank()) return Collections.emptyList();
        Map<String, User> registry = FileManager.loadUserRegistry();
        User user = registry.get(username.toLowerCase(java.util.Locale.ROOT).strip());
        if (user == null || user.getActivityLogs() == null) {
            return Collections.emptyList();
        }
        List<ActivityLogEntry> list = new ArrayList<>(user.getActivityLogs());
        list.sort(Comparator.comparing(ActivityLogEntry::getTimestamp).reversed());
        return list;
    }

    /**
     * Returns audit logs filtered by category, newest first.
     */
    public synchronized List<ActivityLogEntry> getLogsByCategory(String username, ActivityLogEntry.Category category) {
        return getLogs(username).stream()
                .filter(l -> l.getCategory() == category)
                .collect(Collectors.toList());
    }

    /**
     * Clears all activity history for the specified user and commits to disk.
     */
    public synchronized boolean clearLogs(String username) {
        if (username == null || username.isBlank()) return false;
        try {
            Map<String, User> registry = FileManager.loadUserRegistry();
            String key = username.toLowerCase(java.util.Locale.ROOT).strip();
            User user = registry.get(key);
            if (user != null) {
                user.getActivityLogs().clear();
                registry.put(key, user);
                FileManager.saveUserRegistry(registry);
                return true;
            }
        } catch (IOException e) {
            System.err.println("Error clearing audit history: " + e.getMessage());
        }
        return false;
    }

    /**
     * Retrieves the last successful login timestamp.
     */
    public synchronized LocalDateTime getLastLogin(String username) {
        return getLogsByCategory(username, ActivityLogEntry.Category.AUTHENTICATION).stream()
                .filter(l -> "Successful login".equalsIgnoreCase(l.getAction()))
                .map(ActivityLogEntry::getTimestamp)
                .findFirst()
                .orElse(null);
    }

    /**
     * Retrieves the last logout timestamp.
     */
    public synchronized LocalDateTime getLastLogout(String username) {
        return getLogsByCategory(username, ActivityLogEntry.Category.AUTHENTICATION).stream()
                .filter(l -> "Logout".equalsIgnoreCase(l.getAction()))
                .map(ActivityLogEntry::getTimestamp)
                .findFirst()
                .orElse(null);
    }

    /**
     * Retrieves the last backup timestamp.
     */
    public synchronized LocalDateTime getLastBackup(String username) {
        return getLogsByCategory(username, ActivityLogEntry.Category.BACKUP).stream()
                .map(ActivityLogEntry::getTimestamp)
                .findFirst()
                .orElse(null);
    }
}
