package storage;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import javax.crypto.SecretKey;

/**
 * High-level coordinator coordinating export and import operations.
 */
public class BackupManager {

    /**
     * Coordinates the export of the vault.
     */
    public static void exportVault(authentication.Session session, List<Credential> credentials, byte[] salt, int iterations, String destinationFolder) throws Exception {
        Path folderPath = Paths.get(destinationFolder);
        Path filePath;
        
        // If the destination folder points directly to a .spv file, use it.
        // Otherwise, append the default backup filename.
        if (destinationFolder.toLowerCase().endsWith(".spv")) {
            filePath = folderPath;
        } else {
            filePath = folderPath.resolve("SecurePassVault_Backup.spv");
        }
        
        Path live = Path.of(utils.Constants.VAULT_FILE).toAbsolutePath().normalize();
        if (filePath.toAbsolutePath().normalize().equals(live) ||
                (java.nio.file.Files.exists(filePath) && java.nio.file.Files.isSameFile(filePath, live)))
            throw new java.io.IOException("Choose a backup destination different from the live vault.");
        VaultExporter.write(session, credentials, salt, iterations, filePath);
    }

    /**
     * Coordinates the import of the vault.
     */
    public static List<Credential> importVault(String backupFilePath, String masterPassword) throws Exception {
        Path filePath = Paths.get(backupFilePath);
        
        return VaultImporter.read(filePath, masterPassword);
    }
}
