package ui;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import models.PasswordResult;
import services.GeneratorService;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class GeneratorView extends ScrollPane {

    private final GeneratorService generatorService;

    private Spinner<Integer> lengthSpinner;
    private TextField hintsField;
    private final List<CheckBox> types = List.of(new CheckBox("Uppercase"), new CheckBox("Lowercase"),
            new CheckBox("Digits"), new CheckBox("Symbols"));
    private Button generateBtn;

    private TextField resultField;
    private Button copyBtn;

    private Label resultScoreLabel;
    private Label resultRiskLabel;
    private Label resultBreachLabel;
    private ProgressIndicator progressIndicator;

    public GeneratorView(GeneratorService generatorService) {
        this.generatorService = generatorService;

        setFitToWidth(true);
        setStyle("-fx-background-color: " + AppStyles.BG_COLOR + "; -fx-background: " + AppStyles.BG_COLOR + ";");

        initUI();
    }

    private void initUI() {
        VBox contentBox = new VBox(24);
        contentBox.setPadding(new Insets(28));

        // Header
        VBox headerBox = new VBox(4);
        Label title = AppStyles.createTitle("Password generator");
        Label subtitle = AppStyles.createSubtitle("Leave hints empty for random generation. Personal words make a password easier to guess.");
        headerBox.getChildren().addAll(title, subtitle);

        // Control Settings Card
        VBox settingsCard = new VBox(16);
        settingsCard.setStyle(AppStyles.CARD_STYLE);
        settingsCard.setPadding(new Insets(20));
        settingsCard.getChildren().add(AppStyles.createHeader("Generator Controls"));

        // Length control
        Label lengthLabel = new Label("PASSWORD LENGTH (8 - 64 CHARACTERS)");
        lengthLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        lengthSpinner = new Spinner<>(8, 64, 16);
        lengthSpinner.setEditable(true);
        lengthSpinner.setStyle(AppStyles.FIELD_STYLE);
        lengthSpinner.setPrefWidth(120);

        // Preferred words control
        Label hintsLabel = new Label("OPTIONAL PREFERRED WORD HINTS (COMMA SEPARATED)");
        hintsLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        hintsField = new TextField();
        hintsField.setPromptText("e.g. coffee, falcon, ocean");
        hintsField.setStyle(AppStyles.FIELD_STYLE);

        progressIndicator = new ProgressIndicator();
        progressIndicator.setPrefSize(24, 24);
        progressIndicator.setVisible(false);

        generateBtn = new Button("⚡ GENERATE SECURE PASSWORD");
        generateBtn.setStyle(AppStyles.PRIMARY_BTN);
        generateBtn.setOnAction(e -> handleGenerate());

        HBox characterTypes = new HBox(12);
        for (CheckBox box : types) {
            box.setSelected(true);
            box.disableProperty().bind(hintsField.textProperty().isNotEmpty());
            characterTypes.getChildren().add(box);
        }
        HBox btnBox = new HBox(12, generateBtn, progressIndicator);
        btnBox.setAlignment(Pos.CENTER_LEFT);

        settingsCard.getChildren().addAll(
                lengthLabel, lengthSpinner, characterTypes,
                hintsLabel, hintsField,
                btnBox
        );

        // Result Display Card
        VBox resultCard = new VBox(16);
        resultCard.setStyle(AppStyles.CARD_STYLE);
        resultCard.setPadding(new Insets(24));
        resultCard.getChildren().add(AppStyles.createHeader("Generated Result"));

        resultField = new PasswordField();
        resultField.setEditable(false);
        resultField.setPromptText("Click generate to create a password...");
        resultField.setStyle(AppStyles.FIELD_STYLE + " -fx-font-size: 18px; -fx-font-family: 'Consolas', monospace; -fx-font-weight: bold;");
        HBox.setHgrow(resultField, Priority.ALWAYS);

        copyBtn = new Button("📋 Copy to Clipboard");
        copyBtn.setStyle(AppStyles.SECONDARY_BTN + " -fx-font-size: 14px;");
        copyBtn.setOnAction(e -> handleCopy());

        TextField visible = new TextField();
        visible.setEditable(false);
        visible.textProperty().bind(resultField.textProperty());
        CheckBox reveal = new CheckBox("Reveal");
        visible.visibleProperty().bind(reveal.selectedProperty());
        resultField.visibleProperty().bind(reveal.selectedProperty().not());
        StackPane display = new StackPane(resultField, visible);
        HBox.setHgrow(display, Priority.ALWAYS);
        HBox resultRow = new HBox(12, display, reveal, copyBtn);
        resultRow.setAlignment(Pos.CENTER_LEFT);

        // Result Metrics Badges
        HBox metricsRow = new HBox(16);
        metricsRow.getChildren().addAll(
                createBadgeBox("SCORE", resultScoreLabel = new Label("--"), AppStyles.ACCENT_COLOR),
                createBadgeBox("RISK LEVEL", resultRiskLabel = new Label("--"), AppStyles.TEXT_PRIMARY),
                createBadgeBox("HIBP STATUS", resultBreachLabel = new Label("--"), AppStyles.SUCCESS_COLOR)
        );
        for (Node n : metricsRow.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);

        resultCard.getChildren().addAll(resultRow, metricsRow);

        contentBox.getChildren().addAll(headerBox, settingsCard, resultCard);
        setContent(contentBox);
    }

    private VBox createBadgeBox(String labelText, Label valLabel, String colorHex) {
        VBox card = new VBox(6);
        card.setStyle("-fx-background-color: -spv-bg; -fx-padding: 12 16; -fx-background-radius: 8px;");

        Label t = new Label(labelText);
        t.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 10px; -fx-font-weight: bold;");

        valLabel.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-size: 16px; -fx-font-weight: bold;");

        card.getChildren().addAll(t, valLabel);
        return card;
    }

    private void handleGenerate() {
        int length = lengthSpinner.getValue();
        String hintsText = hintsField.getText();

        List<String> hints = List.of();
        if (hintsText != null && !hintsText.isBlank()) {
            hints = Arrays.stream(hintsText.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
        }

        List<String> selected = new java.util.ArrayList<>();
        String[] alphabets = {"ABCDEFGHIJKLMNOPQRSTUVWXYZ","abcdefghijklmnopqrstuvwxyz","0123456789","!@#$%^&*_-+="};
        for (int i = 0; i < types.size(); i++) if (types.get(i).isSelected()) selected.add(alphabets[i]);
        if (hints.isEmpty() && selected.isEmpty()) {
            resultRiskLabel.setText("Select a character type");
            return;
        }
        progressIndicator.setVisible(true);
        generateBtn.setDisable(true);

        Task<PasswordResult> task = generatorService.generatePasswordTask(length, hints, hints.isEmpty() ? selected : null);

        task.setOnSucceeded(e -> {
            progressIndicator.setVisible(false);
            generateBtn.setDisable(false);

            PasswordResult result = task.getValue();
            resultField.setText(result.getPassword());

            resultScoreLabel.setText(result.getStrengthReport().getScore() + " / 100");
            resultRiskLabel.setText(result.getStrengthReport().getRiskLevel());

            if ("UNKNOWN".equalsIgnoreCase(result.getBreachResult().getRiskLevel())) {
                resultBreachLabel.setText("OFFLINE / UNCHECKED");
                resultBreachLabel.setStyle("-fx-text-fill: " + AppStyles.WARNING_COLOR + "; -fx-font-size: 16px; -fx-font-weight: bold;");
            } else if (result.getBreachResult().isBreached()) {
                resultBreachLabel.setText("BREACHED (" + result.getBreachResult().getBreachCount() + " times)");
                resultBreachLabel.setStyle("-fx-text-fill: " + AppStyles.DANGER_COLOR + "; -fx-font-size: 16px; -fx-font-weight: bold;");
            } else {
                resultBreachLabel.setText("NOT FOUND");
                resultBreachLabel.setStyle("-fx-text-fill: " + AppStyles.SUCCESS_COLOR + "; -fx-font-size: 16px; -fx-font-weight: bold;");
            }
        });

        task.setOnFailed(e -> {
            progressIndicator.setVisible(false);
            generateBtn.setDisable(false);
            System.err.println("Password generation failed: " + task.getException());
        });

        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    private void handleCopy() {
        String pass = resultField.getText();
        if (pass != null && !pass.isEmpty()) {
            SensitiveClipboard.copy(pass);

            copyBtn.setText("✓ Copied!");
            new Thread(() -> {
                try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
                javafx.application.Platform.runLater(() -> copyBtn.setText("📋 Copy to Clipboard"));
            }).start();
        }
    }
}
