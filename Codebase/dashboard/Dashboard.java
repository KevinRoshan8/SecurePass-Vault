package dashboard;

import analyzer.PasswordAnalyzer;
import analyzer.StrengthReport;
import breach.BreachChecker;
import breach.BreachResult;
import java.util.ArrayList;
import java.util.List;
import models.DashboardData;
import similarity.PasswordSimilarityDetector;
import similarity.SimilarityResult;
import storage.Credential;

/**
 * Aggregates security metrics and suggestions into a dashboard view.
 */
public class Dashboard {

    private final PasswordAnalyzer analyzer;
    private final BreachChecker breachChecker;
    private final PasswordSimilarityDetector similarityDetector;

    public Dashboard() {
        this.analyzer = new PasswordAnalyzer();
        this.breachChecker = new BreachChecker();
        this.similarityDetector = new PasswordSimilarityDetector();
    }

    /**
     * Compiles detailed security metrics across all credentials in active vault memory.
     */
    public DashboardData compileData(List<Credential> credentials) {
        if (credentials == null || credentials.isEmpty()) {
            return new DashboardData(0, 0, 0, 0, 0, 0.0, 0, new ArrayList<>(), List.of("No credentials stored. Start by adding one!"), new ArrayList<>());
        }

        int total = credentials.size();
        int weakCount = 0;
        int mediumCount = 0;
        int strongCount = 0;
        int breachedCount = 0;
        double totalEntropy = 0;

        List<StrengthReport> reports = new ArrayList<>();
        List<BreachResult> breaches = new ArrayList<>();
        List<models.AtRiskCredential> atRiskList = new ArrayList<>();

        for (Credential cred : credentials) {
            if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
            // Analyze strength
            StrengthReport report = analyzer.analyze(cred.getPassword());
            reports.add(report);

            if (report.getScore() < 60) {
                weakCount++;
            } else if (report.getScore() < 80) {
                mediumCount++;
            } else {
                strongCount++;
            }

            totalEntropy += report.getPoolEntropy();

            // Analyze breach status
            BreachResult breach = breachChecker.checkPassword(cred.getPassword());
            breaches.add(breach);
            if (breach.isBreached()) {
                breachedCount++;
                atRiskList.add(new models.AtRiskCredential(
                        cred,
                        models.AtRiskCredential.RiskType.BREACHED,
                        "BREACHED",
                        String.format("Found in %d known public breach repository records. Exposes your account to credential stuffing attacks. Change immediately!", breach.getBreachCount()),
                        breach.getBreachCount(),
                        report
                ));
            } else if (report.getScore() < 60) {
                atRiskList.add(new models.AtRiskCredential(
                        cred,
                        models.AtRiskCredential.RiskType.WEAK_PASSWORD,
                        "WEAK PASSWORD",
                        String.format("Password score is %d/100 (%s). %s",
                                report.getScore(),
                                report.getRiskLevel(),
                                report.getWarnings().isEmpty() ? "Extend length and include symbols." : String.join(" ", report.getWarnings())),
                        0,
                        report
                ));
            }
        }

        // Run similarity detection
        List<SimilarityResult> similarityResults = similarityDetector.detectSimilarities(credentials);

        // Compute overall score
        int score = SecurityScore.calculateScore(reports, breaches, similarityResults);

        // Generate custom security suggestions
        List<String> recommendations = new ArrayList<>();
        if (breachedCount > 0) {
            recommendations.add(String.format("CRITICAL: %d %s found in known breach data.",
                    breachedCount, breachedCount == 1 ? "credential has been" : "credentials have been"));
        }
        if (weakCount > 0) {
            recommendations.add(String.format("WARNING: %d %s weak passwords (score < 60). Replace with secure random passwords.",
                    weakCount, weakCount == 1 ? "credential has" : "credentials have"));
        }
        
        // Count exact duplicates
        int identicalCount = 0;
        for (SimilarityResult s : similarityResults) {
            if (s.getSimilarityPercentage() == 100.0) {
                identicalCount++;
            }
        }
        if (identicalCount > 0) {
            recommendations.add(String.format("HIGH RISK: Identical password reuse detected in %d credential pairs. Ensure each account has a unique password.", identicalCount));
        }
        if (similarityResults.size() > identicalCount) {
            recommendations.add("Pattern variations detected (similar passwords). Use completely distinct phrases for each website.");
        }

        long unknown = breaches.stream().filter(b -> "UNKNOWN".equals(b.getRiskLevel())).count();
        if (unknown > 0) recommendations.add(unknown + " exposure checks unverified. Recheck when online.");
        if (recommendations.isEmpty()) recommendations.add("No issues detected by the completed checks.");

        double avgEntropy = totalEntropy / total;

        return new DashboardData(
                total,
                weakCount,
                mediumCount,
                strongCount,
                breachedCount,
                avgEntropy,
                score,
                similarityResults,
                recommendations,
                atRiskList
        );
    }
}
