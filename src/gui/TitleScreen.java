import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

/** Main menu: Start Game, How to Play, Exit (F09.1). */
public final class TitleScreen implements Screen {
    private static final int EMBERS = 70;

    private final GuiContext ctx;
    private final MenuList menu;
    private final BufferedImage background;
    private final BufferedImage logo;
    private final Random random = new Random();
    private final double[] ex = new double[EMBERS];
    private final double[] ey = new double[EMBERS];
    private final double[] evy = new double[EMBERS];
    private final double[] esize = new double[EMBERS];
    private double time;
    private final String message;

    public TitleScreen(GuiContext ctx) {
        this.ctx = ctx;
        int x = (GameCanvas.W - 360) / 2;
        menu = new MenuList(List.of(
                new UiButton("start_game", "START GAME", x, 330, ctx::toGame),
                new UiButton("how_to_play", "HOW TO PLAY", x, 418, ctx::toHowToPlay),
                new UiButton("exit", "EXIT", x, 506, ctx::exit)));
        background = composeBackground(ctx.assets());
        BufferedImage rawLogo = ctx.assets().image("title/title_logo_transparent.png");
        logo = rawLogo == null ? null : Assets.resize(rawLogo, 560, 314);
        for (int i = 0; i < EMBERS; i++) resetEmber(i, true);
        message = ctx.takeTitleMessage();
    }

    @Override
    public void enter() { ctx.input().clear(); }

    /**
     * The title art already has the logo in its centre, so only its side strips and
     * block rows are reused; the centre is redrawn as a glowing checkerboard.
     */
    private static BufferedImage composeBackground(Assets assets) {
        int w = GameCanvas.W;
        int h = GameCanvas.H;
        BufferedImage bg = Assets.blank(w, h);
        Graphics2D g = bg.createGraphics();
        for (int y = 0; y < h; y += 64) {
            for (int x = 0; x < w; x += 64) {
                g.setColor(((x + y) / 64) % 2 == 0 ? new Color(0x1B1D24) : new Color(0x22252F));
                g.fillRect(x, y, 64, 64);
            }
        }
        g.setPaint(new RadialGradientPaint(new Point2D.Double(w / 2.0, h * 0.42), 560,
                new float[] {0f, 1f}, new Color[] {new Color(255, 120, 30, 120), new Color(255, 120, 30, 0)}));
        g.fillRect(0, 0, w, h);
        BufferedImage art = assets.image("title/title_art_menu_1280x720.png");
        if (art != null) {
            // Strip width per band: wide where the side sprites are, narrow where the baked logo reaches.
            int[][] bands = {{64, 300, 205}, {300, 500, 280}, {500, 590, 200}, {590, h - 64, 280}};
            for (int[] b : bands) {
                int bh = b[1] - b[0];
                g.drawImage(art.getSubimage(0, b[0], b[2], bh), 0, b[0], null);
                g.drawImage(art.getSubimage(w - b[2], b[0], b[2], bh), w - b[2], b[0], null);
            }
            g.drawImage(art.getSubimage(0, 0, w, 64), 0, 0, null);
            g.drawImage(art.getSubimage(0, h - 64, w, 64), 0, h - 64, null);
        }
        g.setPaint(new GradientPaint(0, h - 220, new Color(0, 0, 0, 0), 0, h, new Color(0, 0, 0, 150)));
        g.fillRect(0, h - 220, w, 220);
        g.dispose();
        return bg;
    }

    private void resetEmber(int i, boolean anywhere) {
        ex[i] = random.nextDouble() * GameCanvas.W;
        ey[i] = anywhere ? random.nextDouble() * GameCanvas.H : GameCanvas.H + 10;
        evy[i] = 15 + random.nextDouble() * 45;
        esize[i] = 2 + random.nextInt(3);
    }

    @Override
    public void update(double dt) {
        time += dt;
        for (int i = 0; i < EMBERS; i++) {
            ey[i] -= evy[i] * dt;
            ex[i] += Math.sin(time * 1.3 + i) * 8 * dt;
            if (ey[i] < -10) resetEmber(i, false);
        }
    }

    @Override
    public void render(Graphics2D g) {
        g.drawImage(background, 0, 0, null);
        for (int i = 0; i < EMBERS; i++) {
            double life = Easing.clamp(ey[i] / GameCanvas.H);
            int alpha = (int) (60 + 160 * life);
            g.setColor(i % 3 == 0 ? new Color(255, 210, 63, alpha) : new Color(255, 138, 31, alpha));
            int s = (int) esize[i];
            g.fillRect((int) ex[i], (int) ey[i], s, s);
        }
        if (logo != null) {
            double breathe = 1.0 + 0.015 * (1 + Math.sin(time * 2.2));
            AffineTransform old = g.getTransform();
            g.translate(640, 8 + 157);
            g.scale(breathe, breathe);
            g.drawImage(logo, -280, -157, null);
            g.setTransform(old);
        } else {
            Text.draw(g, "NANGOR BLAST", 640, 170, Fonts.press(48), new Color(0xFF8A1F), Text.SHADOW, Text.Align.CENTER);
            Text.draw(g, "BLACK FORTRESS", 640, 230, Fonts.press(24), new Color(0x38D6E8), Text.SHADOW, Text.Align.CENTER);
        }
        menu.render(g, ctx.assets(), time);
        if (!message.isEmpty()) {
            Text.draw(g, message, 640, 610, Fonts.silk(16), new Color(0xFF6B6B), Text.SHADOW, Text.Align.CENTER);
        }
        Text.draw(g, "W/S  ENTER  OR MOUSE", 640, 600 + (message.isEmpty() ? 0 : 30), Fonts.silk(16),
                new Color(255, 255, 255, 140), Text.SHADOW, Text.Align.CENTER);
        Text.draw(g, "K02-E  -  IF2010 PBO 2026", 640, 646, Fonts.silk(16), new Color(0xE6E8EE), Text.SHADOW,
                Text.Align.CENTER);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ESCAPE) return;
        menu.keyPressed(e);
    }

    @Override
    public void keyReleased(KeyEvent e) { menu.keyReleased(e); }

    @Override
    public void mouseMoved(int x, int y) { menu.mouseMoved(x, y); }

    @Override
    public void mousePressed(int x, int y) { menu.mousePressed(x, y); }

    @Override
    public void mouseReleased(int x, int y) { menu.mouseReleased(x, y); }
}
