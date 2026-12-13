package ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import models.AtRiskCredential;
import storage.Credential;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Dedicated dialog displaying at-risk credentials with detailed explanations
 * and actionable remediation controls.
 */
public class AtRiskCredentialsDialog extends Stage {

    private final List<AtRiskCredential> atRiskList;
    private final Consumer<Credential> onGoToCredential;
    private final Consumer<String> onAnalyzePassword;
    private final Map<Credential, Boolean> revealStates = new HashMap<>();

    public AtRiskCredentialsDialog(
            Stage owner,
            List<AtRiskCredential> atRiskList,
            Consumer<Credential> onGoToCredential,
            Consumer<String> onAnalyzePassword
    ) {
        this.atRiskList = atRiskList != null ? atRiskList : List.of();
        this.onGoToCredential = onGoToCredential;
        this.onAnalyzePassword = onAnalyzePassword;

        initModality(Modality.WINDOW_MODAL);
        initOwner(owner);
        AppAssets.applyWindowIcon(this);
        setTitle("At-Risk Credentials — Security Diagnostics");
        setMinWidth(650);
        setMinHeight(520);

        initUI();
    }

    private void initUI() {
        VBox root = new VBox(20);
        root.setPadding(new Insets(24));
        root.setStyle(AppStyles.ROOT_STYLE);

        // Header
        VBox headerBox = new VBox(4);
        Label title = AppStyles.createTitle("At-Risk Credentials");
        Label subtitle = AppStyles.createSubtitle(
                atRiskList.isEmpty()
                        ? "All credentials satisfy security criteria."
                        : String.format("%d credential%s require immediate security attention.",
                        atRiskList.size(), atRiskList.size() == 1 ? " requires" : "s require")
        );
        headerBox.getChildren().addAll(title, subtitle);

        // Content ScrollPane
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: " + AppStyles.BG_COLOR + ";");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        VBox cardsContainer = new VBox(14);
        cardsContainer.setPadding(new Insets(4, 8, 4, 4));

        if (atRiskList.isEmpty()) {
            VBox cleanBox = new VBox(12);
            cleanBox.setAlignment(Pos.CENTER);
            cleanBox.setPadding(new Insets(40));
            cleanBox.setStyle(AppStyles.CARD_STYLE);

            Label iconLabel = new Label("🛡");
            iconLabel.setStyle("-fx-font-size: 36px;");
            Label cleanLabel = new Label("No credentials currently require attention.");
            cleanLabel.setStyle("-fx-text-fill: " + AppStyles.SUCCESS_COLOR + "; -fx-font-size: 16px; -fx-font-weight: bold;");
            cleanBox.getChildren().addAll(iconLabel, cleanLabel);
            cardsContainer.getChildren().add(cleanBox);
        } else {
            for (AtRiskCredential item : atRiskList) {
                cardsContainer.getChildren().add(createCredentialRiskCard(item));
            }
        }

        scrollPane.setContent(cardsContainer);

        // Footer
        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button closeBtn = new Button("Close Diagnostics");
        closeBtn.setStyle(AppStyles.SECONDARY_BTN);
        closeBtn.setOnAction(e -> close());
        footer.getChildren().add(closeBtn);

        root.getChildren().addAll(headerBox, scrollPane, footer);

        Scene scene = new Scene(root, 700, 580);
        setScene(scene);
    }

