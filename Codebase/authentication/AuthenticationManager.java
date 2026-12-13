package authentication;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import javax.crypto.SecretKey;
import storage.EncryptionUtil;
import storage.FileManager;
import utils.Constants;

/**
 * Handles user authentication, registrations, hashing verification, and session state.
 */
public class AuthenticationManager {

    private record Attempts(int count, long retryAfter) {}
    private static final java.util.LinkedHashMap<String, Attempts> attempts = new java.util.LinkedHashMap<>();
    private static String normalize(String name) { return name.strip().toLowerCase(java.util.Locale.ROOT); }

    public static boolean register(String username, String password) throws Exception {
        if (username == null || !utils.Validators.isValidUsername(username.strip()) || password == null
                || password.length() < 12 || password.length() > 1024 || !password.chars().anyMatch(Character::isUpperCase)
                || !password.chars().anyMatch(Character::isLowerCase) || !password.chars().anyMatch(Character::isDigit)
                || password.chars().allMatch(Character::isLetterOrDigit))
            throw new IllegalArgumentException("Use a valid username and a 12–1024 character password with upper/lower case, digit and symbol.");
        Map<String,User> registry = FileManager.loadUserRegistry();
        String key = normalize(username);
        if (registry.containsKey(key)) return false;
        User user = new User(username.strip(), null, EncryptionUtil.generateSalt());
        user.initializeEncryption();
        upgradeVerifier(user, password);
        registry.put(key, user);
        FileManager.saveUserRegistry(registry);
        return true;
    }

    private static String verifier(String password, byte[] salt, int iterations) throws Exception {
        byte[] bytes = EncryptionUtil.deriveKey(password, salt, iterations).getEncoded();
        try { return java.util.HexFormat.of().formatHex(bytes); }
        finally { java.util.Arrays.fill(bytes, (byte) 0); }
    }

    private static void upgradeVerifier(User user, String password) throws Exception {
        byte[] salt = EncryptionUtil.generateSalt();
        user.setVerifier(salt, verifier(password, salt, Constants.CURRENT_ITERATIONS));
    }

    public static synchronized Session login(String username, String password) throws Exception {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) return null;
        String key = normalize(username);
        Attempts previous = attempts.get(key);
        if (previous != null && previous.retryAfter() > System.nanoTime())
            throw new IllegalStateException("Too many attempts. Try again shortly.");
        Map<String,User> registry = FileManager.loadUserRegistry();
        User user = registry.get(key);
        if (user == null) return null;
        String candidate = user.legacy() ? hashPassword(password, user.getSalt()) :
                verifier(password, user.authSalt(), user.authIterations());
        if (!MessageDigest.isEqual(candidate.getBytes(StandardCharsets.US_ASCII), user.getPasswordHash().getBytes(StandardCharsets.US_ASCII))) {
            int count = previous == null ? 1 : Math.min(10, previous.count() + 1);
            if (attempts.size() >= 1024) attempts.pollFirstEntry();
            attempts.put(key, new Attempts(count, System.nanoTime() + (count < 5 ? 0L : (1L << (count-5)) * 1_000_000_000L)));
            return null;
        }
        SecretKey aes = EncryptionUtil.deriveKey(password, user.getSalt(), user.encryptionIterations());
        if (user.legacy()) {
            for (var record : user.getCredentials())
                EncryptionUtil.decrypt(record.getEncryptedPassword(), aes, record.getIv());
            upgradeVerifier(user, password);
            FileManager.saveUserRegistry(registry);
        }
        attempts.remove(key);
        return new Session(user.getUsername(), aes);
    }

    /**
     * Safely logs out the user by clearing sensitive session memory.
     */
    public static void logout(Session session) {
        if (session != null) {
            session.invalidate();
        }
    }

    /**
     * Hashes a password concatenated with a salt using SHA-256.
     */
    public static String hashPassword(String password, byte[] salt) throws Exception {
        try {
            MessageDigest digest = MessageDigest.getInstance(Constants.HASH_ALGORITHM);
            digest.update(salt);
            byte[] hashedBytes = digest.digest(password.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hashedBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new Exception("Error hashing password", e);
        }
    }
}
