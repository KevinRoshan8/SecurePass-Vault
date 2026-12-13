package ui;

import javafx.collections.ListChangeListener;
import javafx.scene.Scene;
import javafx.stage.Window;
import utils.Preferences;

public final class Theme {
    private static final String CSS = Theme.class.getResource("/resources/vault.css").toExternalForm();
    public static void apply(Scene scene) {
        if (scene == null) return;
        if (!scene.getStylesheets().contains(CSS)) scene.getStylesheets().add(CSS);
        var classes = scene.getRoot().getStyleClass();
        classes.remove("light");
        if ("Light".equals(Preferences.get("theme", "Dark"))) classes.add("light");
    }
    public static void install() {
        Window.getWindows().addListener((ListChangeListener<Window>) change -> {
            while (change.next()) if (change.wasAdded())
                for (Window window : change.getAddedSubList()) apply(window.getScene());
        });
    }
    static void refresh() { Window.getWindows().forEach(w -> apply(w.getScene())); }
}
