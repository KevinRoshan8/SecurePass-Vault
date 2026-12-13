package models;

import analyzer.StrengthReport;
import storage.Credential;

/**
 * Encapsulates an identified security risk associated with a specific vault credential.
 */
public class AtRiskCredential {

    public enum RiskType {
        BREACHED,
        WEAK_PASSWORD,
        REUSED_PASSWORD,
        PATTERN_VARIATION
    }

    private final Credential credential;
    private final RiskType riskType;
    private final String riskBadge;
    private final String explanation;
    private final int breachCount;
    private final StrengthReport strengthReport;

    public AtRiskCredential(Credential credential, RiskType riskType, String riskBadge, String explanation, int breachCount, StrengthReport strengthReport) {
        this.credential = credential;
        this.riskType = riskType;
        this.riskBadge = riskBadge;
        this.explanation = explanation;
        this.breachCount = breachCount;
        this.strengthReport = strengthReport;
    }

    public Credential getCredential() {
        return credential;
    }

    public RiskType getRiskType() {
        return riskType;
    }

    public String getRiskBadge() {
        return riskBadge;
    }

    public String getExplanation() {
        return explanation;
    }

    public int getBreachCount() {
        return breachCount;
    }

    public StrengthReport getStrengthReport() {
        return strengthReport;
    }
}
