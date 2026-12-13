package ui;

import authentication.Session;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import models.ActivityLogEntry;
import services.AppState;
import services.AuditService;
import services.VaultService;
import utils.Constants;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * System Information view displaying environment details, cryptographic configuration,
 * vault storage metrics, and authentication activity audit timestamps.
 */
public class SystemInfoView extends ScrollPane {

    private final VaultService vaultService;
    private final AuditService auditService;
    private final Stage stageOwner;

    private VBox contentBox;
    private VBox securityActivityBox;
    private Label lastLoginLabel;
    private Label lastLogoutLabel;
    private Label lastBackupLabel;
    private Label totalCredsLabel;

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss");

    public SystemInfoView(VaultService vaultService, AuditService auditService, Stage stageOwner) {
        this.vaultService = vaultService;
        this.auditService = auditService;
        this.stageOwner = stageOwner;

        setFitToWidth(true);
        setStyle("-fx-background-color: " + AppStyles.BG_COLOR + "; -fx-background: " + AppStyles.BG_COLOR + ";");

        initUI();
    }

    private void initUI() {
        contentBox = new VBox(24);
        contentBox.setPadding(new Insets(28));

        // Header
        VBox headerBox = new VBox(4);
        Label title = AppStyles.createTitle("System Information & Audit");
        Label subtitle = AppStyles.createSubtitle("Runtime environment, cryptographic standards, and security activity history");
        headerBox.getChildren().addAll(title, subtitle);

        // System & Vault Metrics Card
        VBox systemCard = new VBox(12);
        systemCard.setStyle(AppStyles.CARD_STYLE);
        systemCard.setPadding(new Insets(24));
        systemCard.getChildren().add(AppStyles.createHeader("Application & Vault Diagnostics"));

        Session session = AppState.getInstance().getCurrentSession();
        String username = session != null ? session.getUsername() : "User";

        String vaultPath = new File(Constants.VAULT_FILE).getAbsolutePath();
        int credCount = vaultService != null ? vaultService.getObservableCredentials().size() : 0;

        systemCard.getChildren().addAll(
                createDetailRow("APPLICATION NAME", "SecurePass Vault Desktop GUI"),
                createDetailRow("APPLICATION VERSION", "1.1.0"),
                createDetailRow("JAVA RUNTIME", System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")"),
                createDetailRow("JAVAFX RUNTIME", System.getProperty("javafx.version") != null ? System.getProperty("javafx.version") : "21.0.2"),
                createDetailRow("OPERATING SYSTEM", System.getProperty("os.name") + " (" + System.getProperty("os.arch") + ")"),
                createDetailRow("VAULT STATUS", "Active & Encrypted (Zero-Knowledge Architecture)"),
                createDetailRow("VAULT STORAGE FILE", vaultPath),
                createDetailRow("ACTIVE USER", username),
                totalCredsLabel = createDetailRowDynamic("STORED CREDENTIALS", String.valueOf(credCount))
        );

        // Cryptography Architecture Card
        VBox cryptoCard = new VBox(12);
        cryptoCard.setStyle(AppStyles.CARD_STYLE);
        cryptoCard.setPadding(new Insets(24));
        cryptoCard.getChildren().add(AppStyles.createHeader("Cryptographic Standards"));

        cryptoCard.getChildren().addAll(
                createDetailRow("SYMMETRIC CIPHER", "AES-256-GCM (128-bit authentication tag, 96-bit IV)"),
                createDetailRow("KEY DERIVATION", "PBKDF2 with HMAC-SHA256 (600,000 new; legacy encryption keys retained)"),
                createDetailRow("HASHING ALGORITHM", "PBKDF2-HMAC-SHA256 with independent authentication salt"),
                createDetailRow("BREACH AUDITING", "Have I Been Pwned API v3 (k-Anonymity SHA-1 prefix model)"),
                createDetailRow("MEMORY PROTECTION", "Session revoked on lock; best-effort key cleanup")
        );

        // Timestamps & Audit Card
        VBox timestampsCard = new VBox(14);
        timestampsCard.setStyle(AppStyles.CARD_STYLE);
        timestampsCard.setPadding(new Insets(24));

        HBox tsHeader = new HBox(12);
        tsHeader.setAlignment(Pos.CENTER_LEFT);
        Label tsTitle = AppStyles.createHeader("Security Timestamps");
        Region tsSpacer = new Region();
        HBox.setHgrow(tsSpacer, Priority.ALWAYS);

        Button clearHistoryBtn = new Button("🗑 Clear Activity History");
        clearHistoryBtn.setStyle(AppStyles.DANGER_BTN + " -fx-padding: 6 14; -fx-font-size: 12px;");
        clearHistoryBtn.setOnAction(e -> handleClearHistory());

        tsHeader.getChildren().addAll(tsTitle, tsSpacer, clearHistoryBtn);

        lastLoginLabel = createDetailRowDynamic("LAST SUCCESSFUL LOGIN", "--");
        lastLogoutLabel = createDetailRowDynamic("LAST LOGOUT", "--");
        lastBackupLabel = createDetailRowDynamic("LAST BACKUP / EXPORT", "--");

        timestampsCard.getChildren().addAll(tsHeader, lastLoginLabel, lastLogoutLabel, lastBackupLabel);

        // Authentication Activity Log Card
        VBox activityCard = new VBox(14);
        activityCard.setStyle(AppStyles.CARD_STYLE);
        activityCard.setPadding(new Insets(24));

        Label actTitle = AppStyles.createHeader("Security Activity Log");
        Label actSubtitle = new Label("Chronological record of authentication events and access timestamps.");
        actSubtitle.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 13px;");

        securityActivityBox = new VBox(8);
        activityCard.getChildren().addAll(actTitle, actSubtitle, securityActivityBox);

        contentBox.getChildren().addAll(headerBox, systemCard, cryptoCard, timestampsCard, activityCard);
        setContent(contentBox);

        refreshData();
    }

