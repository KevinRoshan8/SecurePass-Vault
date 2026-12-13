package similarity;

import java.util.ArrayList;
import java.util.List;
import storage.Credential;
import utils.Constants;

/**
 * Detects password similarity and reuse patterns across the vault using Levenshtein Distance.
 */
public class PasswordSimilarityDetector {

    /**
     * Scans all stored credentials for similarity and groups similar entries.
     */
    public List<SimilarityResult> detectSimilarities(List<Credential> credentials) {
        List<SimilarityResult> results = new ArrayList<>();
        if (credentials == null || credentials.size() < 2) {
            return results;
        }

        // Pairwise comparison of passwords
        for (int i = 0; i < credentials.size(); i++) {
            Credential c1 = credentials.get(i);
            if (c1 == null || c1.getPassword() == null) continue;
            for (int j = i + 1; j < credentials.size(); j++) {
                Credential c2 = credentials.get(j);
                if (c2 == null || c2.getPassword() == null) continue;

                if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
                String left = c1.getPassword(), right = c2.getPassword();
                int length = Math.max(left.length(), right.length());
                if (Math.min(left.length(), right.length()) * 100.0 < length * Constants.SIMILARITY_THRESHOLD_PCT) continue;
                int distance = left.equals(right) ? 0 : calculateLevenshteinDistance(left, right);
                double similarityPct = length == 0 ? 100 : (1.0 - (double) distance / length) * 100;

                if (similarityPct >= Constants.SIMILARITY_THRESHOLD_PCT) {
                    String riskLevel;
                    String recommendation;

                    if (similarityPct == 100.0) {
                        riskLevel = "CRITICAL";
                        recommendation = String.format(
                                "CRITICAL REUSE: Both records (\"%s\" and \"%s\") use identical passwords. " +
                                "If one is compromised, both are compromised! Generate a unique password for one.",
                                c1.getWebsite(), c2.getWebsite()
                        );
                    } else if (similarityPct >= 85.0) {
                        riskLevel = "HIGH";
                        recommendation = String.format(
                                "HIGH SIMILARITY (%.1f%%): Passwords for \"%s\" and \"%s\" are highly similar. " +
                                "Change one to prevent pattern-guessing attacks.",
                                similarityPct, c1.getWebsite(), c2.getWebsite()
                        );
                    } else {
                        riskLevel = "MEDIUM";
                        recommendation = String.format(
                                "MEDIUM SIMILARITY (%.1f%%): Passwords for \"%s\" and \"%s\" show variations of a shared root. " +
                                "Consider replacing with a generated password.",
                                similarityPct, c1.getWebsite(), c2.getWebsite()
                        );
                    }

                    results.add(new SimilarityResult(c1, c2, distance, similarityPct, riskLevel, recommendation));
                }
            }
        }

        return results;
    }

    /**
     * Calculates the percentage similarity of two strings.
     */
    public static double calculateSimilarityPercentage(String s1, String s2) {
        if (s1 == null || s2 == null) return 0.0;
        if (s1.equals(s2)) return 100.0;

        int maxLength = Math.max(s1.length(), s2.length());
        if (maxLength == 0) return 100.0;

        int distance = calculateLevenshteinDistance(s1, s2);
        return (1.0 - (double) distance / maxLength) * 100.0;
    }

    /**
     * Standard dynamic programming implementation of Levenshtein Distance.
     */
    public static int calculateLevenshteinDistance(String s1, String s2) {
        if (s1 == null) return s2 == null ? 0 : s2.length();
        if (s2 == null) return s1.length();

        int len1 = s1.length();
        int len2 = s2.length();

        int[] row = new int[len2 + 1];
        for (int j = 0; j <= len2; j++) row[j] = j;
        for (int i = 1; i <= len1; i++) {
            int diagonal = row[0];
            row[0] = i;
            for (int j = 1; j <= len2; j++) {
                int above = row[j];
                int substitution = diagonal + (s1.charAt(i-1) == s2.charAt(j-1) ? 0 : 1);
                row[j] = Math.min(substitution, 1 + Math.min(row[j-1], above));
                diagonal = above;
            }
        }
        return row[len2];
    }
}
