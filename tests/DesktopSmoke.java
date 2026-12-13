import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import javafx.application.Platform;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.stage.Stage;
import ui.*;
import static org.junit.Assert.*;

/** Exercises the actual JavaFX entry point; never opens the system vault or reads the clipboard. */
public class DesktopSmoke {
    private static Stage stage;
    private static MainApp app;
    private static Path output;
    private static <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> work = new FutureTask<>(action);
        Platform.runLater(work);
        return work.get(30, TimeUnit.SECONDS);
    }
    private static Button button(String text) {
        return stage.getScene().getRoot().lookupAll(".button").stream().filter(Button.class::isInstance)
                .map(Button.class::cast).filter(b -> b.getText().contains(text)).findFirst().orElseThrow();
    }
    private static void picture(String name) throws Exception {
        Scene scene = stage.getScene();
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        WritableImage image = scene.snapshot(null);
        int width = (int) image.getWidth(), height = (int) image.getHeight();
        int[] pixels = new int[width * height];
        image.getPixelReader().getPixels(0,0,width,height,PixelFormat.getIntArgbInstance(),pixels,0,width);
        BufferedImage buffered = new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        buffered.setRGB(0,0,width,height,pixels,0,width);
        ImageIO.write(buffered,"png",output.resolve(name+".png").toFile());
    }
    public static void main(String[] args) throws Exception {
        output = Files.createTempDirectory(Path.of(".").toAbsolutePath(),"ui-fixture-");
        System.setProperty("vault.file",output.resolve("fixture.dat").toString());
        System.setProperty("vault.ephemeral","true");
        System.setProperty("vault.network","false");
        Platform.startup(() -> {});
        String password = "P!7" + UUID.randomUUID();
        try {
            fx(() -> {
                app = new MainApp();
                stage = new Stage();
                app.start(stage);
                picture("registration");
                button("CREATE MASTER VAULT").fire();
                assertTrue(stage.getScene().getRoot().lookupAll(".label").stream().map(Label.class::cast)
                        .anyMatch(l -> l.getText().contains("enter a username")));
                for (Node n : stage.getScene().getRoot().lookupAll(".text-field")) {
                    if (n instanceof PasswordField field) field.setText(password);
                    else if (n instanceof TextField field && "Enter your username".equals(field.getPromptText())) field.setText("DemoVault");
                }
                button("CREATE MASTER VAULT").fire();
                return null;
            });
            long limit = System.nanoTime()+TimeUnit.SECONDS.toNanos(25);
            while (!fx(() -> stage.getScene().getRoot() instanceof MainView) && System.nanoTime()<limit) Thread.sleep(100);
            fx(() -> {
                assertTrue("Registration should open vault",stage.getScene().getRoot() instanceof MainView);
                assertNotNull(stage.getScene().getRoot().lookup(".table-view"));
                var now = java.time.LocalDateTime.now();
                new services.VaultService().addCredential(new storage.Credential("calendar.example","demo@example.invalid",password,"Work",now,now));
                return null;
            });
            for (String theme : List.of("Dark","Light")) {
                fx(() -> {
                    button("Preferences").fire();
                    var pane = (javafx.scene.layout.BorderPane)stage.getScene().getRoot();
                    pane.applyCss();
                    pane.layout();
                    var settings = (SettingsView)((javafx.scene.layout.StackPane)pane.getCenter()).getChildren().getFirst();
                    var select = (ComboBox<?>) settings.getContent().lookup(".combo-box");
                    select.getSelectionModel().select(theme.equals("Dark") ? 0 : 1);
                    stage.setWidth(theme.equals("Dark") ? 1200 : 980);
                    stage.setHeight(theme.equals("Dark") ? 760 : 660);
                    return null;
                });
                Thread.sleep(350);
                fx(() -> {
                    assertEquals(theme.equals("Light"),stage.getScene().getRoot().getStyleClass().contains("light"));
                    if (theme.equals("Light")) assertTrue(stage.getScene().getWidth()<1000);
                    String[] nav = {"Credential Vault","Dashboard","Security Analyzer","Password Generator","Breach Check","Backup & Export","System Info","Preferences"};
                    Class<?>[] types = {VaultView.class,DashboardView.class,AnalyzerView.class,GeneratorView.class,BreachView.class,BackupView.class,SystemInfoView.class,SettingsView.class};
                    for (int i=0;i<nav.length;i++) {
                        button(nav[i]).fire();
                        var root = (javafx.scene.layout.BorderPane)stage.getScene().getRoot();
                        var center = (javafx.scene.layout.StackPane)root.getCenter();
                        assertTrue(types[i].isInstance(center.getChildren().getFirst()));
                        center.applyCss();
                        center.layout();
                        if (i==0 || i==7) picture(theme+"-"+types[i].getSimpleName());
                    }
                    return null;
                });
            }
            fx(() -> {
                var session = services.AppState.getInstance().getCurrentSession();
                var pending = new services.SecurityService().checkBreachTask(password);
                var shortcut = javafx.scene.input.KeyCombination.keyCombination("Shortcut+L");
                stage.getScene().getAccelerators().get(shortcut).run();
                assertTrue(stage.getScene().getRoot() instanceof LoginView);
                assertNull(services.AppState.getInstance().getCurrentSession());
                assertTrue(pending.isCancelled());
                assertFalse(session.isValid());
                picture("locked");
                return null;
            });
            System.out.println("Desktop smoke passed: registration, 8 screens x 2 themes, lock. Images: "+output);
        } finally {
            fx(() -> { if (app!=null) app.stop(); if(stage!=null) stage.close(); return null; });
            Platform.exit();
        }
    }
}
