package rendering;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads and manages the Google Font "Cardo" (Regular and Bold).
 * Caches derived fonts for fast blitting during game loop rendering.
 */
public final class FontManager {
    private static Font cardoRegular;
    private static Font cardoBold;
    private static final Map<String, Font> fontCache = new HashMap<>();

    static {
        initFonts();
    }

    private FontManager() {}

    private static void initFonts() {
        try {
            Path regPath = Path.of("assets/fonts/Cardo-Regular.ttf");
            Path boldPath = Path.of("assets/fonts/Cardo-Bold.ttf");

            ensureFontFile(regPath, "https://github.com/google/fonts/raw/main/ofl/cardo/Cardo-Regular.ttf");
            ensureFontFile(boldPath, "https://github.com/google/fonts/raw/main/ofl/cardo/Cardo-Bold.ttf");

            if (Files.exists(regPath)) {
                cardoRegular = Font.createFont(Font.TRUETYPE_FONT, regPath.toFile());
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(cardoRegular);
            }
            if (Files.exists(boldPath)) {
                cardoBold = Font.createFont(Font.TRUETYPE_FONT, boldPath.toFile());
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(cardoBold);
            }
        } catch (Throwable t) {
            System.err.println("Could not load Cardo font: " + t.getMessage());
        }

        if (cardoRegular == null) cardoRegular = new Font(Font.SERIF, Font.PLAIN, 12);
        if (cardoBold == null) cardoBold = new Font(Font.SERIF, Font.BOLD, 12);
    }

    private static void ensureFontFile(Path path, String fallbackUrl) {
        if (!Files.exists(path)) {
            try {
                if (path.getParent() != null) {
                    Files.createDirectories(path.getParent());
                }
                try (InputStream in = new URL(fallbackUrl).openStream()) {
                    Files.copy(in, path, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (Throwable ignored) {}
        }
    }

    public static Font getFont(boolean bold, float size) {
        String key = (bold ? "B_" : "R_") + size;
        return fontCache.computeIfAbsent(key, k -> {
            Font base = bold ? cardoBold : cardoRegular;
            return base.deriveFont(bold ? Font.BOLD : Font.PLAIN, size);
        });
    }

    public static Font regular(float size) {
        return getFont(false, size);
    }

    public static Font bold(float size) {
        return getFont(true, size);
    }
}
