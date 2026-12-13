package ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

public class AppStyles {

    // Color Constants
    public static final String BG_COLOR = "-spv-bg";
    public static final String SURFACE_COLOR = "-spv-panel";
    public static final String SIDEBAR_BG = "-spv-side";
    public static final String BORDER_COLOR = "-spv-line";
    public static final String ACCENT_COLOR = "-spv-accent";
    public static final String ACCENT_HOVER = "-spv-accent";
    public static final String TEXT_PRIMARY = "-spv-text";
    public static final String TEXT_SECONDARY = "-spv-muted";
    public static final String SUCCESS_COLOR = "-spv-good";
    public static final String WARNING_COLOR = "-spv-warn";
    public static final String DANGER_COLOR = "-spv-bad";

    // Style Strings
    public static final String ROOT_STYLE = String.format(
            "-fx-background-color: %s; -fx-font-family: 'Segoe UI'; -fx-font-size: 14px;",
            BG_COLOR
    );

    public static final String CARD_STYLE = String.format(
            "-fx-background-color: %s; -fx-background-radius: 10px; -fx-border-color: %s; -fx-border-radius: 10px; -fx-border-width: 1px;",
            SURFACE_COLOR, BORDER_COLOR
    );

    public static final String SIDEBAR_STYLE = String.format(
            "-fx-background-color: %s; -fx-border-color: %s; -fx-border-width: 0 1 0 0;",
            SIDEBAR_BG, BORDER_COLOR
    );

    public static final String FIELD_STYLE = String.format(
            "-fx-background-color: -spv-bg; -fx-text-fill: %s; -fx-prompt-text-fill: %s; -fx-border-color: %s; -fx-border-radius: 6px; -fx-background-radius: 6px; -fx-padding: 10 12;",
            TEXT_PRIMARY, TEXT_SECONDARY, BORDER_COLOR
    );

    public static final String PRIMARY_BTN = String.format(
            "-fx-background-color: %s; -fx-text-fill: -spv-on-accent; -fx-font-weight: bold; -fx-background-radius: 6px; -fx-padding: 10 20; -fx-cursor: hand;",
            ACCENT_COLOR
    );

    public static final String SECONDARY_BTN = String.format(
            "-fx-background-color: %s; -fx-text-fill: %s; -fx-font-weight: bold; -fx-background-radius: 6px; -fx-padding: 10 20; -fx-cursor: hand;",
            BORDER_COLOR, TEXT_PRIMARY
    );

    public static final String DANGER_BTN = String.format(
            "-fx-background-color: %s; -fx-text-fill: -spv-on-accent; -fx-font-weight: bold; -fx-background-radius: 6px; -fx-padding: 10 20; -fx-cursor: hand;",
            DANGER_COLOR
    );

    public static final String NAV_BTN_NORMAL = String.format(
            "-fx-background-color: transparent; -fx-text-fill: %s; -fx-font-weight: normal; -fx-alignment: CENTER_LEFT; -fx-padding: 12 18; -fx-cursor: hand; -fx-font-size: 14px;",
            TEXT_SECONDARY
    );

    public static final String NAV_BTN_ACTIVE = String.format(
            "-fx-background-color: -spv-line; -fx-text-fill: %s; -fx-font-weight: bold; -fx-alignment: CENTER_LEFT; -fx-padding: 12 18; -fx-cursor: hand; -fx-font-size: 14px; -fx-border-color: %s; -fx-border-width: 0 0 0 3px;",
            TEXT_PRIMARY, ACCENT_COLOR
    );

    public static final String TABLE_VIEW_STYLE = String.format(
            "-fx-background-color: %s; -fx-base: %s; -fx-control-inner-background: %s; -fx-table-cell-border-color: %s; -fx-table-header-border-color: %s;",
            SURFACE_COLOR, SURFACE_COLOR, SURFACE_COLOR, BORDER_COLOR, BORDER_COLOR
    );

    public static Label createTitle(String text) {
        Label label = new Label(text);
        label.setStyle(String.format("-fx-text-fill: %s; -fx-font-size: 24px; -fx-font-weight: bold;", TEXT_PRIMARY));
        return label;
    }

    public static Label createSubtitle(String text) {
        Label label = new Label(text);
        label.setStyle(String.format("-fx-text-fill: %s; -fx-font-size: 14px;", TEXT_SECONDARY));
        return label;
    }

    public static Label createHeader(String text) {
        Label label = new Label(text);
        label.setStyle(String.format("-fx-text-fill: %s; -fx-font-size: 18px; -fx-font-weight: bold;", TEXT_PRIMARY));
        return label;
    }

    public static void applyHoverEffect(Button button, String normalStyle, String hoverStyle) {
        button.setStyle(normalStyle);
        button.setOnMouseEntered(e -> button.setStyle(hoverStyle));
        button.setOnMouseExited(e -> button.setStyle(normalStyle));
    }
}
