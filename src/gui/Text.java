import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Helper for drawing pixel text with an optional shadow or outline. */
public final class Text {
    public enum Align { LEFT, CENTER, RIGHT }

    public static final int PLAIN = 0;
    public static final int SHADOW = 1;
    public static final int OUTLINE = 2;

    private static final Color SHADOW_COLOR = new Color(0, 0, 0, 170);
    private static final Color OUTLINE_COLOR = new Color(10, 12, 18);

    private Text() { }

    /** Draws text with its baseline at y. @return the drawn width. */
    public static int draw(Graphics2D g, String s, double x, double y, Font font, Color color, int style, Align align) {
        g.setFont(font);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(s);
        int dx = switch (align) {
            case LEFT -> 0;
            case CENTER -> -w / 2;
            case RIGHT -> -w;
        };
        int ix = (int) Math.round(x) + dx;
        int iy = (int) Math.round(y);
        int alpha = color.getAlpha();
        if ((style & OUTLINE) != 0) {
            g.setColor(withAlpha(OUTLINE_COLOR, alpha));
            int o = Math.max(1, font.getSize() / 12);
            for (int ox = -o; ox <= o; ox += o) {
                for (int oy = -o; oy <= o; oy += o) {
                    if (ox != 0 || oy != 0) g.drawString(s, ix + ox, iy + oy);
                }
            }
        }
        if ((style & SHADOW) != 0) {
            int o = Math.max(2, font.getSize() / 8);
            g.setColor(withAlpha(SHADOW_COLOR, alpha * SHADOW_COLOR.getAlpha() / 255));
            g.drawString(s, ix + o, iy + o);
        }
        g.setColor(color);
        g.drawString(s, ix, iy);
        return w;
    }

    public static int width(Graphics2D g, String s, Font font) {
        return g.getFontMetrics(font).stringWidth(s);
    }

    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }
}
