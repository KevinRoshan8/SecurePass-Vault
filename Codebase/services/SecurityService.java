package services;

import analyzer.PasswordAnalyzer;
import analyzer.StrengthReport;
import breach.BreachChecker;
import breach.BreachResult;
import dashboard.Dashboard;
import javafx.concurrent.Task;
import models.DashboardData;
import storage.Credential;

import java.util.List;

public class SecurityService {

    private final Dashboard dashboard = new Dashboard();
    private final PasswordAnalyzer analyzer = new PasswordAnalyzer();
    private final BreachChecker breachChecker = new BreachChecker();

    public Task<DashboardData> compileDashboardTask(List<Credential> credentials) {
        final List<Credential> snapshot = credentials != null ? new java.util.ArrayList<>(credentials) : new java.util.ArrayList<>();
        return SessionTasks.bind(AppState.getInstance().getCurrentSession(), () -> {
            return dashboard.compileData(snapshot);
        });
    }

    public StrengthReport analyzePassword(String password) {
        return analyzer.analyze(password);
    }

    public Task<BreachResult> checkBreachTask(String password) {
        return SessionTasks.bind(AppState.getInstance().getCurrentSession(), () -> {
            return breachChecker.checkPassword(password);
        });
    }
}
