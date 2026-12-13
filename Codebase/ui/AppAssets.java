package ui;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Centralized branding and asset manager for SecurePass Vault.
 * Exposes the application logo and window icons loaded via classpath/packaged resources.
 */
public final class AppAssets {

    public static final String LOGO_RESOURCE_PATH = "/assets/logo.png";
    public static final String LOGO_ALT_RESOURCE_PATH = "/logo.png";

    private static Image cachedOriginalLogo = null;

    private AppAssets() {
        // Prevent instantiation
    }

    /**
     * Opens an InputStream for the canonical logo resource from the classpath or filesystem fallback.
     */
    public static InputStream getLogoInputStream() {
        // 1. Primary: ClassLoader / packaged resource lookup (classpath)
        InputStream is = AppAssets.class.getResourceAsStream(LOGO_RESOURCE_PATH);
        if (is != null) return is;

        is = AppAssets.class.getResourceAsStream(LOGO_ALT_RESOURCE_PATH);
        if (is != null) return is;

        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl != null) {
            is = cl.getResourceAsStream("assets/logo.png");
            if (is != null) return is;
            is = cl.getResourceAsStream("logo.png");
            if (is != null) return is;
        }

        // 2. Fallback relative file checks for development and IDE runtime environments
        String[] fallbackPaths = {
            "assets/logo.png",
            "../assets/logo.png",
            "Codebase/assets/logo.png",
            "bin/assets/logo.png"
        };
        for (String path : fallbackPaths) {
            File f = new File(path);
            if (f.exists() && f.isFile()) {
                try {
                    return new FileInputStream(f);
                } catch (Exception ignored) {
                }
            }
        }

        return null;
    }

    /**
     * Retrieves the canonical application logo at its original resolution.
     */
    public static synchronized Image getLogo() {
        if (cachedOriginalLogo != null) {
            return cachedOriginalLogo;
        }
        try (InputStream is = getLogoInputStream()) {
            if (is != null) {
                cachedOriginalLogo = new Image(is);
                return cachedOriginalLogo;
            }
        } catch (Exception e) {
            System.err.println("[AppAssets] Error loading logo: " + e.getMessage());
        }
        return null;
    }

    /**
     * Retrieves the application logo scaled smoothly to the requested dimensions.
     */
    public static Image getLogo(double requestedWidth, double requestedHeight) {
        try (InputStream is = getLogoInputStream()) {
            if (is != null) {
                return new Image(is, requestedWidth, requestedHeight, true, true);
            }
        } catch (Exception e) {
            System.err.println("[AppAssets] Error loading scaled logo: " + e.getMessage());
        }
        return getLogo();
    }

    /**
     * Creates an ImageView of the logo sized uniformly.
     */
    public static ImageView createLogoImageView(double size) {
        return createLogoImageView(size, size);
    }

    /**
     * Creates an ImageView of the logo sized with specific width and height.
     */
    public static ImageView createLogoImageView(double width, double height) {
        ImageView imageView = new ImageView();
        Image img = getLogo(width, height);
        if (img != null) {
            imageView.setImage(img);
        }
        imageView.setFitWidth(width);
        imageView.setFitHeight(height);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);
        return imageView;
    }

    /**
     * Configures the JavaFX Stage window/application icon using multiple resolutions
     * derived from the canonical logo for optimal OS rendering (taskbar, titlebar, alt-tab).
     */
    public static void applyWindowIcon(Stage stage) {
        if (stage == null) return;
        try {
            stage.getIcons().clear();
            int[] iconSizes = {16, 24, 32, 48, 64, 128, 256};
            List<Image> icons = new ArrayList<>();
            for (int s : iconSizes) {
                Image iconImg = getLogo(s, s);
                if (iconImg != null && !iconImg.isError()) {
                    icons.add(iconImg);
                }
            }
            Image fullLogo = getLogo();
            if (fullLogo != null && !fullLogo.isError() && !icons.contains(fullLogo)) {
                icons.add(fullLogo);
            }
            if (!icons.isEmpty()) {
                stage.getIcons().addAll(icons);
            }
        } catch (Exception e) {
            System.err.println("[AppAssets] Failed to apply window icon: " + e.getMessage());
        }
    }
}
