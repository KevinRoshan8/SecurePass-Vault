package ui;

import analyzer.PasswordAnalyzer;
import analyzer.StrengthReport;
import generator.PersonalizedPasswordGenerator;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import models.PasswordResult;
import storage.Credential;

import java.time.LocalDateTime;
import java.util.List;

public class CredentialDialog extends Stage {

    private final PasswordAnalyzer analyzer = new PasswordAnalyzer();
    private final PersonalizedPasswordGenerator generator = new PersonalizedPasswordGenerator();

    private final Credential existingCredential;
    private final int credentialIndex;
    private Credential resultCredential = null;

    private TextField websiteField;
    private TextField usernameField;
    private PasswordField passwordField;
    private TextField passwordVisibleField;
    private ComboBox<String> categoryCombo;
    private Label strengthMeterLabel;
    private ProgressBar strengthProgressBar;
    private ToggleButton revealBtn;

    public CredentialDialog(Stage owner, Credential existingCredential, int credentialIndex) {
        this.existingCredential = existingCredential;
        this.credentialIndex = credentialIndex;

        initModality(Modality.WINDOW_MODAL);
        initOwner(owner);
        AppAssets.applyWindowIcon(this);
        setTitle(existingCredential == null ? "Add New Credential" : "Edit Credential");

        VBox root = new VBox(18);
        root.setPadding(new Insets(24));
        root.setStyle(AppStyles.ROOT_STYLE);
        root.setPrefWidth(440);

        Label title = AppStyles.createHeader(existingCredential == null ? "Add Credential" : "Edit Credential");

        // Website / Service field
        websiteField = new TextField();
        websiteField.setPromptText("e.g. github.com");
        websiteField.setStyle(AppStyles.FIELD_STYLE);
        VBox websiteBox = createFormGroup("WEBSITE / APPLICATION", websiteField);

        // Username field
        usernameField = new TextField();
        usernameField.setPromptText("e.g. user@example.com");
        usernameField.setStyle(AppStyles.FIELD_STYLE);
        VBox usernameBox = createFormGroup("USERNAME / EMAIL", usernameField);

        // Password field + Eye Toggle + Generate Button
        passwordField = new PasswordField();
        passwordField.setPromptText("Enter password");
        passwordField.setStyle(AppStyles.FIELD_STYLE);

        passwordVisibleField = new TextField();
        passwordVisibleField.setPromptText("Enter password");
        passwordVisibleField.setStyle(AppStyles.FIELD_STYLE);
        passwordVisibleField.setVisible(false);
        passwordVisibleField.setManaged(false);

        // Sync text between passwordField and passwordVisibleField
        passwordField.textProperty().addListener((obs, oldV, newV) -> {
            if (!passwordVisibleField.getText().equals(newV)) {
                passwordVisibleField.setText(newV);
            }
            updateStrengthMeter(newV);
        });
        passwordVisibleField.textProperty().addListener((obs, oldV, newV) -> {
            if (!passwordField.getText().equals(newV)) {
                passwordField.setText(newV);
            }
            updateStrengthMeter(newV);
        });

        StackPane passStack = new StackPane(passwordField, passwordVisibleField);
        HBox.setHgrow(passStack, Priority.ALWAYS);

        revealBtn = new ToggleButton("👁");
        revealBtn.setStyle(AppStyles.SECONDARY_BTN + " -fx-padding: 8 12;");
        revealBtn.setOnAction(e -> {
            boolean isVisible = revealBtn.isSelected();
            passwordVisibleField.setVisible(isVisible);
            passwordVisibleField.setManaged(isVisible);
            passwordField.setVisible(!isVisible);
            passwordField.setManaged(!isVisible);
        });

        Button genBtn = new Button("⚡ Generate");
        genBtn.setStyle(AppStyles.SECONDARY_BTN + " -fx-padding: 8 12;");
        genBtn.setOnAction(e -> generatePassword());

        HBox passRow = new HBox(8, passStack, revealBtn, genBtn);
        passRow.setAlignment(Pos.CENTER_LEFT);

        // Strength meter display
        strengthProgressBar = new ProgressBar(0);
        strengthProgressBar.setMaxWidth(Double.MAX_VALUE);
        strengthProgressBar.setStyle("-fx-accent: " + AppStyles.ACCENT_COLOR + ";");
        strengthMeterLabel = new Label("Strength: Not calculated");
        strengthMeterLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 12px;");
        VBox strengthBox = new VBox(4, strengthMeterLabel, strengthProgressBar);

        VBox passGroup = createFormGroup("PASSWORD", passRow);
        passGroup.getChildren().add(strengthBox);

        // Category combo box
        categoryCombo = new ComboBox<>();
        categoryCombo.setEditable(true);
        categoryCombo.getItems().addAll("General", "Work", "Personal", "Finance", "Social Media", "Developer");
        categoryCombo.setValue("General");
        categoryCombo.setMaxWidth(Double.MAX_VALUE);
        categoryCombo.setStyle(AppStyles.FIELD_STYLE);
        VBox categoryBox = createFormGroup("CATEGORY", categoryCombo);

        // Populate fields if editing
        if (existingCredential != null) {
            websiteField.setText(existingCredential.getWebsite());
            websiteField.setDisable(true); // Keep website key locked in edit mode
            usernameField.setText(existingCredential.getUsername());
            usernameField.setDisable(true); // Keep username key locked in edit mode
            passwordField.setText(existingCredential.getPassword());
            categoryCombo.setValue(existingCredential.getCategory() != null ? existingCredential.getCategory() : "General");
        }

        // Action Buttons
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle(AppStyles.SECONDARY_BTN);
        cancelBtn.setOnAction(e -> close());

        Button saveBtn = new Button(existingCredential == null ? "Add Credential" : "Save Changes");
        saveBtn.setStyle(AppStyles.PRIMARY_BTN);
        saveBtn.setOnAction(e -> handleSave());

        HBox actions = new HBox(12, cancelBtn, saveBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(
                title,
                websiteBox,
                usernameBox,
                passGroup,
                categoryBox,
                actions
        );

        setScene(new Scene(root));
    }

    private VBox createFormGroup(String labelText, javafx.scene.Node control) {
        VBox box = new VBox(6);
        Label label = new Label(labelText);
        label.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 11px; -fx-font-weight: bold;");
        box.getChildren().addAll(label, control);
        return box;
    }

    private void updateStrengthMeter(String pass) {
        if (pass == null || pass.isEmpty()) {
            strengthProgressBar.setProgress(0);
            strengthMeterLabel.setText("Strength: Empty");
            return;
        }

        StrengthReport report = analyzer.analyze(pass);
        double progress = report.getScore() / 100.0;
        strengthProgressBar.setProgress(progress);

        String colorHex;
        if (report.getScore() >= 80) colorHex = AppStyles.SUCCESS_COLOR;
        else if (report.getScore() >= 60) colorHex = AppStyles.WARNING_COLOR;
        else colorHex = AppStyles.DANGER_COLOR;

        strengthProgressBar.setStyle("-fx-accent: " + colorHex + ";");
        strengthMeterLabel.setText(String.format("Strength: %s (%d/100)", report.getRiskLevel(), report.getScore()));
        strengthMeterLabel.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-size: 12px;");
    }

    private void generatePassword() {
        passwordField.setText(new generator.PasswordComposer().compose(20, List.of()));
    }

    private void handleSave() {
        String website = websiteField.getText().trim();
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        String category = categoryCombo.getEditor().getText().isBlank() ? "General" : categoryCombo.getEditor().getText().strip();

        if (website.isEmpty() || username.isEmpty() || password.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "All fields are required.", ButtonType.OK);
            alert.initOwner(this);
            alert.showAndWait();
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        if (existingCredential == null) {
            resultCredential = new Credential(website, username, password, category, now, now);
        } else {
            resultCredential = new Credential(
                    existingCredential.getWebsite(),
                    existingCredential.getUsername(),
                    password,
                    category,
                    existingCredential.getCreatedDate(),
                    now
            );
        }

        close();
    }

    public Credential showAndGetResult() {
        showAndWait();
        return resultCredential;
    }
}
