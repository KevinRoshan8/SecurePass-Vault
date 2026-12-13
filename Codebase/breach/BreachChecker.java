package breach;

import java.io.IOException;
import java.util.List;

/**
 * Orchestrates password breach detection using k-anonymity.
 */
public class BreachChecker {

    private final HibpClient client;

    public BreachChecker() {
        this(new HibpClient());
    }

    public BreachChecker(HibpClient client) {
        this.client = client;
    }

    /**
     * Checks if a password has been breached using Have I Been Pwned.
     * Guarantees k-anonymity: only the first 5 characters of SHA-1 hash are transmitted.
     */
    public BreachResult checkPassword(String password) {
        if (password == null || password.isEmpty()) {
            return new BreachResult(false, 0, "NONE", "Password is empty.");
        }

        // 1. Generate SHA-1 Hash
        String sha1Hash = SHA1Hasher.hash(password);
        if (sha1Hash.length() != 40) {
            return new BreachResult(false, 0, "NONE", "Failed to compute SHA-1 hash.");
        }

        // 2. Splicing: Prefix (first 5 chars) and Suffix (remaining 35 chars)
        String prefix = sha1Hash.substring(0, 5);
        String suffix = sha1Hash.substring(5);

        try {
            // 3. Request suffix list
            List<String> suffixLines = client.getHashSuffixes(prefix);

            // 4. Compare locally
            for (String line : suffixLines) {
                String[] parts = line.split(":");
                if (parts.length >= 2) {
                    String responseSuffix = parts[0].trim();
                    if (responseSuffix.equalsIgnoreCase(suffix)) {
                        int breachCount;
                        try {
                            long count = Long.parseLong(parts[1].trim());
                            if (count == 0) continue; // HIBP padding, not exposure.
                            breachCount = (int) Math.min(Integer.MAX_VALUE, count);
                        } catch (NumberFormatException ignored) {
                            throw new IOException("Invalid exposure count.");
                        }
                        return new BreachResult(
                                true,
                                breachCount,
                                "CRITICAL",
                                "This password appeared in breach data. Replace it; this does not establish that this account was compromised."
                        );
                    }
                }
            }

            // If not found in suffix list
            return new BreachResult(
                    false,
                    0,
                    "NONE",
                    "No breaches detected. Your password is not known to be compromised."
            );

        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            // Gracefully handle network failures / offline mode / timeouts
            return new BreachResult(
                    false,
                    0,
                    "UNKNOWN",
                    "Breach check skipped: Have I Been Pwned API is offline or unreachable."
            );
        }
    }
}
