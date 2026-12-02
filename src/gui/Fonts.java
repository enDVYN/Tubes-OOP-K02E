import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.IOException;

/** Pixel fonts from design/fonts (SIL OFL). Falls back to a bold monospaced font. */
public final class Fonts {
    private static final String DIR = "design/fonts/";
    private static final Font PRESS = load("PressStart2P-Regular.ttf");
    private static final Font SILK = load("Silkscreen-Regular.ttf");
    private static final Font SILK_BOLD = load("Silkscreen-Bold.ttf");
    private static final Font VT = load("VT323-Regular.ttf");

    private Fonts() { }

    private static Font load(String file) {
        try {
            Font f = Font.createFont(Font.TRUETYPE_FONT, new File(DIR + file));
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
            return f;
        } catch (IOException | FontFormatException e) {
            System.err.println("[Fonts] " + file + " not loaded, using monospaced: " + e.getMessage());
            return null;
        }
    }

    private static Font derive(Font base, float size) {
        if (base == null) return new Font(Font.MONOSPACED, Font.BOLD, Math.round(size));
        return base.deriveFont(size);
    }

    /** Titles and HUD numbers. Use sizes 8/16/24/32/48. */
    public static Font press(float size) { return derive(PRESS, size); }

    /** Labels, chips and buttons. */
    public static Font silk(float size) { return derive(SILK, size); }

    public static Font silkBold(float size) { return derive(SILK_BOLD != null ? SILK_BOLD : SILK, size); }

    /** Long text such as How to Play. */
    public static Font vt(float size) { return derive(VT, size); }
}
