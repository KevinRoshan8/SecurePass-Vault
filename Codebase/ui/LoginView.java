package ui;

import breach.BreachResult;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import services.AuthService;

import java.io.File;
import java.io.InputStream;

public class LoginView extends StackPane {

    private final AuthService authService;
    private final Runnable onLoginSuccess;

    private boolean isRegisterMode = false;

    private TextField usernameField;
    private PasswordField passwordField;
    private PasswordField confirmPasswordField;
    private VBox confirmPasswordBox;
    private Label titleLabel;
    private Label subtitleLabel;
    private Button actionButton;
    private Button toggleModeButton;
    private Label statusLabel;
    private ProgressIndicator progressIndicator;

    // Password requirements checklist labels for registration
    private VBox requirementsBox;
    private Label reqMinLength;
    private Label reqUpper;
    private Label reqLower;
    private Label reqDigit;
    private Label reqSpecial;
    private Label reqStrong;
    private Label reqNotCommon;
    private Label reqBreach;
    private Label reqMatch;

    public LoginView(AuthService authService, Runnable onLoginSuccess) {
        this.authService = authService;
        this.onLoginSuccess = onLoginSuccess;

        setStyle(AppStyles.ROOT_STYLE);
        initUI();
    }

    private void initUI() {
        VBox card = new VBox(10);
        card.setMaxWidth(500);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.setStyle(AppStyles.CARD_STYLE);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(20, 32, 20, 32));

        // App Logo
        ImageView logoView = AppAssets.createLogoImageView(42);

        // App Header
        VBox headerBox = new VBox(6);
        headerBox.setAlignment(Pos.CENTER);
        titleLabel = AppStyles.createTitle("SecurePass Vault");
        subtitleLabel = AppStyles.createSubtitle("Your Digital Fortress.");
        headerBox.getChildren().addAll(logoView, titleLabel, subtitleLabel);

        // Fields
        VBox usernameBox = createFieldBox("USERNAME", usernameField = new TextField());
        usernameField.setPromptText("Enter your username");
        usernameField.setStyle(AppStyles.FIELD_STYLE);

        VBox passwordBox = createFieldBox("MASTER PASSWORD", passwordField = new PasswordField());
        passwordField.setPromptText("Enter your master password");
        passwordField.setStyle(AppStyles.FIELD_STYLE);

        TextField visible = new TextField();
        visible.setStyle(AppStyles.FIELD_STYLE);
        visible.textProperty().bindBidirectional(passwordField.textProperty());
        CheckBox show = new CheckBox("Show master password");
        visible.visibleProperty().bind(show.selectedProperty());
        visible.managedProperty().bind(show.selectedProperty());
        passwordField.visibleProperty().bind(show.selectedProperty().not());
        passwordField.managedProperty().bind(show.selectedProperty().not());
        passwordBox.getChildren().addAll(visible, show);
        confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Confirm your master password");
        confirmPasswordField.setStyle(AppStyles.FIELD_STYLE);
        confirmPasswordBox = createFieldBox("CONFIRM MASTER PASSWORD", confirmPasswordField);
        confirmPasswordBox.setVisible(false);
        confirmPasswordBox.setManaged(false);

        // Live validation listeners
        passwordField.textProperty().addListener((obs, oldV, newV) -> {
            if (isRegisterMode) {
                updateRequirementIndicators(newV, confirmPasswordField.getText());
            }
        });
        confirmPasswordField.textProperty().addListener((obs, oldV, newV) -> {
            if (isRegisterMode) {
                updateRequirementIndicators(passwordField.getText(), newV);
            }
        });

        // Requirements Box
        requirementsBox = createRequirementsBox();
        requirementsBox.setVisible(false);
        requirementsBox.setManaged(false);

        // Status message
        statusLabel = new Label();
        statusLabel.setWrapText(true);
        statusLabel.setStyle("-fx-text-fill: " + AppStyles.DANGER_COLOR + "; -fx-font-size: 13px;");
        statusLabel.setVisible(false);
        statusLabel.managedProperty().bind(statusLabel.visibleProperty());

        // Progress indicator
        progressIndicator = new ProgressIndicator();
        progressIndicator.setPrefSize(24, 24);
        progressIndicator.setVisible(false);

