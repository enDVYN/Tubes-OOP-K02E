import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * Draws the board: a pre-rendered static layer (floor + indestructible walls + exit)
 * and the parts that change (crates, gates, switches, lasers).
 */
public final class MapRenderer {
    private static final int T = Layout.TILE;

    private final Assets assets;
    private BufferedImage staticLayer;
    private final Set<Position> walls = new HashSet<>();

    public MapRenderer(Assets assets) {
        this.assets = assets;
    }

    /** Builds the static layer the first time a snapshot with a map arrives. */
    public void prepare(GameSnapshot s) {
        if (staticLayer != null || s.player() == null) return;
        walls.clear();
        for (GameSnapshot.BlockView b : s.blocks()) {
            if (b.kind() == '#') walls.add(b.position());
        }
        staticLayer = Assets.blank(Layout.BOARD_W, Layout.BOARD_H);
        Graphics2D g = staticLayer.createGraphics();
        for (int y = 0; y < s.height(); y++) {
            for (int x = 0; x < s.width(); x++) drawFloor(g, x, y);
        }
        for (int y = 0; y < s.height(); y++) {
            for (int x = 0; x < s.width(); x++) {
                Position p = new Position(x, y);
                if (walls.contains(p)) {
                    g.setColor(new Color(0, 0, 0, 90));
                    g.fillRect(x * T + 4, y * T + 8, T, T);
                }
            }
        }
        for (Position p : walls) {
            boolean alt = (p.getX() * 7 + p.getY() * 3) % 5 == 0;
            g.drawImage(assets.sprite(alt ? "block_indestructible_alt" : "block_indestructible", T),
                    p.getX() * T, p.getY() * T, null);
        }
        g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 0), 0, Layout.BOARD_H, new Color(0, 0, 0, 60)));
        g.fillRect(0, 0, Layout.BOARD_W, Layout.BOARD_H);
        g.dispose();
    }

    public void reset() { staticLayer = null; }

    private void drawFloor(Graphics2D g, int x, int y) {
        Random r = new Random(x * 73856093L ^ y * 19349663L);
        Color base = (x + y) % 2 == 0 ? new Color(0x2A2E38) : new Color(0x262A33);
        g.setColor(base);
        g.fillRect(x * T, y * T, T, T);
        for (int i = 0; i < 14; i++) {
            int shade = r.nextBoolean() ? 10 : -8;
            g.setColor(new Color(clamp(base.getRed() + shade), clamp(base.getGreen() + shade), clamp(base.getBlue() + shade)));
            g.fillRect(x * T + r.nextInt(T - 4), y * T + r.nextInt(T - 4), 2 + r.nextInt(3), 2 + r.nextInt(3));
        }
        g.setColor(new Color(0x1F2229));
        g.drawRect(x * T, y * T, T - 1, T - 1);
        g.setColor(new Color(255, 255, 255, 10));
        g.drawLine(x * T + 1, y * T + 1, x * T + T - 2, y * T + 1);
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    public boolean isLaserHorizontal(int x, int y) {
        return !walls.contains(new Position(x - 1, y)) || !walls.contains(new Position(x + 1, y));
    }

    public void render(Graphics2D g, GameSnapshot s, double time, boolean allEnemiesDown) {
        if (staticLayer == null) return;
        g.drawImage(staticLayer, Layout.BOARD_X, Layout.BOARD_Y, null);
        for (int y = 0; y < s.height(); y++) {
            for (int x = 0; x < s.width(); x++) {
                GameSnapshot.TileView t = s.tileAt(x, y);
                int px = (int) Layout.px(x);
                int py = (int) Layout.py(y);
                switch (t.kind()) {
                    case EXIT -> drawExit(g, px, py, time, allEnemiesDown);
                    case SWITCH -> drawSwitch(g, px, py, s.securityRunning(), time);
                    case GATE -> g.drawImage(assets.sprite(t.gateOpen() ? "gate_open" : "gate_closed", T), px, py, null);
                    case LASER -> drawLaser(g, px, py, t.laser(), isLaserHorizontal(x, y), s.securityRemaining(), time);
                    default -> { }
                }
            }
        }
        for (GameSnapshot.BlockView b : s.blocks()) {
            if (b.kind() == '#') continue;
            int px = (int) Layout.px(b.position().getX());
            int py = (int) Layout.py(b.position().getY());
            g.setColor(new Color(0, 0, 0, 80));
            g.fillRect(px + 4, py + 8, T - 4, T - 6);
            g.drawImage(assets.sprite(b.kind() == 'R' ? "block_reinforced_locked" : "block_destructible", T), px, py, null);
        }
    }

    private void drawExit(Graphics2D g, int px, int py, double time, boolean open) {
        if (open) {
            int a = (int) (90 + 70 * Math.sin(time * 4));
            g.setColor(new Color(61, 209, 111, Math.max(0, a)));
            g.fillOval(px - 10, py - 10, T + 20, T + 20);
        }
        g.drawImage(assets.sprite("exit", T), px, py, null);
        if (!open) {
            g.setColor(new Color(0, 0, 0, 90));
            g.fillRect(px, py, T, T);
        }
    }

    private void drawSwitch(Graphics2D g, int px, int py, boolean on, double time) {
        if (on) {
            int a = (int) (60 + 40 * Math.sin(time * 6));
            g.setColor(new Color(56, 214, 232, a));
            g.fillOval(px + 2, py + 2, T - 4, T - 4);
        }
        g.drawImage(assets.sprite(on ? "switch_on" : "switch_off", T), px, py, null);
    }

    private void drawLaser(Graphics2D g, int px, int py, LaserState state, boolean horizontal,
                           double securityRemaining, double time) {
        AffineTransform old = g.getTransform();
        if (!horizontal) g.rotate(Math.PI / 2, px + T / 2.0, py + T / 2.0);
        Composite oldComp = g.getComposite();
        switch (state) {
            case ACTIVE -> {
                float flicker = (float) (0.75 + 0.25 * Math.sin(time * 40) * Math.sin(time * 13));
                g.setColor(new Color(255, 40, 40, (int) (70 * flicker)));
                g.fillRect(px, py + T / 2 - 14, T, 28);
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.4f, flicker)));
                g.drawImage(assets.spriteStretched("laser_active_h", T, 40), px, py + T / 2 - 20, null);
            }
            case WARNING -> {
                double hz = 4 + (1 - Math.min(1, securityRemaining)) * 14;
                boolean visible = Math.sin(time * hz * Math.PI * 2) > 0;
                drawEmitters(g, px, py);
                if (visible) {
                    g.drawImage(assets.spriteStretched("laser_warning", T, 40), px, py + T / 2 - 20, null);
                    g.setColor(new Color(255, 190, 40, 70));
                    g.fillRect(px, py + T / 2 - 12, T, 24);
                }
            }
            case OFF -> {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.8f));
                drawEmitters(g, px, py);
            }
        }
        g.setComposite(oldComp);
        g.setTransform(old);
        g.setStroke(new BasicStroke(1));
    }

    private void drawEmitters(Graphics2D g, int px, int py) {
        g.drawImage(assets.sprite("laser_emitter_a", 30), px - 4, py + T / 2 - 15, null);
        g.drawImage(assets.sprite("laser_emitter_b", 30), px + T - 26, py + T / 2 - 15, null);
    }
}
