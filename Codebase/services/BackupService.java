package services;

import authentication.Session;
import authentication.User;
import javafx.concurrent.Task;
import storage.BackupManager;
import storage.Credential;
import storage.FileManager;
import storage.VaultManager;

import java.io.File;
import java.util.List;
import java.util.Map;

public class BackupService {

    private final AuditService auditService = new AuditService();

    public Task<Boolean> exportVaultTask(File destinationFileOrFolder) {
        Session session = AppState.getInstance().getCurrentSession();
        VaultManager vm = AppState.getInstance().getVaultManager();
        return SessionTasks.bind(session, () -> {
            if (session == null || vm == null) {
                throw new IllegalStateException("No active session.");
            }

            String username = session.getUsername();
            Map<String, User> registry = FileManager.loadUserRegistry();
            User user = registry.get(username.toLowerCase(java.util.Locale.ROOT).strip());
            if (user == null) {
                throw new IllegalStateException("User record not found.");
            }

            List<Credential> credentials = vm.getCredentials();
            BackupManager.exportVault(
                    session, credentials, user.getSalt(), user.encryptionIterations(),
                    destinationFileOrFolder.getAbsolutePath()
            );
            auditService.logBackup(username, "Vault Export", "Exported " + credentials.size() + " credentials to " + destinationFileOrFolder.getName());
            return true;
        });
    }

    public Task<List<Credential>> importVaultTask(File backupFile, String masterPassword) {
        Session session = AppState.getInstance().getCurrentSession();
        VaultManager vm = AppState.getInstance().getVaultManager();
        return SessionTasks.bind(session, () -> {
            List<Credential> imported = BackupManager.importVault(backupFile.getAbsolutePath(), masterPassword);
            if (vm == null) throw new IllegalStateException("Vault locked.");
            vm.restoreCredentials(imported);
            if (session != null) {
                auditService.logBackup(session.getUsername(), "Vault Import", "Restored " + imported.size() + " credentials from " + backupFile.getName());
            }
            return imported;
        });
    }
}