    private VBox createCredentialRiskCard(AtRiskCredential item) {
        Credential cred = item.getCredential();

        VBox card = new VBox(12);
        card.setStyle(AppStyles.CARD_STYLE);
        card.setPadding(new Insets(18));

        // Top Row: Service name, username, and Risk badge
        HBox topRow = new HBox(12);
        topRow.setAlignment(Pos.CENTER_LEFT);

        VBox infoBox = new VBox(2);
        Label serviceLabel = new Label(cred.getWebsite());
        serviceLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 16px; -fx-font-weight: bold;");
        Label userLabel = new Label("Username: " + cred.getUsername() + (cred.getCategory() != null && !cred.getCategory().isBlank() ? " • " + cred.getCategory() : ""));
        userLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 13px;");
        infoBox.getChildren().addAll(serviceLabel, userLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        String badgeColor = item.getRiskType() == AtRiskCredential.RiskType.BREACHED ? AppStyles.DANGER_COLOR : AppStyles.WARNING_COLOR;
        Label badge = new Label(item.getRiskBadge());
        badge.setStyle(String.format("-fx-background-color: %s; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 4 10; -fx-background-radius: 4px;", badgeColor));

        topRow.getChildren().addAll(infoBox, spacer, badge);

        // Explanation text
        Label explanation = new Label(item.getExplanation());
        explanation.setWrapText(true);
        explanation.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 13px; -fx-background-color: -spv-bg; -fx-padding: 8 12; -fx-background-radius: 6px;");

        // Password & Actions Row
        HBox actionsRow = new HBox(10);
        actionsRow.setAlignment(Pos.CENTER_LEFT);

        Label passTitle = new Label("Password: ");
        passTitle.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 12px; -fx-font-weight: bold;");

        Label passwordValue = new Label("••••••••••••");
        passwordValue.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 13px; -fx-font-family: monospace;");

        Button revealBtn = new Button("👁 Reveal Password");
        revealBtn.setStyle(AppStyles.SECONDARY_BTN + " -fx-padding: 6 12; -fx-font-size: 12px;");

        revealBtn.setOnAction(e -> {
            boolean isRevealed = revealStates.getOrDefault(cred, false);
            if (!isRevealed) {
                revealStates.put(cred, true);
                passwordValue.setText(cred.getPassword());
                revealBtn.setText("👁 Hide Password");

                // Auto hide after 8 seconds for privacy
                new Thread(() -> {
                    try {
                        Thread.sleep(8000);
                    } catch (InterruptedException ignored) {}
                    Platform.runLater(() -> {
                        if (revealStates.getOrDefault(cred, false)) {
                            revealStates.put(cred, false);
                            passwordValue.setText("••••••••••••");
                            revealBtn.setText("👁 Reveal Password");
                        }
                    });
                }).start();
            } else {
                revealStates.put(cred, false);
                passwordValue.setText("••••••••••••");
                revealBtn.setText("👁 Reveal Password");
            }
        });

        Button copyBtn = new Button("📋 Copy");
        copyBtn.setStyle(AppStyles.SECONDARY_BTN + " -fx-padding: 6 12; -fx-font-size: 12px;");
        copyBtn.setOnAction(e -> {
            SensitiveClipboard.copy(cred.getPassword());
            copyBtn.setText("✓ Copied");
            new Thread(() -> {
                try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
                Platform.runLater(() -> copyBtn.setText("📋 Copy"));
            }).start();
        });

        Region btnSpacer = new Region();
        HBox.setHgrow(btnSpacer, Priority.ALWAYS);

        Button analyzeBtn = new Button("🛡 Analyze Password");
        analyzeBtn.setStyle(AppStyles.SECONDARY_BTN + " -fx-padding: 6 12; -fx-font-size: 12px;");
        analyzeBtn.setOnAction(e -> {
            close();
            if (onAnalyzePassword != null) {
                onAnalyzePassword.accept(cred.getPassword());
            }
        });

        Button gotoBtn = new Button("Go to Credential ➔");
        gotoBtn.setStyle(AppStyles.PRIMARY_BTN + " -fx-padding: 6 14; -fx-font-size: 12px;");
        gotoBtn.setOnAction(e -> {
            close();
            if (onGoToCredential != null) {
                onGoToCredential.accept(cred);
            }
        });

        actionsRow.getChildren().addAll(passTitle, passwordValue, revealBtn, copyBtn, btnSpacer, analyzeBtn, gotoBtn);

        card.getChildren().addAll(topRow, explanation, actionsRow);
        return card;
    }
}
