package ui;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import models.DashboardData;
import services.AppState;
import services.SecurityService;
import services.VaultService;
import similarity.SimilarityResult;
import storage.Credential;

import java.util.List;
import java.util.function.Consumer;

public class DashboardView extends ScrollPane {

    private final VaultService vaultService;
    private final SecurityService securityService;
    private final Stage stageOwner;
    private Consumer<Credential> onGoToCredential;
    private Consumer<String> onAnalyzePassword;

    private VBox contentBox;
    private final VBox distribution = new VBox(8);
    private Label scoreLabel;
    private Label totalLabel;
    private Label weakLabel;
    private Label breachedLabel;
    private Label entropyLabel;
    private VBox recommendationsBox;
    private VBox similarityBox;
    private ProgressIndicator loadingIndicator;
    private Button refreshButton;
    private DashboardData currentData;

    public DashboardView(VaultService vaultService, SecurityService securityService, Stage stageOwner) {
        this.vaultService = vaultService;
        this.securityService = securityService;
        this.stageOwner = stageOwner;

        setFitToWidth(true);
        setStyle("-fx-background-color: " + AppStyles.BG_COLOR + "; -fx-background: " + AppStyles.BG_COLOR + ";");
        initUI();
        loadDashboardData();
    }

    public void setNavigationCallbacks(Consumer<Credential> onGoToCredential, Consumer<String> onAnalyzePassword) {
        this.onGoToCredential = onGoToCredential;
        this.onAnalyzePassword = onAnalyzePassword;
    }

    private void initUI() {
        contentBox = new VBox(24);
        contentBox.setPadding(new Insets(28));

        // Header section
        HBox headerBox = new HBox();
        headerBox.setAlignment(Pos.CENTER_LEFT);
        
        VBox titleBox = new VBox(4);
        Label title = AppStyles.createTitle("Security Dashboard");
        String username = AppState.getInstance().getCurrentSession() != null ? AppState.getInstance().getCurrentSession().getUsername() : "User";
        Label subtitle = AppStyles.createSubtitle("Vault metrics and breach diagnostics for " + username);
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        loadingIndicator = new ProgressIndicator();
        loadingIndicator.setPrefSize(24, 24);
        loadingIndicator.setVisible(false);

        refreshButton = new Button("Refresh Diagnostics");
        refreshButton.setStyle(AppStyles.SECONDARY_BTN);
        refreshButton.setOnAction(e -> loadDashboardData());

        HBox actions = new HBox(12, loadingIndicator, refreshButton);
        actions.setAlignment(Pos.CENTER_RIGHT);

        headerBox.getChildren().addAll(titleBox, spacer, actions);

        // Metric Cards Grid
        HBox cardsGrid = new HBox(16);
        cardsGrid.getChildren().addAll(
                createMetricCard("SECURITY SCORE", scoreLabel = new Label("--"), AppStyles.ACCENT_COLOR),
                createMetricCard("TOTAL CREDENTIALS", totalLabel = new Label("0"), AppStyles.TEXT_PRIMARY),
                createMetricCard("WEAK PASSWORDS", weakLabel = new Label("0"), AppStyles.WARNING_COLOR),
                createMetricCard("BREACHED PASSWORDS", breachedLabel = new Label("0"), AppStyles.DANGER_COLOR),
                createMetricCard("POOL ESTIMATE", entropyLabel = new Label("0 bits"), AppStyles.SUCCESS_COLOR)
        );
        for (Node card : cardsGrid.getChildren()) {
            HBox.setHgrow(card, Priority.ALWAYS);
        }

        // Recommendations Section
        VBox recCard = new VBox(14);
        recCard.setStyle(AppStyles.CARD_STYLE);
        recCard.setPadding(new Insets(20));
        Label recTitle = AppStyles.createHeader("Security Recommendations");
        recommendationsBox = new VBox(12);
        recCard.getChildren().addAll(recTitle, recommendationsBox);

        // Similarity Section
        VBox simCard = new VBox(14);
        simCard.setStyle(AppStyles.CARD_STYLE);
        simCard.setPadding(new Insets(20));
        Label simTitle = AppStyles.createHeader("Password Reuse & Pattern Similarity");
        similarityBox = new VBox(10);
        simCard.getChildren().addAll(simTitle, similarityBox);

        contentBox.getChildren().addAll(headerBox, cardsGrid, distribution, recCard, simCard);
        setContent(contentBox);
    }

    private VBox createMetricCard(String title, Label valueLabel, String colorHex) {
        VBox card = new VBox(10);
        card.setStyle(AppStyles.CARD_STYLE);
        card.setPadding(new Insets(18));
        card.setAlignment(Pos.CENTER_LEFT);

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        valueLabel.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-size: 28px; -fx-font-weight: bold;");

        card.getChildren().addAll(titleLabel, valueLabel);
        return card;
    }