        // Buttons
        actionButton = new Button("UNLOCK VAULT");
        actionButton.setDefaultButton(true);
        actionButton.setMaxWidth(Double.MAX_VALUE);
        actionButton.setStyle(AppStyles.PRIMARY_BTN);
        actionButton.setOnAction(e -> handleAction());

        HBox buttonBox = new HBox(10, actionButton, progressIndicator);
        buttonBox.setAlignment(Pos.CENTER);

        toggleModeButton = new Button("Don't have a vault? Create new master vault");
        toggleModeButton.setStyle("-fx-background-color: transparent; -fx-text-fill: " + AppStyles.ACCENT_COLOR + "; -fx-cursor: hand; -fx-font-size: 13px;");
        toggleModeButton.setOnAction(e -> toggleMode());

        // Check if vault has registered users, otherwise default to Register mode
        try { if (!authService.hasRegisteredUsers()) {
            setMode(true);
            statusLabel.setText("Your Digital Fortress.");
            statusLabel.setStyle("-fx-text-fill: " + AppStyles.ACCENT_COLOR + "; -fx-font-size: 13px;");
            statusLabel.setVisible(true);
        }

        } catch (IllegalStateException unreadable) {
            showError(unreadable.getMessage());
            actionButton.setDisable(true);
            toggleModeButton.setDisable(true);
        }
        card.getChildren().addAll(
                headerBox,
                usernameBox,
                passwordBox,
                confirmPasswordBox,
                requirementsBox,
                statusLabel,
                buttonBox,
                toggleModeButton
        );

