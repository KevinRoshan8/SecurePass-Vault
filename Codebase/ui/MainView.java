package ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import services.*;

import java.io.File;
import java.io.InputStream;

public class MainView extends BorderPane {

    private final Stage stage;
    private final AuthService authService;
    private final VaultService vaultService;
    private final SecurityService securityService;
    private final BackupService backupService;
    private final GeneratorService generatorService;
    private final Runnable onLogout;

    private VBox sidebar;
    private StackPane contentArea;

    private Button currentActiveNavButton = null;

    // View instances
    private DashboardView dashboardView;
    private VaultView vaultView;
    private AnalyzerView analyzerView;
    private GeneratorView generatorView;
    private BreachView breachView;
    private BackupView backupView;
    private SystemInfoView systemInfoView;

    private Button btnDashboard;
    private Button btnVault;
    private Button btnAnalyzer;
    private Button btnGenerator;
    private Button btnBreach;
    private Button btnBackup;
    private Button btnSystemInfo;

    public MainView(
            Stage stage,
            AuthService authService,
            VaultService vaultService,
            SecurityService securityService,
            BackupService backupService,
            GeneratorService generatorService,
            Runnable onLogout
    ) {
        this.stage = stage;
        this.authService = authService;
        this.vaultService = vaultService;
        this.securityService = securityService;
        this.backupService = backupService;
        this.generatorService = generatorService;
        this.onLogout = onLogout;

        setStyle(AppStyles.ROOT_STYLE);
        initUI();
    }

    private void initUI() {
        // Initialize views
        dashboardView = new DashboardView(vaultService, securityService, stage);
        vaultView = new VaultView(vaultService, stage);
        analyzerView = new AnalyzerView(securityService);
        generatorView = new GeneratorView(generatorService);
        breachView = new BreachView(securityService);
        backupView = new BackupView(backupService, stage);
        systemInfoView = new SystemInfoView(vaultService, authService.getAuditService(), stage);

        // Build Sidebar
        sidebar = new VBox();
        sidebar.setMinWidth(218);
        sidebar.setPrefWidth(218);
        sidebar.setStyle(AppStyles.SIDEBAR_STYLE);
        sidebar.setPadding(new Insets(20, 0, 20, 0));

        // Brand Logo & Title
        HBox brandHeader = new HBox(10);
        brandHeader.setAlignment(Pos.CENTER_LEFT);
        brandHeader.setPadding(new Insets(0, 12, 16, 14));

        ImageView logoView = AppAssets.createLogoImageView(32);
        VBox brandTextBox = new VBox(2);
        Label brandTitle = new Label("SecurePass Vault");
        brandTitle.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 16px; -fx-font-weight: bold;");
        Label brandSubtitle = new Label("Your Digital Fortress.");
        brandSubtitle.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 11px;");
        brandTextBox.getChildren().addAll(brandTitle, brandSubtitle);

        brandHeader.getChildren().addAll(logoView, brandTextBox);

        // User badge
        VBox userBadge = new VBox(2);
        userBadge.setPadding(new Insets(6, 20, 18, 20));
        String username = AppState.getInstance().getCurrentSession() != null ? AppState.getInstance().getCurrentSession().getUsername() : "User";
        Label uLabel = new Label("LOGGED IN AS");
        uLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 10px; -fx-font-weight: bold;");
        Label uValue = new Label("👤 " + username);
        uValue.setStyle("-fx-text-fill: " + AppStyles.ACCENT_COLOR + "; -fx-font-size: 13px; -fx-font-weight: bold;");
        userBadge.getChildren().addAll(uLabel, uValue);

        // Nav Buttons
        VBox navItems = new VBox(4);

        btnDashboard = createNavButton("📊  Dashboard", dashboardView);
        btnVault = createNavButton("🔑  Credential Vault", vaultView);
        btnAnalyzer = createNavButton("🛡  Security Analyzer", analyzerView);
        btnGenerator = createNavButton("⚡  Password Generator", generatorView);
        btnBreach = createNavButton("🚨  Breach Check", breachView);
        btnBackup = createNavButton("📦  Backup & Export", backupView);
        btnSystemInfo = createNavButton("⚙  System Info", systemInfoView);

        // Configure Dashboard interactive callbacks for At-Risk Remediation
        dashboardView.setNavigationCallbacks(
                cred -> {
                    setActiveNav(btnVault, vaultView);
                    vaultView.showAndHighlightCredential(cred);
                },
                pass -> {
                    setActiveNav(btnAnalyzer, analyzerView);
                    analyzerView.analyzeExplicit(pass);
                }
        );

        Button settings = createNavButton("Preferences", new SettingsView());
        navItems.getChildren().addAll(
                btnDashboard,
                btnVault,
                btnAnalyzer,
                btnGenerator,
                btnBreach,
                btnBackup,
                btnSystemInfo, settings
        );

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        // Logout Button
        Button logoutBtn = new Button("Sign out");
        logoutBtn.setMaxWidth(Double.MAX_VALUE);
        logoutBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + AppStyles.DANGER_COLOR + "; -fx-alignment: CENTER_LEFT; -fx-padding: 12 20; -fx-cursor: hand; -fx-font-weight: bold;");
        logoutBtn.setOnAction(e -> handleLogout());

