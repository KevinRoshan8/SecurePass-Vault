package authentication;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import models.CredentialRecord;

/**
 * Serializable User entity representing account registration details and vault data.
 */
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String username;
    private String passwordHash;
    private int authVersion;
    private int authIterations;
    private String authAlgorithm;
    private byte[] authSalt;
    private int encryptionIterations;

    public boolean legacy() { return authVersion == 0; }
    public byte[] authSalt() { return authSalt.clone(); }
    public int authIterations() { return authIterations; }
    public int encryptionIterations() {
        return encryptionIterations == 0 ? utils.Constants.PBKDF2_ITERATIONS : encryptionIterations;
    }
    public void initializeEncryption() { encryptionIterations = utils.Constants.CURRENT_ITERATIONS; }
    public void setVerifier(byte[] salt, String hash) {
        authSalt = salt.clone();
        passwordHash = hash;
        authIterations = utils.Constants.CURRENT_ITERATIONS;
        authAlgorithm = utils.Constants.KDF_ALGORITHM;
        authVersion = 1;
    }
    public boolean validVerifier() {
        return passwordHash != null && passwordHash.matches("[0-9a-f]{64}")
                && (encryptionIterations == 0 || encryptionIterations == utils.Constants.CURRENT_ITERATIONS)
                && (legacy() ? authSalt == null && authAlgorithm == null :
                    authVersion == 1 && utils.Constants.KDF_ALGORITHM.equals(authAlgorithm)
                    && authIterations == utils.Constants.CURRENT_ITERATIONS && authSalt != null && authSalt.length == 16);
    }
    private final byte[] salt; // Unique salt for hashing and key derivation
    private List<CredentialRecord> credentials; // Encrypted credentials list
    private List<models.ActivityLogEntry> activityLogs; // Audit history logs

    public User(String username, String passwordHash, byte[] salt) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.credentials = new ArrayList<>();
        this.activityLogs = new ArrayList<>();
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public byte[] getSalt() {
        return salt.clone();
    }

    public List<CredentialRecord> getCredentials() {
        if (credentials == null) {
            credentials = new ArrayList<>();
        }
        return credentials;
    }

    public void setCredentials(List<CredentialRecord> credentials) {
        this.credentials = credentials;
    }

    public List<models.ActivityLogEntry> getActivityLogs() {
        if (activityLogs == null) {
            activityLogs = new ArrayList<>();
        }
        return activityLogs;
    }

    public void setActivityLogs(List<models.ActivityLogEntry> activityLogs) {
        this.activityLogs = activityLogs != null ? activityLogs : new ArrayList<>();
    }
}