    public void refreshData() {
        Session session = AppState.getInstance().getCurrentSession();
        String username = session != null ? session.getUsername() : "";

        if (vaultService != null && totalCredsLabel != null) {
            updateDynamicRow(totalCredsLabel, String.valueOf(vaultService.getObservableCredentials().size()));
        }

        if (auditService != null && !username.isBlank()) {
            LocalDateTime lastLogin = auditService.getLastLogin(username);
            LocalDateTime lastLogout = auditService.getLastLogout(username);
            LocalDateTime lastBackup = auditService.getLastBackup(username);

            updateDynamicRow(lastLoginLabel, lastLogin != null ? lastLogin.format(DTF) : "No record");
            updateDynamicRow(lastLogoutLabel, lastLogout != null ? lastLogout.format(DTF) : "No record");
            updateDynamicRow(lastBackupLabel, lastBackup != null ? lastBackup.format(DTF) : "No backups recorded");

            // Populate activity logs
            securityActivityBox.getChildren().clear();
            List<ActivityLogEntry> logs = auditService.getLogsByCategory(username, ActivityLogEntry.Category.AUTHENTICATION);
            if (logs.isEmpty()) {
                Label emptyLabel = new Label("No authentication activity recorded yet.");
                emptyLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 13px;");
                securityActivityBox.getChildren().add(emptyLabel);
            } else {
                for (ActivityLogEntry log : logs) {
                    HBox row = new HBox(16);
                    row.setAlignment(Pos.CENTER_LEFT);
                    row.setStyle("-fx-background-color: -spv-bg; -fx-padding: 10 14; -fx-background-radius: 6px;");

                    Label timeLabel = new Label(log.getTimestamp().format(DTF));
                    timeLabel.setPrefWidth(180);
                    timeLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 12px; -fx-font-family: monospace;");

                    String actionColor = log.getAction().contains("Successful") ? AppStyles.SUCCESS_COLOR
                            : (log.getAction().contains("Failed") ? AppStyles.DANGER_COLOR : AppStyles.ACCENT_COLOR);
                    Label actionLabel = new Label(log.getAction());
                    actionLabel.setStyle("-fx-text-fill: " + actionColor + "; -fx-font-size: 13px; -fx-font-weight: bold;");

                    Label detailsLabel = new Label(log.getDetails());
                    detailsLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 13px;");

                    row.getChildren().addAll(timeLabel, actionLabel, detailsLabel);
                    securityActivityBox.getChildren().add(row);
                }
            }
        }
    }

    private void handleClearHistory() {
        Session session = AppState.getInstance().getCurrentSession();
        if (session == null) return;
        String username = session.getUsername();

        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "This will permanently remove recorded login, logout, backup, restore, import and export timestamps.",
                ButtonType.CANCEL,
                new ButtonType("Clear History", ButtonBar.ButtonData.OK_DONE)
        );
        confirm.setTitle("Clear activity history?");
        confirm.setHeaderText("Clear activity history?");
        confirm.initOwner(stageOwner);

        confirm.showAndWait().ifPresent(resp -> {
            if (resp.getButtonData() == ButtonBar.ButtonData.OK_DONE) {
                boolean cleared = auditService.clearLogs(username);
                if (cleared) {
                    refreshData();
                    Alert success = new Alert(Alert.AlertType.INFORMATION, "Activity history has been cleared successfully.", ButtonType.OK);
                    success.initOwner(stageOwner);
                    success.showAndWait();
                } else {
                    Alert err = new Alert(Alert.AlertType.ERROR, "Failed to clear activity history.", ButtonType.OK);
                    err.initOwner(stageOwner);
                    err.showAndWait();
                }
            }
        });
    }

    private HBox createDetailRow(String labelText, String valueText) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: -spv-bg; -fx-padding: 10 14; -fx-background-radius: 6px;");

        Label label = new Label(labelText);
        label.setPrefWidth(220);
        label.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        Label value = new Label(valueText);
        value.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 13px;");

        row.getChildren().addAll(label, value);
        return row;
    }

    private Label createDetailRowDynamic(String labelText, String initialValue) {
        HBox row = createDetailRow(labelText, initialValue);
        // Tag row with label text
        row.setUserData(labelText);
        return (Label) row.getChildren().get(1);
    }

    private void updateDynamicRow(Label valueLabel, String newValue) {
        if (valueLabel != null) {
            valueLabel.setText(newValue);
        }
    }
}
