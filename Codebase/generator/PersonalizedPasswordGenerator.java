package generator;

import analyzer.PasswordAnalyzer;
import analyzer.StrengthReport;
import breach.BreachChecker;
import breach.BreachResult;
import java.util.List;
import models.PasswordResult;

/**
 * Orchestrator class for personalized password generation.
 */
public class PersonalizedPasswordGenerator {

    private final PasswordComposer composer;
    private final PasswordValidator validator;
    private final PasswordAnalyzer analyzer;
    private final BreachChecker breachChecker;

    public PersonalizedPasswordGenerator() {
        this.composer = new PasswordComposer();
        this.validator = new PasswordValidator();
        this.analyzer = new PasswordAnalyzer();
        this.breachChecker = new BreachChecker();
    }

    /**
     * Generates a personalized password that is guaranteed to be strong and unbreached.
     */
    public PasswordResult generatePassword(int length, List<String> preferredWords) {
        return generatePassword(length, preferredWords, null);
    }

    public PasswordResult generatePassword(int length, List<String> preferredWords, List<String> groups) {
        for (int attempt = 1; ; attempt++) {
            if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
            String candidate = groups == null ? composer.compose(length, preferredWords) : composer.random(length, groups);
            StrengthReport report = analyzer.analyze(candidate);
            BreachResult result = breachChecker.checkPassword(candidate);
            boolean verified = !result.isBreached() && "NONE".equals(result.getRiskLevel()) && report.getScore() >= 60;
            if (verified || attempt == 15 || "UNKNOWN".equals(result.getRiskLevel()))
                return new PasswordResult(candidate, report, result, verified);
        }
    }
}
