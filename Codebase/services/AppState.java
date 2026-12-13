package services;

import authentication.Session;
import storage.VaultManager;

public class AppState {
    private static AppState instance;

    private Session currentSession;
    private VaultManager vaultManager;

    private AppState() {}

    public static synchronized AppState getInstance() {
        if (instance == null) {
            instance = new AppState();
        }
        return instance;
    }

    public synchronized void setSession(Session session, VaultManager vaultManager) {
        if (currentSession != null && currentSession != session) currentSession.invalidate();
        this.currentSession = session;
        this.vaultManager = vaultManager;
    }

    public synchronized Session getCurrentSession() {
        return currentSession;
    }

    public synchronized VaultManager getVaultManager() {
        return vaultManager;
    }

    public synchronized boolean isLoggedIn() {
        return currentSession != null && vaultManager != null;
    }

    public synchronized void logout() {
        if (currentSession != null) currentSession.invalidate();
        this.currentSession = null;
        this.vaultManager = null;
    }
}
