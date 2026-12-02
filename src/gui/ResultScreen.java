import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.List;

/** WIN / GAME OVER screen with the final score. Effects come in phase C6. */
public final class ResultScreen implements Screen {
    private final GuiContext ctx;
    private final GameSnapshot result;
    private final MenuList menu;
    private double time;

    public ResultScreen(GuiContext ctx, GameSnapshot result) {
        this.ctx = ctx;
        this.result = result;
        menu = new MenuList(List.of(
                new UiButton("restart", "RESTART", 460, 500, ctx::toGame),
                new UiButton("main_menu", "MAIN MENU", 460, 588, ctx::toTitle)));
    }

    @Override
    public void update(double dt) { time += dt; }

    @Override
    public void render(Graphics2D g) {
        boolean win = result.gameState() == GameState.WIN;
        g.setColor(win ? new Color(0x10201A) : new Color(0x200E10));
        g.fillRect(0, 0, GameCanvas.W, GameCanvas.H);
        BufferedImage banner = ctx.assets().image(win ? "ui/banners/banner_you_win.png" : "ui/banners/banner_game_over.png");
        if (banner != null) g.drawImage(banner, 640 - banner.getWidth() / 2, 90, null);
        else Text.draw(g, win ? "YOU WIN!" : "GAME OVER", 640, 190, Fonts.press(48), Color.WHITE, Text.SHADOW, Text.Align.CENTER);
        Text.draw(g, "FINAL SCORE", 640, 320, Fonts.silkBold(24), new Color(0x8B93A5), Text.SHADOW, Text.Align.CENTER);
        Text.draw(g, String.valueOf(result.score()), 640, 380, Fonts.press(48), new Color(0xFFD23F), Text.SHADOW, Text.Align.CENTER);
        menu.render(g, ctx.assets(), time);
    }

    @Override
    public void keyPressed(KeyEvent e) { menu.keyPressed(e); }

    @Override
    public void keyReleased(KeyEvent e) { menu.keyReleased(e); }

    @Override
    public void mouseMoved(int x, int y) { menu.mouseMoved(x, y); }

    @Override
    public void mousePressed(int x, int y) { menu.mousePressed(x, y); }

    @Override
    public void mouseReleased(int x, int y) { menu.mouseReleased(x, y); }
}