        StackPane centered = new StackPane(card);
        centered.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(centered);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        getChildren().add(scroll);
    }

    public void locked() {
        titleLabel.setText("Vault locked");
        subtitleLabel.setText("Sign in again to access your credentials.");
    }

    private VBox createFieldBox(String labelText, TextField field) {
        VBox box = new VBox(6);
        Label label = new Label(labelText);
        label.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 11px; -fx-font-weight: bold;");
        box.getChildren().addAll(label, field);
        return box;
    }

    private VBox createRequirementsBox() {
        VBox box = new VBox(5);
        box.setStyle("-fx-background-color: -spv-bg; -fx-padding: 12; -fx-background-radius: 6px; -fx-border-color: " + AppStyles.BORDER_COLOR + "; -fx-border-radius: 6px;");

        Label title = new Label("Password Requirements");
        title.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 12px; -fx-font-weight: bold;");

        reqMinLength = createCheckLabel("At least 12 characters");
        reqUpper = createCheckLabel("Uppercase letter (A-Z)");
        reqLower = createCheckLabel("Lowercase letter (a-z)");
        reqDigit = createCheckLabel("Number (0-9)");
        reqSpecial = createCheckLabel("Special character (!@#$%...)");
        reqStrong = createCheckLabel("Strong password entropy");
        reqNotCommon = createCheckLabel("Not a common password");
        reqBreach = createCheckLabel("Online exposure check when available");
        reqMatch = createCheckLabel("Passwords match");

        GridPane checks = new GridPane();
        checks.setHgap(20);
        checks.setVgap(3);
        Label[] rules = {reqMinLength, reqDigit, reqUpper, reqLower, reqSpecial, reqStrong, reqNotCommon, reqMatch};
        for (int i=0; i<rules.length; i++) checks.add(rules[i], i % 2, i / 2);
        box.getChildren().addAll(title, checks, reqBreach);
        return box;
    }

    private Label createCheckLabel(String text) {
        Label l = new Label("○ " + text);
        l.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 12px;");
        return l;
    }

    private void updateRequirementIndicators(String password, String confirm) {
        AuthService.PasswordValidation val = authService.validateLocalPassword(password);

        setCheckState(reqMinLength, "At least 12 characters", val.minLength());
        setCheckState(reqUpper, "Uppercase letter (A-Z)", val.hasUpper());
        setCheckState(reqLower, "Lowercase letter (a-z)", val.hasLower());
        setCheckState(reqDigit, "Number (0-9)", val.hasDigit());
        setCheckState(reqSpecial, "Special character (!@#$%...)", val.hasSpecial());
        setCheckState(reqStrong, "Strong password entropy", val.strong());
        setCheckState(reqNotCommon, "Not a common password", !password.isEmpty() && val.notCommon());

        boolean match = !password.isEmpty() && password.equals(confirm);
        setCheckState(reqMatch, "Passwords match", match);

        reqBreach.setText(utils.Preferences.network() ? "Exposure check on creation, when online" : "Exposure check disabled");
    }

    private void setCheckState(Label label, String text, boolean passed) {
        if (passed) {
            label.setText("✓ " + text);
            label.setStyle("-fx-text-fill: " + AppStyles.SUCCESS_COLOR + "; -fx-font-size: 12px; -fx-font-weight: bold;");
        } else {
            label.setText("○ " + text);
            label.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 12px;");
        }
    }

    private void toggleMode() {
        setMode(!isRegisterMode);
    }

    private void setMode(boolean registerMode) {
        this.isRegisterMode = registerMode;
        statusLabel.setVisible(false);

        if (isRegisterMode) {
            titleLabel.setText("Create Master Vault");
            subtitleLabel.setText("Set up your master credentials and encryption key");
            actionButton.setText("CREATE MASTER VAULT");
            toggleModeButton.setText("Already have a vault? Unlock existing vault");
            confirmPasswordBox.setVisible(true);
            confirmPasswordBox.setManaged(true);
            requirementsBox.setVisible(true);
            requirementsBox.setManaged(true);
            updateRequirementIndicators(passwordField.getText(), confirmPasswordField.getText());
        } else {
            titleLabel.setText("SecurePass Vault");
            subtitleLabel.setText("Your Digital Fortress.");
            actionButton.setText("UNLOCK VAULT");
            toggleModeButton.setText("Don't have a vault? Create new master vault");
            confirmPasswordBox.setVisible(false);
            confirmPasswordBox.setManaged(false);
            requirementsBox.setVisible(false);
            requirementsBox.setManaged(false);
        }
    }

    private void handleAction() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        statusLabel.setVisible(false);

        if (username.isEmpty()) {
            showError("Please enter a username.");
            return;
        }
        if (password.isEmpty()) {
            showError("Please enter your master password.");
            return;
        }

        if (isRegisterMode) {
            String confirmPass = confirmPasswordField.getText();
            if (!password.equals(confirmPass)) {
                showError("Master passwords do not match.");
                return;
            }

            AuthService.PasswordValidation val = authService.validateLocalPassword(password);
            if (!val.minLength()) {
                showError("Master password must be at least 12 characters.");
                return;
            }
            if (!val.hasUpper() || !val.hasLower() || !val.hasDigit() || !val.hasSpecial()) {
                showError("Master password must contain uppercase, lowercase, numbers, and special characters.");
                return;
            }
            if (!val.notCommon()) {
                showError("Master password rejected: Known common weak password.");
                return;
            }
            if (!val.strong()) {
                showError("Master password is too weak. Please choose a stronger passphrase.");
                return;
            }

        }
        boolean registering = isRegisterMode;
        progressIndicator.setVisible(true);
        actionButton.setDisable(true);
        toggleModeButton.setDisable(true);
        Task<AuthService.AuthResult> task = new Task<>() {
            @Override protected AuthService.AuthResult call() {
                return registering ? authService.register(username, password) : authService.login(username, password);
            }
        };
        task.setOnSucceeded(event -> {
            progressIndicator.setVisible(false);
            actionButton.setDisable(false);
            toggleModeButton.setDisable(false);
            if (task.getValue().success()) {
                passwordField.clear();
                confirmPasswordField.clear();
                onLoginSuccess.run();
            } else showError(task.getValue().message());
        });
        task.setOnFailed(event -> {
            progressIndicator.setVisible(false);
            actionButton.setDisable(false);
            toggleModeButton.setDisable(false);
            showError("Cannot open vault. Preserve the file and check recovery instructions.");
        });
        Thread worker = new Thread(task);
        worker.setDaemon(true);
        worker.start();
    }

    private void showError(String msg) {
        statusLabel.setText(msg);
        statusLabel.setStyle("-fx-text-fill: " + AppStyles.DANGER_COLOR + "; -fx-font-size: 13px;");
        statusLabel.setVisible(true);
    }
}
