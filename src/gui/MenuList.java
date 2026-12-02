import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * A vertical list of buttons that works with keyboard (W/S/arrows + Enter/Space)
 * and mouse. Used by the title, pause and result screens.
 */
public final class MenuList {
    private final List<UiButton> buttons;
    private int selected;
    private int mousePressedOn = -1;

    public MenuList(List<UiButton> buttons) {
        this.buttons = buttons;
        refresh();
    }

    public int selected() { return selected; }

    public UiButton selectedButton() { return buttons.get(selected); }

    private void refresh() {
        for (int i = 0; i < buttons.size(); i++) buttons.get(i).setHover(i == selected);
    }

    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_W, KeyEvent.VK_UP -> selected = (selected + buttons.size() - 1) % buttons.size();
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> selected = (selected + 1) % buttons.size();
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> selectedButton().setPressed(true);
            default -> { }
        }
        refresh();
    }

    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
            UiButton b = selectedButton();
            b.setPressed(false);
            b.click();
        }
    }

    public void mouseMoved(int x, int y) {
        for (int i = 0; i < buttons.size(); i++) {
            if (buttons.get(i).contains(x, y)) selected = i;
        }
        refresh();
    }

    public void mousePressed(int x, int y) {
        mousePressedOn = -1;
        for (int i = 0; i < buttons.size(); i++) {
            if (buttons.get(i).contains(x, y)) {
                mousePressedOn = i;
                selected = i;
                buttons.get(i).setPressed(true);
            }
        }
        refresh();
    }

    public void mouseReleased(int x, int y) {
        for (UiButton b : buttons) b.setPressed(false);
        if (mousePressedOn >= 0 && buttons.get(mousePressedOn).contains(x, y)) {
            buttons.get(mousePressedOn).click();
        }
        mousePressedOn = -1;
    }

    /** Draws the buttons and a bobbing arrow next to the selected one. */
    public void render(Graphics2D g, Assets assets, double time) {
        for (UiButton b : buttons) b.render(g, assets);
        UiButton s = selectedButton();
        BufferedImage arrow = assets.image("ui/buttons/selector_arrow.png");
        int ax = s.bounds().x - 52 + (int) Math.round(Math.sin(time * 6) * 5);
        int ay = s.bounds().y + 16;
        if (arrow != null) {
            g.drawImage(arrow, ax, ay, 40, 40, null);
        } else {
            Text.draw(g, ">", ax + 20, ay + 32, Fonts.press(24), new java.awt.Color(0xFFD23F), Text.SHADOW, Text.Align.CENTER);
        }
    }
}
