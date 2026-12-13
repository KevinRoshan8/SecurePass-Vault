package authentication;

import java.time.LocalDateTime;
import javax.crypto.SecretKey;

/**
 * Encapsulates the active login session.
 */
public class Session {
    private final String username;
    private final LocalDateTime loginTime;
    private long lastActivity = System.nanoTime();
    private final java.util.List<Runnable> cleanup = new java.util.ArrayList<>();
    private SecretKey sessionKey; // Retained in volatile RAM, cleared on logout

    public Session(String username, SecretKey sessionKey) {
        this.username = username;
        this.sessionKey = sessionKey;
        this.loginTime = LocalDateTime.now();
    }

    public String getUsername() {
        return username;
    }

    public LocalDateTime getLoginTime() {
        return loginTime;
    }

    public synchronized boolean isValid() {
        int minutes = utils.Preferences.number("lock.minutes", 5, 240);
        if (sessionKey != null && System.nanoTime() - lastActivity >= java.time.Duration.ofMinutes(minutes).toNanos())
            invalidate();
        return sessionKey != null;
    }

    public synchronized void touch() {
        if (isValid()) lastActivity = System.nanoTime();
    }

    public synchronized SecretKey getSessionKey() {
        if (!isValid()) throw new IllegalStateException("Vault locked. Sign in again.");
        return sessionKey;
    }

    public synchronized void onLock(Runnable action) {
        getSessionKey();
        cleanup.add(action);
    }

    public synchronized void removeOnLock(Runnable action) { cleanup.remove(action); }

    public synchronized void invalidate() {
        if (sessionKey != null) {
            try { sessionKey.destroy(); } catch (javax.security.auth.DestroyFailedException ignored) { }
            sessionKey = null;
        }
        var callbacks = java.util.List.copyOf(cleanup);
        cleanup.clear();
        callbacks.forEach(Runnable::run);
    }
}
