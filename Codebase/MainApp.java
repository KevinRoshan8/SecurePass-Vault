import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import services.*;
import ui.AppAssets;
import ui.AppStyles;
import ui.LoginView;
import ui.MainView;

public class MainApp extends Application {

    private AuthService authService;
    private VaultService vaultService;
    private SecurityService securityService;
    private BackupService backupService;
    private GeneratorService generatorService;

    private Stage primaryStage;

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;

        // Apply centralized application window icon
        AppAssets.applyWindowIcon(primaryStage);

        // Instantiate core service layer
        authService = new AuthService();
        vaultService = new VaultService();
        securityService = new SecurityService();
        backupService = new BackupService();
        generatorService = new GeneratorService();

        primaryStage.setTitle("SecurePass Vault — Desktop Security Center");
        primaryStage.setMinWidth(760);
        primaryStage.setMinHeight(500);

        ui.Theme.install();
        showLoginScreen();
        javafx.animation.Timeline timer = new javafx.animation.Timeline(new javafx.animation.KeyFrame(
                javafx.util.Duration.seconds(1), event -> {
                    var session = AppState.getInstance().getCurrentSession();
                    if (session != null && !session.isValid()) lock();
                }));
        timer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timer.play();
        primaryStage.show();
    }

    public void showLoginScreen() {
        ui.SensitiveClipboard.clear();
        vaultService.refresh();
        LoginView loginView = new LoginView(authService, this::showMainScreen);
        Scene scene = new Scene(loginView, 1100, 720);
        ui.Theme.apply(scene);
        primaryStage.setScene(scene);
    }

    public void showMainScreen() {
        MainView mainView = new MainView(
                primaryStage,
                authService,
                vaultService,
                securityService,
                backupService,
                generatorService,
                this::showLoginScreen
        );
        Scene scene = new Scene(mainView, 1200, 760);
        var session = AppState.getInstance().getCurrentSession();
        scene.addEventFilter(javafx.scene.input.InputEvent.ANY, event -> session.touch());
        scene.getAccelerators().put(javafx.scene.input.KeyCombination.keyCombination("Shortcut+L"), this::lock);
        ui.Theme.apply(scene);
        primaryStage.setScene(scene);
    }

    private void lock() {
        for (var window : java.util.List.copyOf(javafx.stage.Window.getWindows()))
            if (window != primaryStage) window.hide();
        authService.logout();
        showLoginScreen();
        ((LoginView) primaryStage.getScene().getRoot()).locked();
    }

    @Override public void stop() {
        AppState.getInstance().logout();
        ui.SensitiveClipboard.clear();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
