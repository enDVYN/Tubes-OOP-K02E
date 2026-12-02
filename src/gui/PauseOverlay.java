import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.List;

/** Pause menu drawn over the game: Resume, Restart, Main Menu (F09.5). */
public final class PauseOverlay {
    private final Assets assets;
    private final MenuList menu;

    public PauseOverlay(Assets assets, Runnable resume, Runnable restart, Runnable mainMenu) {
        this.assets = assets;
        int x = (GameCanvas.W - 360) / 2;
        menu = new MenuList(List.of(
                new UiButton("resume", "RESUME", x, 300, resume),
                new UiButton("restart", "RESTART", x, 388, restart),
                new UiButton("main_menu", "MAIN MENU", x, 476, mainMenu)));
    }

    public void render(Graphics2D g, double time) {
        g.setColor(new Color(5, 6, 10, 170));
        g.fillRect(0, 0, GameCanvas.W, GameCanvas.H);
        BufferedImage panel = assets.image("ui/panels/panel_dialog_640x440.png");
        if (panel != null) {
            g.drawImage(panel, 320, 140, null);
        } else {
            g.setColor(new Color(0x10131A));
            g.fillRoundRect(320, 140, 640, 440, 20, 20);
        }
        BufferedImage banner = assets.image("ui/banners/banner_paused.png");
        double bob = Math.sin(time * 2) * 3;
        if (banner != null) {
            g.drawImage(banner, 640 - 210, (int) (170 + bob), 420, 105, null);
        } else {
            Text.draw(g, "PAUSED", 640, 240 + bob, Fonts.press(48), Color.WHITE, Text.SHADOW, Text.Align.CENTER);
        }
        menu.render(g, assets, time);
        Text.draw(g, "P / ESC: RESUME", 640, 610, Fonts.silk(16), new Color(0x8B93A5), Text.SHADOW, Text.Align.CENTER);
    }

    public void keyPressed(KeyEvent e) { menu.keyPressed(e); }
    public void keyReleased(KeyEvent e) { menu.keyReleased(e); }
    public void mouseMoved(int x, int y) { menu.mouseMoved(x, y); }
    public void mousePressed(int x, int y) { menu.mousePressed(x, y); }
    public void mouseReleased(int x, int y) { menu.mouseReleased(x, y); }
}
