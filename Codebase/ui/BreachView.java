package ui;

import breach.BreachResult;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import services.SecurityService;

public class BreachView extends ScrollPane {

    private final SecurityService securityService;

    private PasswordField passwordField;
    private TextField passwordVisibleField;
    private ToggleButton revealBtn;
    private Button checkBtn;
    private ProgressIndicator progressIndicator;

    private Label resultStatusLabel;
    private Label occurrenceLabel;
    private VBox resultCard;

    public BreachView(SecurityService securityService) {
        this.securityService = securityService;

        setFitToWidth(true);
        setStyle("-fx-background-color: " + AppStyles.BG_COLOR + "; -fx-background: " + AppStyles.BG_COLOR + ";");

        initUI();
    }

    private void initUI() {
        VBox contentBox = new VBox(24);
        contentBox.setPadding(new Insets(28));

        // Header
        VBox headerBox = new VBox(4);
        Label title = AppStyles.createTitle("Have I Been Pwned Breach Diagnostics");
        Label subtitle = AppStyles.createSubtitle("Verify if your passwords appear in billions of exposed data breach records");
        headerBox.getChildren().addAll(title, subtitle);

        // Privacy Guarantee Card (k-Anonymity explanation)
        VBox privacyCard = new VBox(10);
        privacyCard.setStyle(AppStyles.CARD_STYLE);
        privacyCard.setPadding(new Insets(20));

        Label pTitle = AppStyles.createHeader("🔒 Zero-Knowledge & k-Anonymity Security");
        Label pDesc = new Label(
                "SecurePass Vault uses k-Anonymity to check passwords. Your actual password NEVER leaves your computer.\n" +
                "Only the first 5 characters of your password's SHA-1 hash are sent to the HIBP API. " +
                "The matching hash suffix check is performed 100% locally in RAM."
        );
        pDesc.setWrapText(true);
        pDesc.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 13px; -fx-line-spacing: 4px;");

        privacyCard.getChildren().addAll(pTitle, pDesc);

        // Input Card
        VBox inputCard = new VBox(14);
        inputCard.setStyle(AppStyles.CARD_STYLE);
        inputCard.setPadding(new Insets(20));

        Label inputLabel = new Label("ENTER PASSWORD TO VERIFY");
        inputLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        passwordField = new PasswordField();
        passwordField.setPromptText("Enter any password to test...");
        passwordField.setStyle(AppStyles.FIELD_STYLE);

        passwordVisibleField = new TextField();
        passwordVisibleField.setPromptText("Enter any password to test...");
        passwordVisibleField.setStyle(AppStyles.FIELD_STYLE);
        passwordVisibleField.setVisible(false);
        passwordVisibleField.setManaged(false);

        passwordField.textProperty().addListener((obs, o, n) -> { if (!passwordVisibleField.getText().equals(n)) passwordVisibleField.setText(n); });
        passwordVisibleField.textProperty().addListener((obs, o, n) -> { if (!passwordField.getText().equals(n)) passwordField.setText(n); });

        StackPane passStack = new StackPane(passwordField, passwordVisibleField);
        HBox.setHgrow(passStack, Priority.ALWAYS);

        revealBtn = new ToggleButton("👁");
        revealBtn.setStyle(AppStyles.SECONDARY_BTN);
        revealBtn.setOnAction(e -> {
            boolean visible = revealBtn.isSelected();
            passwordVisibleField.setVisible(visible);
            passwordVisibleField.setManaged(visible);
            passwordField.setVisible(!visible);
            passwordField.setManaged(!visible);
        });

        progressIndicator = new ProgressIndicator();
        progressIndicator.setPrefSize(24, 24);
        progressIndicator.setVisible(false);

        checkBtn = new Button("CHECK BREACH DATABASE");
        checkBtn.setStyle(AppStyles.PRIMARY_BTN);
        checkBtn.setOnAction(e -> handleCheck());

        HBox inputRow = new HBox(10, passStack, revealBtn, checkBtn, progressIndicator);
        inputRow.setAlignment(Pos.CENTER_LEFT);

        inputCard.getChildren().addAll(inputLabel, inputRow);

        // Result Card
        resultCard = new VBox(12);
        resultCard.setStyle(AppStyles.CARD_STYLE);
        resultCard.setPadding(new Insets(24));
        resultCard.setVisible(false);

        resultStatusLabel = new Label();
        resultStatusLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        occurrenceLabel = new Label();
        occurrenceLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 14px;");

        resultCard.getChildren().addAll(resultStatusLabel, occurrenceLabel);

        contentBox.getChildren().addAll(headerBox, privacyCard, inputCard, resultCard);
        setContent(contentBox);
    }

    private void handleCheck() {
        String pass = passwordField.getText();
        if (pass == null || pass.isEmpty()) return;

        progressIndicator.setVisible(true);
        checkBtn.setDisable(true);
        resultCard.setVisible(false);

        Task<BreachResult> task = securityService.checkBreachTask(pass);

        task.setOnSucceeded(e -> {
            progressIndicator.setVisible(false);
            checkBtn.setDisable(false);

            BreachResult res = task.getValue();
            resultCard.setVisible(true);

            if ("UNKNOWN".equalsIgnoreCase(res.getRiskLevel())) {
                resultStatusLabel.setText("⚠ COULD NOT CONNECT TO BREACH API");
                resultStatusLabel.setStyle("-fx-text-fill: " + AppStyles.WARNING_COLOR + "; -fx-font-size: 20px; -fx-font-weight: bold;");
                occurrenceLabel.setText("Network error or HIBP service unavailable. Please check your internet connection.");
            } else if (res.isBreached()) {
                resultStatusLabel.setText("🚨 THIS PASSWORD HAS BEEN LEAKED IN PUBLIC BREACHES!");
                resultStatusLabel.setStyle("-fx-text-fill: " + AppStyles.DANGER_COLOR + "; -fx-font-size: 20px; -fx-font-weight: bold;");
                occurrenceLabel.setText(String.format("Found %d times in Have I Been Pwned breach repositories. Replace this password. Exposure does not prove your account was compromised.", res.getBreachCount()));
            } else {
                resultStatusLabel.setText("No match in the checked dataset");
                resultStatusLabel.setStyle("-fx-text-fill: " + AppStyles.SUCCESS_COLOR + "; -fx-font-size: 20px; -fx-font-weight: bold;");
                occurrenceLabel.setText("This password was not found in any public HIBP leak datasets.");
            }
        });

        task.setOnFailed(e -> {
            progressIndicator.setVisible(false);
            checkBtn.setDisable(false);
            resultCard.setVisible(true);

            resultStatusLabel.setText("⚠ COULD NOT CONNECT TO BREACH API");
            resultStatusLabel.setStyle("-fx-text-fill: " + AppStyles.WARNING_COLOR + "; -fx-font-size: 20px; -fx-font-weight: bold;");
            occurrenceLabel.setText("Network error or HIBP service unavailable. Please check your internet connection.");
        });

        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }
}
