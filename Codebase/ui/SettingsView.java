package ui;

import authentication.Session;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import services.AppState;

import java.time.format.DateTimeFormatter;

public class SettingsView extends ScrollPane {

    public SettingsView() {
        setFitToWidth(true);
        setStyle("-fx-background-color: " + AppStyles.BG_COLOR + "; -fx-background: " + AppStyles.BG_COLOR + ";");

        initUI();
    }

    private void initUI() {
        VBox contentBox = new VBox(24);
        contentBox.setPadding(new Insets(28));

        // Header
        VBox headerBox = new VBox(4);
        Label title = AppStyles.createTitle("System Settings & Information");
        Label subtitle = AppStyles.createSubtitle("Vault session state, cryptographic standards, and environment details");
        headerBox.getChildren().addAll(title, subtitle);

        // Active Session Card
        VBox sessionCard = new VBox(14);
        sessionCard.setStyle(AppStyles.CARD_STYLE);
        sessionCard.setPadding(new Insets(24));

        sessionCard.getChildren().add(AppStyles.createHeader("Active Session Details"));

        Session session = AppState.getInstance().getCurrentSession();
        String username = session != null ? session.getUsername() : "N/A";
        String loginTime = session != null && session.getLoginTime() != null ?
                session.getLoginTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "N/A";

        sessionCard.getChildren().addAll(
                createDetailRow("ACTIVE USER", username),
                createDetailRow("LOGIN TIMESTAMP", loginTime),
                createDetailRow("ENCRYPTION KEY STATUS", "Released when locked")
        );

        // Master Password Policy Card
        VBox masterPassCard = new VBox(14);
        masterPassCard.setStyle(AppStyles.CARD_STYLE);
        masterPassCard.setPadding(new Insets(24));

        masterPassCard.getChildren().add(AppStyles.createHeader("Master Password Policy"));
        Label mpNotice = new Label(
                "Your master password is the cryptographic root key used to derive your AES-256 session key via PBKDF2 with SHA-256.\n" +
                "SecurePass Vault uses zero-knowledge architecture. Neither your master password nor plaintext credentials are stored anywhere unencrypted."
        );
        mpNotice.setWrapText(true);
        mpNotice.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 13px; -fx-line-spacing: 4px;");

        masterPassCard.getChildren().addAll(mpNotice);

        // About & Architecture Card
        VBox aboutCard = new VBox(14);
        aboutCard.setStyle(AppStyles.CARD_STYLE);
        aboutCard.setPadding(new Insets(24));

        aboutCard.getChildren().add(AppStyles.createHeader("About SecurePass Vault"));

        aboutCard.getChildren().addAll(
                createDetailRow("APPLICATION", "SecurePass Vault Desktop GUI"),
                createDetailRow("VERSION", "1.1.0"),
                createDetailRow("JAVA RUNTIME", System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")"),
                createDetailRow("JAVAFX SDK", "JavaFX 21"),
                createDetailRow("CRYPTOGRAPHY", "AES-256-GCM, PBKDF2WithHmacSHA256, SHA-256"),
                createDetailRow("BREACH AUDITING", "Have I Been Pwned k-Anonymity API v3"),
                createDetailRow("ENGINE MODULES", "analyzer, authentication, breach, dashboard, generator, models, similarity, storage, utils")
        );

        VBox preferences = new VBox(12);
        preferences.setStyle(AppStyles.CARD_STYLE);
        preferences.setPadding(new Insets(20));
        var theme = new javafx.scene.control.ComboBox<String>();
        theme.getItems().addAll("Dark", "Light");
        theme.setValue(utils.Preferences.get("theme", "Dark"));
        theme.setOnAction(e -> { utils.Preferences.set("theme", theme.getValue()); Theme.refresh(); });
        var network = new javafx.scene.control.CheckBox("Check password hash prefixes with Have I Been Pwned");
        network.setSelected(utils.Preferences.network());
        network.setOnAction(e -> utils.Preferences.set("network", Boolean.toString(network.isSelected())));
        preferences.getChildren().addAll(AppStyles.createHeader("Appearance & privacy"), new Label("Theme"), theme,
                new Label("Lock after inactivity (minutes)"), number("lock.minutes", 5, 240),
                new Label("Clear copied secrets after (seconds)"), number("clipboard.seconds", 30, 300), network);
        contentBox.getChildren().addAll(headerBox, preferences, sessionCard, masterPassCard, aboutCard);
        setContent(contentBox);
    }

    private javafx.scene.control.Spinner<Integer> number(String key, int fallback, int max) {
        var spinner = new javafx.scene.control.Spinner<Integer>(1, max, utils.Preferences.number(key, fallback, max));
        spinner.valueProperty().addListener((obs, old, value) -> utils.Preferences.set(key, value.toString()));
        return spinner;
    }

    private HBox createDetailRow(String labelText, String valueText) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: -spv-bg; -fx-padding: 10 14; -fx-background-radius: 6px;");

        Label label = new Label(labelText);
        label.setPrefWidth(200);
        label.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        Label value = new Label(valueText);
        value.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 13px;");

        row.getChildren().addAll(label, value);
        return row;
    }
}