        sidebar.getChildren().addAll(brandHeader, userBadge, navItems, spacer, logoutBtn);

        // Content Area
        contentArea = new StackPane();
        contentArea.setStyle("-fx-background-color: " + AppStyles.BG_COLOR + ";");

        javafx.scene.control.TextField globalSearch = new javafx.scene.control.TextField();
        globalSearch.setPromptText("Search your vault  ·  Ctrl+F");
        globalSearch.setAccessibleText("Search all credentials");
        globalSearch.setStyle(AppStyles.FIELD_STYLE);
        globalSearch.setMaxWidth(460);
        HBox.setHgrow(globalSearch, Priority.ALWAYS);
        globalSearch.textProperty().addListener((obs, old, query) -> {
            if (currentActiveNavButton != btnVault) setActiveNav(btnVault, vaultView);
            vaultView.search(query);
        });
        Button lock = new Button("Lock vault");
        lock.setStyle(AppStyles.SECONDARY_BTN);
        lock.setOnAction(e -> handleLogout());
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox tools = new HBox(12, globalSearch, gap, lock);
        tools.setStyle(AppStyles.SIDEBAR_STYLE);
        tools.setPadding(new Insets(12,24,12,24));
        setTop(tools);
        setLeft(sidebar);
        setCenter(contentArea);

        // Set default active tab
        setActiveNav(btnVault, vaultView);
        sceneProperty().addListener((obs, old, scene) -> {
            if (scene == null) return;
            scene.getAccelerators().put(javafx.scene.input.KeyCombination.keyCombination("Shortcut+F"), () -> {
                setActiveNav(btnVault, vaultView); globalSearch.requestFocus(); globalSearch.selectAll();
            });
            scene.getAccelerators().put(javafx.scene.input.KeyCombination.keyCombination("Shortcut+N"), () -> {
                setActiveNav(btnVault, vaultView); vaultView.handleAddCredential();
            });
        });
    }

    private Button createNavButton(String title, Node targetView) {
        Button btn = new Button(title);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setStyle(AppStyles.NAV_BTN_NORMAL);

        btn.setOnAction(e -> setActiveNav(btn, targetView));
        return btn;
    }

    private void setActiveNav(Button button, Node targetView) {
        if (currentActiveNavButton != null) {
            currentActiveNavButton.setStyle(AppStyles.NAV_BTN_NORMAL);
        }
        currentActiveNavButton = button;
        currentActiveNavButton.setStyle(AppStyles.NAV_BTN_ACTIVE);

        contentArea.getChildren().clear();
        contentArea.getChildren().add(targetView);
        var fade = new javafx.animation.FadeTransition(javafx.util.Duration.millis(110), targetView);
        fade.setFromValue(.8);
        fade.setToValue(1);
        fade.play();
        if (targetView == vaultView) vaultService.refresh();

        // If switching back to dashboard, refresh dashboard metrics
        if (targetView == dashboardView) {
            dashboardView.loadDashboardData();
        } else if (targetView == systemInfoView) {
            systemInfoView.refreshData();
        }
    }

    private void handleLogout() {
        authService.logout();
        onLogout.run();
    }
}
