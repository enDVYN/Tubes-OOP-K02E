package gui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

class MenuButton {
    static final int WIDTH = 360;
    static final int HEIGHT = 72;

    private final String id;
    private final int x;
    private final int y;

    MenuButton(String id, int x, int y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }

    String getId() {
        return id;
    }

    boolean contains(double px, double py) {
        return px >= x && px <= x + WIDTH && py >= y && py <= y + HEIGHT;
    }

    void paint(Graphics2D g, Assets assets, boolean selected, boolean pressed, long now) {
        String state = pressed ? "pressed" : selected ? "hover" : "normal";
        BufferedImage image = assets.get("btn_" + id + "_" + state);
        if (image != null) {
            g.drawImage(image, x, y + (pressed ? 3 : 0), null);
        }
        if (selected) {
            BufferedImage arrow = assets.get("selector_arrow");
            double offset = Draw.pulse(now, 0.8) * 8;
            Draw.image(g, arrow, x - 30 - offset, y + HEIGHT / 2.0);
        }
    }
}
