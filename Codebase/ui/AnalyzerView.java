package ui;

import analyzer.PasswordAnalyzer;
import analyzer.StrengthReport;
import breach.BreachResult;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import services.SecurityService;

public class AnalyzerView extends ScrollPane {

    private final SecurityService securityService;
    private final PasswordAnalyzer analyzer = new PasswordAnalyzer();

    private PasswordField passwordField;
    private TextField passwordVisibleField;
    private ToggleButton revealBtn;
    private Button analyzeBtn;

    private Label scoreLabel;
    private Label riskLevelLabel;
    private Label poolEntropyLabel;
    private Label shannonEntropyLabel;

    private VBox checklistBox;
    private VBox warningsBox;
    private VBox suggestionsBox;
    private Label breachStatusLabel;
    private ProgressIndicator breachProgress;

    public AnalyzerView(SecurityService securityService) {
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
        Label title = AppStyles.createTitle("Password Strength & Entropy Analyzer");
        Label subtitle = AppStyles.createSubtitle("Deep inspection of mathematical randomness, dictionary matches, and patterns");
        headerBox.getChildren().addAll(title, subtitle);

        // Input Card
        VBox inputCard = new VBox(14);
        inputCard.setStyle(AppStyles.CARD_STYLE);
        inputCard.setPadding(new Insets(20));

        Label inputLabel = new Label("ENTER PASSWORD TO ANALYZE");
        inputLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        passwordField = new PasswordField();
        passwordField.setPromptText("Type or paste any password...");
        passwordField.setStyle(AppStyles.FIELD_STYLE);

        passwordVisibleField = new TextField();
        passwordVisibleField.setPromptText("Type or paste any password...");
        passwordVisibleField.setStyle(AppStyles.FIELD_STYLE);
        passwordVisibleField.setVisible(false);
        passwordVisibleField.setManaged(false);

        // Sync inputs
        passwordField.textProperty().addListener((obs, o, n) -> { if (!passwordVisibleField.getText().equals(n)) passwordVisibleField.setText(n); });
        passwordVisibleField.textProperty().addListener((obs, o, n) -> { if (!passwordField.getText().equals(n)) passwordField.setText(n); });

        StackPane inputStack = new StackPane(passwordField, passwordVisibleField);
        HBox.setHgrow(inputStack, Priority.ALWAYS);

        revealBtn = new ToggleButton("👁");
        revealBtn.setStyle(AppStyles.SECONDARY_BTN);
        revealBtn.setOnAction(e -> {
            boolean visible = revealBtn.isSelected();
            passwordVisibleField.setVisible(visible);
            passwordVisibleField.setManaged(visible);
            passwordField.setVisible(!visible);
            passwordField.setManaged(!visible);
        });

        analyzeBtn = new Button("ANALYZE PASSWORD");
        analyzeBtn.setStyle(AppStyles.PRIMARY_BTN);
        analyzeBtn.setOnAction(e -> runAnalysis());

        HBox inputRow = new HBox(10, inputStack, revealBtn, analyzeBtn);
        inputRow.setAlignment(Pos.CENTER_LEFT);

        inputCard.getChildren().addAll(inputLabel, inputRow);

        // Results Grid
        HBox scoreRow = new HBox(16);
        
        VBox scoreCard = createStatCard("SECURITY SCORE", scoreLabel = new Label("--"), AppStyles.ACCENT_COLOR);
        VBox riskCard = createStatCard("RISK LEVEL", riskLevelLabel = new Label("--"), AppStyles.TEXT_PRIMARY);
        VBox poolCard = createStatCard("POOL ENTROPY", poolEntropyLabel = new Label("-- bits"), AppStyles.SUCCESS_COLOR);
        VBox shannonCard = createStatCard("SHANNON ENTROPY", shannonEntropyLabel = new Label("-- bits"), AppStyles.SUCCESS_COLOR);

        scoreRow.getChildren().addAll(scoreCard, riskCard, poolCard, shannonCard);
        for (Node n : scoreRow.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);

        // Details Grid (Checklist | Breach Status | Warnings & Suggestions)
        HBox detailsRow = new HBox(16);

        // Left Column: Checklist & Breach
        VBox leftCol = new VBox(16);
        leftCol.setPrefWidth(350);

        VBox checklistCard = new VBox(14);
        checklistCard.setStyle(AppStyles.CARD_STYLE);
        checklistCard.setPadding(new Insets(20));
        checklistCard.getChildren().add(AppStyles.createHeader("Character & Length Audit"));
        checklistBox = new VBox(8);
        checklistCard.getChildren().add(checklistBox);

        VBox breachCard = new VBox(14);
        breachCard.setStyle(AppStyles.CARD_STYLE);
        breachCard.setPadding(new Insets(20));
        breachCard.getChildren().add(AppStyles.createHeader("Have I Been Pwned Leak Check"));
        
        breachStatusLabel = new Label("Not checked yet");
        breachStatusLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 14px;");
        breachProgress = new ProgressIndicator();
        breachProgress.setPrefSize(20, 20);
        breachProgress.setVisible(false);

        HBox breachBox = new HBox(10, breachProgress, breachStatusLabel);
        breachBox.setAlignment(Pos.CENTER_LEFT);
        breachCard.getChildren().add(breachBox);

        leftCol.getChildren().addAll(checklistCard, breachCard);

        // Right Column: Warnings & Suggestions
        VBox rightCol = new VBox(16);
        HBox.setHgrow(rightCol, Priority.ALWAYS);

        VBox warnCard = new VBox(14);
        warnCard.setStyle(AppStyles.CARD_STYLE);
        warnCard.setPadding(new Insets(20));
        warnCard.getChildren().add(AppStyles.createHeader("Audit Warnings"));
        warningsBox = new VBox(8);
        warnCard.getChildren().add(warningsBox);

        VBox sugCard = new VBox(14);
        sugCard.setStyle(AppStyles.CARD_STYLE);
        sugCard.setPadding(new Insets(20));
        sugCard.getChildren().add(AppStyles.createHeader("Actionable Suggestions"));
        suggestionsBox = new VBox(8);
        sugCard.getChildren().add(suggestionsBox);

        rightCol.getChildren().addAll(warnCard, sugCard);

        detailsRow.getChildren().addAll(leftCol, rightCol);

        contentBox.getChildren().addAll(headerBox, inputCard, scoreRow, detailsRow);
        setContent(contentBox);
    }

