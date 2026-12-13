package ui;

import javafx.animation.PauseTransition;
import javafx.scene.input.*;
import javafx.util.Duration;

/** The custom marker prevents removing unrelated clipboard entries, even when their text matches. */
public final class SensitiveClipboard {
    private static final DataFormat MARK = new DataFormat("application/x-securepass-clipboard-id");
    private static final PauseTransition TIMER = new PauseTransition();
    private static String marker;
    private static String value;
    static void copy(String text) {
        ClipboardContent content = new ClipboardContent();
        marker = java.util.UUID.randomUUID().toString();
        value = text;
        content.put(MARK, marker);
        content.putString(text);
        Clipboard.getSystemClipboard().setContent(content);
        TIMER.setDuration(Duration.seconds(utils.Preferences.number("clipboard.seconds", 30, 300)));
        TIMER.setOnFinished(event -> clear());
        TIMER.playFromStart();
    }
    public static void clear() {
        TIMER.stop();
        if (marker != null) {
            Clipboard clipboard = Clipboard.getSystemClipboard();
            if (marker.equals(clipboard.getContent(MARK)) && value.equals(clipboard.getString())) clipboard.clear();
            marker = null;
            value = null;
        }
    }
}
