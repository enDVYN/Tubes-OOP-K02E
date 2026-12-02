import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.event.KeyEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

/** WIN / GAME OVER screen: banner, final score count-up and statistics (F09.4, F08 #6). */
public final class ResultScreen implements Screen {
    private static final int CONFETTI = 120;

    private final GuiContext ctx;
    private final GameSnapshot result;
    private final boolean win;
    private final MenuList menu;
    private final Random random = new Random();
    private final double[] cx = new double[CONFETTI];
    private final double[] cy = new double[CONFETTI];
    private final double[] cvy = new double[CONFETTI];
    private final Color[] cc = new Color[CONFETTI];
    private double time;
    private double shownScore;

    public ResultScreen(GuiContext ctx, GameSnapshot result) {
        this.ctx = ctx;
        this.result = result;
        this.win = result.gameState() == GameState.WIN;
        menu = new MenuList(List.of(
                new UiButton("restart", "RESTART", 460, 552, ctx::toGame),
                new UiButton("main_menu", "MAIN MENU", 460, 636, ctx::toTitle)));
        Color[] palette = {new Color(0xFF8A1F), new Color(0x38D6E8), new Color(0xFFD23F), new Color(0x3DD16F), new Color(0xE23B3B)};
        for (int i = 0; i < CONFETTI; i++) {
            cx[i] = random.nextDouble() * GameCanvas.W;
            cy[i] = -random.nextDouble() * GameCanvas.H;
            cvy[i] = 60 + random.nextDouble() * 90;
            cc[i] = palette[random.nextInt(palette.length)];
        }
    }

    @Override
    public void update(double dt) {
        time += dt;
        if (time > 0.6) shownScore = Math.min(result.score(), shownScore + Math.max(5, result.score() * dt * 0.8));
        if (win) {
            for (int i = 0; i < CONFETTI; i++) {
                cy[i] += cvy[i] * dt;
                cx[i] += Math.sin(time * 2 + i) * 30 * dt;
                if (cy[i] > GameCanvas.H + 10) cy[i] = -10;
            }
        }
    }

    @Override
    public void render(Graphics2D g) {
        Color a = win ? new Color(0x0F1D17) : new Color(0x1C0C0E);
        Color b = win ? new Color(0x14261E) : new Color(0x241013);
        for (int y = 0; y < GameCanvas.H; y += 64) {
            for (int x = 0; x < GameCanvas.W; x += 64) {
                g.setColor(((x + y) / 64) % 2 == 0 ? a : b);
                g.fillRect(x, y, 64, 64);
            }
        }
        Color glow = win ? new Color(61, 209, 111) : new Color(226, 59, 59);
        int pulse = (int) (70 + (win ? 30 : 50) * Math.sin(time * (win ? 2 : 3)));
        g.setPaint(new RadialGradientPaint(new Point2D.Double(640, 300), 600, new float[] {0f, 1f},
                new Color[] {Text.withAlpha(glow, pulse), Text.withAlpha(glow, 0)}));
        g.fillRect(0, 0, GameCanvas.W, GameCanvas.H);
        if (win) {
            for (int i = 0; i < CONFETTI; i++) {
                g.setColor(cc[i]);
                int w = 4 + (int) (3 * Math.abs(Math.sin(time * 4 + i)));
                g.fillRect((int) cx[i], (int) cy[i], w, 8);
            }
        }

        BufferedImage banner = ctx.assets().image(win ? "ui/banners/banner_you_win.png" : "ui/banners/banner_game_over.png");
        double drop = Easing.outBack(Math.min(1, time / 0.6));
        int by = (int) (-160 + drop * 196);
        if (banner != null) g.drawImage(banner, 640 - banner.getWidth() / 2, by, null);
        else Text.draw(g, win ? "YOU WIN!" : "GAME OVER", 640, by + 100, Fonts.press(48), Color.WHITE, Text.SHADOW, Text.Align.CENTER);

        BufferedImage panel = ctx.assets().image("ui/panels/panel_message_520x300.png");
        if (panel != null) g.drawImage(panel, 380, 220, null);
        else {
            g.setColor(new Color(0x10131A));
            g.fillRoundRect(380, 220, 520, 300, 20, 20);
        }
        Text.draw(g, "FINAL SCORE", 640, 268, Fonts.silkBold(24), new Color(0x8B93A5), Text.SHADOW, Text.Align.CENTER);
        Text.draw(g, String.format("%06d", Math.round(shownScore)), 640, 322, Fonts.press(32), new Color(0xFFD23F),
                Text.SHADOW, Text.Align.CENTER);
        int used = (int) Math.round(result.elapsed());
        row(g, "TIME", String.format("%d:%02d", used / 60, used % 60), 372);
        row(g, "ENEMIES DEFEATED", result.enemiesKilled() + " / 5", 404);
        row(g, "BOSSES DEFEATED", result.bossesDefeated() + " / 2", 436);
        row(g, "POWER-UPS", String.valueOf(result.powerUpsCollected()), 468);
        row(g, "LIVES LEFT", String.valueOf(result.player() == null ? 0 : result.player().lives()), 500);
        menu.render(g, ctx.assets(), time);
    }

    private void row(Graphics2D g, String label, String value, int y) {
        Text.draw(g, label, 420, y, Fonts.vt(32), new Color(0xE6E8EE), Text.PLAIN, Text.Align.LEFT);
        Text.draw(g, value, 860, y, Fonts.vt(32), new Color(0x38D6E8), Text.PLAIN, Text.Align.RIGHT);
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
