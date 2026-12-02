import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Image button from design/ui/buttons (btn_&lt;id&gt;_normal/hover/pressed.png).
 * Without the PNG it draws a rounded box with the label.
 */
public final class UiButton {
    private final String id;
    private final String label;
    private final Rectangle bounds;
    private final Runnable action;
    private boolean hover;
    private boolean pressed;

    public UiButton(String id, String label, int x, int y, Runnable action) {
        this.id = id;
        this.label = label;
        this.bounds = new Rectangle(x, y, 360, 72);
        this.action = action;
    }

    public Rectangle bounds() { return bounds; }
    public void setHover(boolean hover) { this.hover = hover; }
    public void setPressed(boolean pressed) { this.pressed = pressed; }
    public boolean contains(int x, int y) { return bounds.contains(x, y); }
    public void click() { action.run(); }

    public void render(Graphics2D g, Assets assets) {
        String state = pressed ? "pressed" : hover ? "hover" : "normal";
        int dy = pressed ? 3 : 0;
        BufferedImage img = assets.image("ui/buttons/btn_" + id + "_" + state + ".png");
        if (img != null) {
            g.drawImage(img, bounds.x, bounds.y + dy, bounds.width, bounds.height, null);
            return;
        }
        g.setColor(new Color(0x3B4252));
        g.fillRoundRect(bounds.x, bounds.y + dy, bounds.width, bounds.height, 16, 16);
        g.setStroke(new BasicStroke(3));
        g.setColor(hover ? new Color(0x38D6E8) : new Color(0x4C566A));
        g.drawRoundRect(bounds.x, bounds.y + dy, bounds.width, bounds.height, 16, 16);
        Text.draw(g, label, bounds.getCenterX(), bounds.y + dy + 46, Fonts.silkBold(24),
                hover ? new Color(0xFFD23F) : Color.WHITE, Text.SHADOW, Text.Align.CENTER);
    }
}