    public void loadDashboardData() {
        loadingIndicator.setVisible(true);
        refreshButton.setDisable(true);

        List<Credential> credentials = new java.util.ArrayList<>(vaultService.getObservableCredentials());
        Task<DashboardData> task = securityService.compileDashboardTask(credentials);

        task.setOnSucceeded(e -> {
            loadingIndicator.setVisible(false);
            refreshButton.setDisable(false);

            DashboardData data = task.getValue();
            this.currentData = data;
            updateUI(data);
        });

        task.setOnFailed(e -> {
            loadingIndicator.setVisible(false);
            refreshButton.setDisable(false);
            System.err.println("Failed to compile dashboard metrics: " + task.getException());
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void updateUI(DashboardData data) {
        scoreLabel.setText(data.getTotalCredentials() == 0 ? "—" : data.getOverallScore() + " / 100");
        if (data.getOverallScore() >= 80) scoreLabel.setStyle("-fx-text-fill: " + AppStyles.SUCCESS_COLOR + "; -fx-font-size: 28px; -fx-font-weight: bold;");
        else if (data.getOverallScore() >= 60) scoreLabel.setStyle("-fx-text-fill: " + AppStyles.WARNING_COLOR + "; -fx-font-size: 28px; -fx-font-weight: bold;");
        else scoreLabel.setStyle("-fx-text-fill: " + AppStyles.DANGER_COLOR + "; -fx-font-size: 28px; -fx-font-weight: bold;");

        totalLabel.setText(String.valueOf(data.getTotalCredentials()));
        weakLabel.setText(String.valueOf(data.getWeakCount()));
        breachedLabel.setText(String.valueOf(data.getBreachedCount()));
        entropyLabel.setText(String.format("%.1f bits", data.getAverageEntropy()));

        distribution.getChildren().clear();
        if (data.getTotalCredentials() > 0) {
            int[] counts = {data.getWeakCount(), data.getMediumCount(), data.getStrongCount()};
            String[] names = {"Weak", "Moderate", "Strong"};
            for (int i = 0; i < counts.length; i++) {
                var bar = new ProgressBar((double) counts[i] / data.getTotalCredentials());
                bar.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(bar, Priority.ALWAYS);
                distribution.getChildren().add(new HBox(12, new Label(names[i] + "  " + counts[i]), bar));
            }
        }
        // Populate recommendations
        recommendationsBox.getChildren().clear();
        for (String rec : data.getRecommendations()) {
            HBox item = new HBox(10);
            item.setAlignment(Pos.CENTER_LEFT);
            Label bullet = new Label("•");
            bullet.setStyle("-fx-text-fill: " + AppStyles.ACCENT_COLOR + "; -fx-font-size: 16px;");
            Label text = new Label(rec);
            text.setWrapText(true);
            text.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 14px;");
            item.getChildren().addAll(bullet, text);
            recommendationsBox.getChildren().add(item);
        }

        // Actionable View At-Risk Credentials button if risks exist
        if (!data.getAtRiskCredentials().isEmpty()) {
            HBox actionRow = new HBox(12);
            actionRow.setAlignment(Pos.CENTER_LEFT);
            actionRow.setPadding(new Insets(6, 0, 0, 0));

            int atRiskCount = data.getAtRiskCredentials().size();
            Button viewRisksBtn = new Button(String.format("🚨 View At-Risk Credentials (%d)", atRiskCount));
            viewRisksBtn.setStyle(data.getBreachedCount() > 0 ? AppStyles.DANGER_BTN : AppStyles.PRIMARY_BTN);
            viewRisksBtn.setOnAction(e -> {
                AtRiskCredentialsDialog dialog = new AtRiskCredentialsDialog(
                        stageOwner,
                        data.getAtRiskCredentials(),
                        onGoToCredential,
                        onAnalyzePassword
                );
                dialog.showAndWait();
            });

            Label hintLabel = new Label(String.format("%d credential%s immediate attention.",
                    atRiskCount, atRiskCount == 1 ? " requires" : "s require"));
            hintLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 13px;");

            actionRow.getChildren().addAll(viewRisksBtn, hintLabel);
            recommendationsBox.getChildren().add(actionRow);
        }

        // Populate similarities
        similarityBox.getChildren().clear();
        List<SimilarityResult> similarities = data.getSimilarityResults();
        if (similarities.isEmpty()) {
            Label cleanLabel = new Label("No password reuse or close variations detected. Great job!");
            cleanLabel.setStyle("-fx-text-fill: " + AppStyles.SUCCESS_COLOR + "; -fx-font-size: 14px;");
            similarityBox.getChildren().add(cleanLabel);
        } else {
            for (SimilarityResult sim : similarities) {
                HBox row = new HBox(12);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setStyle("-fx-background-color: -spv-bg; -fx-padding: 10 14; -fx-background-radius: 6px;");

                String color = sim.getSimilarityPercentage() == 100.0 ? AppStyles.DANGER_COLOR : AppStyles.WARNING_COLOR;
                Label badge = new Label(String.format("%.0f%% MATCH", sim.getSimilarityPercentage()));
                badge.setStyle("-fx-background-color: " + color + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 4 8; -fx-background-radius: 4px;");

                Label desc = new Label(String.format("'%s' (%s) and '%s' (%s)",
                        sim.getCredential1().getWebsite(), sim.getCredential1().getUsername(),
                        sim.getCredential2().getWebsite(), sim.getCredential2().getUsername()));
                desc.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 13px;");

                row.getChildren().addAll(badge, desc);
                similarityBox.getChildren().add(row);
            }
        }
    }
}