    private VBox createStatCard(String title, Label valLabel, String defaultColor) {
        VBox card = new VBox(8);
        card.setStyle(AppStyles.CARD_STYLE);
        card.setPadding(new Insets(16));

        Label tLabel = new Label(title);
        tLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        valLabel.setStyle("-fx-text-fill: " + defaultColor + "; -fx-font-size: 24px; -fx-font-weight: bold;");

        card.getChildren().addAll(tLabel, valLabel);
        return card;
    }

    public void analyzeExplicit(String password) {
        if (password != null) {
            passwordField.setText(password);
            passwordVisibleField.setText(password);
            runAnalysis();
        }
    }

    private void runAnalysis() {
        String pass = passwordField.getText();
        if (pass == null || pass.isEmpty()) return;

        StrengthReport report = analyzer.analyze(pass);

        // Update score & colors
        scoreLabel.setText(report.getScore() + " / 100");
        riskLevelLabel.setText(report.getRiskLevel());
        poolEntropyLabel.setText(String.format("%.1f bits", report.getPoolEntropy()));
        shannonEntropyLabel.setText(String.format("%.1f bits", report.getShannonEntropy()));

        String colorHex;
        if (report.getScore() >= 80) colorHex = AppStyles.SUCCESS_COLOR;
        else if (report.getScore() >= 60) colorHex = AppStyles.WARNING_COLOR;
        else colorHex = AppStyles.DANGER_COLOR;

        scoreLabel.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-size: 24px; -fx-font-weight: bold;");
        riskLevelLabel.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-size: 24px; -fx-font-weight: bold;");

        // Update checklist
        checklistBox.getChildren().clear();
        addChecklistItem("Minimum length (8+ chars)", report.isHasMinLength());
        addChecklistItem("Uppercase letter (A-Z)", report.isHasUppercase());
        addChecklistItem("Lowercase letter (a-z)", report.isHasLowercase());
        addChecklistItem("Digit (0-9)", report.isHasDigit());
        addChecklistItem("Special character (!@#$)", report.isHasSpecial());

        // Update warnings
        warningsBox.getChildren().clear();
        if (report.getWarnings().isEmpty()) {
            Label clean = new Label("✓ No security warnings found.");
            clean.setStyle("-fx-text-fill: " + AppStyles.SUCCESS_COLOR + ";");
            warningsBox.getChildren().add(clean);
        } else {
            for (String warn : report.getWarnings()) {
                Label l = new Label("⚠ " + warn);
                l.setStyle("-fx-text-fill: " + AppStyles.DANGER_COLOR + "; -fx-font-size: 13px;");
                warningsBox.getChildren().add(l);
            }
        }

        // Update suggestions
        suggestionsBox.getChildren().clear();
        if (report.getSuggestions().isEmpty()) {
            Label clean = new Label("✓ Password meets high security standards.");
            clean.setStyle("-fx-text-fill: " + AppStyles.SUCCESS_COLOR + ";");
            suggestionsBox.getChildren().add(clean);
        } else {
            for (String sug : report.getSuggestions()) {
                Label l = new Label("💡 " + sug);
                l.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 13px;");
                suggestionsBox.getChildren().add(l);
            }
        }

        // Run async breach check
        breachProgress.setVisible(true);
        breachStatusLabel.setText("Checking breach database...");
        breachStatusLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 13px;");

        Task<BreachResult> breachTask = securityService.checkBreachTask(pass);
        breachTask.setOnSucceeded(e -> {
            breachProgress.setVisible(false);
            BreachResult res = breachTask.getValue();
            if ("UNKNOWN".equalsIgnoreCase(res.getRiskLevel())) {
                breachStatusLabel.setText("Offline / Could not check HIBP API.");
                breachStatusLabel.setStyle("-fx-text-fill: " + AppStyles.WARNING_COLOR + "; -fx-font-size: 13px;");
            } else if (res.isBreached()) {
                breachStatusLabel.setText(String.format("🚨 LEAKED! Found in %d data breaches!", res.getBreachCount()));
                breachStatusLabel.setStyle("-fx-text-fill: " + AppStyles.DANGER_COLOR + "; -fx-font-weight: bold; -fx-font-size: 13px;");
            } else {
                breachStatusLabel.setText("No match in the checked dataset.");
                breachStatusLabel.setStyle("-fx-text-fill: " + AppStyles.SUCCESS_COLOR + "; -fx-font-weight: bold; -fx-font-size: 13px;");
            }
        });
        breachTask.setOnFailed(e -> {
            breachProgress.setVisible(false);
            breachStatusLabel.setText("Offline / Could not check HIBP API.");
            breachStatusLabel.setStyle("-fx-text-fill: " + AppStyles.WARNING_COLOR + "; -fx-font-size: 13px;");
        });

        Thread t = new Thread(breachTask);
        t.setDaemon(true);
        t.start();
    }

    private void addChecklistItem(String text, boolean passed) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        Label icon = new Label(passed ? "✓" : "✗");
        icon.setStyle("-fx-text-fill: " + (passed ? AppStyles.SUCCESS_COLOR : AppStyles.DANGER_COLOR) + "; -fx-font-weight: bold;");
        Label label = new Label(text);
        label.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 13px;");
        row.getChildren().addAll(icon, label);
        checklistBox.getChildren().add(row);
    }
}
