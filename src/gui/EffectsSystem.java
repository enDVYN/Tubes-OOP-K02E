import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Visual feedback for game events (Observer). Game threads call onEvent(); the events
 * wait in a thread-safe queue and are turned into particles, floating text, shake,
 * flashes and banners on the EDT in update().
 */
public final class EffectsSystem implements GameEventListener {
    private static final int T = Layout.TILE;
    private static final int MAX_PARTICLES = 900;

    private static final class Particle {
        double x, y, vx, vy, life, maxLife, size, gravity;
        Color color;
    }

    private static final class FloatText {
        String text;
        double x, y, life, maxLife;
        Color color;
        int size;
    }

    private static final class Ring {
        double x, y, life, maxLife, radius;
        Color color;
    }

    private static final class Ghost {
        String sprite;
        double x, y, life;
    }

    private static final class Banner {
        BufferedImage image;
        String fallback;
        String subtitle;
        double life, maxLife;
        int width;
    }

    /** A burst that should happen a little later (boss defeat chain). */
    private static final class Delayed {
        double at, x, y;
    }

    private final Assets assets;
    private final Sfx sfx;
    private final Queue<GameEvent> incoming = new ConcurrentLinkedQueue<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<FloatText> texts = new ArrayList<>();
    private final List<Ring> rings = new ArrayList<>();
    private final List<Ghost> ghosts = new ArrayList<>();
    private final List<Delayed> delayed = new ArrayList<>();
    private final Map<Position, Double> powerUpBorn = new HashMap<>();
    private final Random random = new Random();
    private Banner banner;
    private double clock;
    private double trauma;
    private double shakeX;
    private double shakeY;
    private double whiteFlash;
    private double redFlash;
    private double hitstop;
    private double slowmo;
    private double bossHitAt = -10;
    private boolean cerberusIntroShown;
    private double ambientTimer;

    public EffectsSystem(Assets assets, Sfx sfx) {
        this.assets = assets;
        this.sfx = sfx;
    }

    @Override
    public void onEvent(GameEvent event) {
        incoming.add(event);
    }

    public void clear() {
        incoming.clear();
        particles.clear();
        texts.clear();
        rings.clear();
        ghosts.clear();
        delayed.clear();
        powerUpBorn.clear();
        banner = null;
        trauma = whiteFlash = redFlash = hitstop = slowmo = 0;
        cerberusIntroShown = false;
    }

    // ------------------------------------------------------------------ queries used by renderers

    public double shakeX() { return shakeX; }
    public double shakeY() { return shakeY; }

    /** Visual time scale: 0 during hitstop, 0.3 during slow motion, else 1. */
    public double timeScale() { return hitstop > 0 ? 0 : slowmo > 0 ? 0.3 : 1; }

    /** 1 right after the boss was hit, fading to 0. */
    public double bossFlash() { return Math.max(0, 1 - (clock - bossHitAt) / 0.25); }

    /** Pop-in scale of a power-up that just appeared (1 when settled). */
    public double powerUpScale(Position p) {
        Double born = powerUpBorn.get(p);
        if (born == null) return 1;
        double t = (clock - born) / 0.35;
        return t >= 1 ? 1 : Math.max(0.05, Easing.outBack(t));
    }

    // ------------------------------------------------------------------ update

    public void update(double dt) {
        clock += dt;
        GameEvent e;
        while ((e = incoming.poll()) != null) handle(e);
        hitstop = Math.max(0, hitstop - dt);
        slowmo = Math.max(0, slowmo - dt);
        double vdt = dt * timeScale();
        ambient(dt);

        for (Iterator<Delayed> it = delayed.iterator(); it.hasNext(); ) {
            Delayed d = it.next();
            if (clock >= d.at) {
                burst(d.x, d.y, 26, new Color(0xFF8A1F), 220, 0.7);
                burst(d.x, d.y, 10, Color.WHITE, 160, 0.4);
                trauma = Math.min(1, trauma + 0.25);
                sfx.play(Sfx.Sound.BOOM);
                it.remove();
            }
        }
        for (Iterator<Particle> it = particles.iterator(); it.hasNext(); ) {
            Particle p = it.next();
            p.life -= vdt;
            if (p.life <= 0) {
                it.remove();
                continue;
            }
            p.vy += p.gravity * vdt;
            p.vx *= 1 - 1.8 * vdt;
            p.x += p.vx * vdt;
            p.y += p.vy * vdt;
        }
        texts.removeIf(t -> (t.life -= dt) <= 0);
        for (FloatText t : texts) t.y -= 38 * dt;
        rings.removeIf(r -> (r.life -= dt) <= 0);
        ghosts.removeIf(g -> (g.life -= dt) <= 0);
        powerUpBorn.values().removeIf(b -> clock - b > 1);
        if (banner != null && (banner.life -= dt) <= 0) banner = null;

        trauma = Math.max(0, trauma - dt * 1.6);
        double s = trauma * trauma * 14;
        shakeX = (random.nextDouble() * 2 - 1) * s;
        shakeY = (random.nextDouble() * 2 - 1) * s;
        whiteFlash = Math.max(0, whiteFlash - dt * 3);
        redFlash = Math.max(0, redFlash - dt * 1.6);
    }

    private static double cx(Position p) { return Layout.px(p.getX()) + T / 2.0; }
    private static double cy(Position p) { return Layout.py(p.getY()) + T / 2.0; }

    private void handle(GameEvent e) {
        Position p = e.position();
        switch (e.type()) {
            case BOMB_PLACED -> {
                burst(cx(p), cy(p) + 20, 8, new Color(0x8B93A5), 60, 0.4);
                sfx.play(Sfx.Sound.PLACE);
            }
            case BOMB_EXPLODED -> {
                for (Position t : e.tiles()) {
                    burst(cx(t), cy(t), 7, new Color(0xFF8A1F), 140, 0.55);
                    burst(cx(t), cy(t), 3, new Color(0xFFD23F), 90, 0.35);
                }
                burst(cx(p), cy(p), 14, Color.WHITE, 220, 0.3);
                ring(cx(p), cy(p), new Color(255, 200, 80), 0.35, 70);
                whiteFlash = Math.max(whiteFlash, 0.22);
                trauma = Math.min(1, trauma + 0.35);
                sfx.play(Sfx.Sound.BOOM);
            }
            case BLOCK_DESTROYED -> debris(cx(p), cy(p));
            case POWERUP_SPAWNED -> {
                powerUpBorn.put(p, clock);
                ring(cx(p), cy(p), new Color(255, 255, 255), 0.4, 40);
                sparkle(cx(p), cy(p), 10);
            }
            case POWERUP_COLLECTED -> {
                sparkle(cx(p), cy(p), 18);
                ring(cx(p), cy(p), new Color(0x3DD16F), 0.4, 44);
                text(pickupLabel(e.text()), cx(p), cy(p) - 20, new Color(0x3DD16F), 16);
                sfx.play(Sfx.Sound.PICKUP);
            }
            case ENEMY_KILLED -> {
                ghost("enemy_normal", p);
                burst(cx(p), cy(p), 16, new Color(0x38D6E8), 160, 0.5);
                burst(cx(p), cy(p), 8, Color.WHITE, 120, 0.25);
                text("+" + e.value(), cx(p), cy(p) - 16, new Color(0xFFD23F), 16);
                sfx.play(Sfx.Sound.ZAP);
            }
            case PLAYER_HIT -> {
                redFlash = 1;
                trauma = Math.min(1, trauma + 0.5);
                hitstop = 0.05;
                text("-1 LIFE", cx(p), cy(p) - 24, new Color(0xFF4D4D), 16);
                burst(cx(p), cy(p), 14, new Color(0xFF4D4D), 150, 0.45);
                sfx.play(Sfx.Sound.HIT);
            }
            case PLAYER_DIED -> {
                trauma = 1;
                redFlash = 1.4;
            }
            case SWITCH_ACTIVATED -> {
                ring(cx(p), cy(p), new Color(0x38D6E8), 0.7, 120);
                ring(cx(p), cy(p), new Color(0x38D6E8), 0.5, 70);
                showBanner("ui/banners/banner_switch_on.png", "SWITCH ON", "reset".equals(e.text()) ? "TIMER RESET" : "", 1.3, 600);
                sfx.play(Sfx.Sound.SWITCH);
            }
            case LASER_WARNING -> sfx.play(Sfx.Sound.WARNING);
            case LASER_ACTIVE -> {
                whiteFlash = Math.max(whiteFlash, 0.08);
                sfx.play(Sfx.Sound.ZAP);
            }
            case BOSS_SPAWNED -> {
                String img = e.text().equalsIgnoreCase("Altair") ? "ui/banners/banner_boss_altair.png" : "ui/banners/banner_boss_cerberus.png";
                showBanner(img, e.text().toUpperCase(), "", 2.0, 896);
                trauma = Math.min(1, trauma + 0.6);
                ring(cx(p), cy(p), new Color(0xE23B3B), 0.8, 150);
            }
            case BOSS_WARNING -> {
                if (!cerberusIntroShown) {
                    cerberusIntroShown = true;
                    showBanner("ui/banners/banner_boss_cerberus.png", "CERBERUS", "", 1.0, 896);
                } else {
                    showBanner("ui/banners/banner_warning.png", "WARNING!", e.text().toUpperCase(), 1.0, 896);
                }
                sfx.play(Sfx.Sound.WARNING);
            }
            case BOSS_ATTACK -> {
                trauma = Math.min(1, trauma + 0.7);
                whiteFlash = Math.max(whiteFlash, 0.18);
                for (Position t : e.tiles()) burst(cx(t), cy(t), 4, new Color(0xFF5A28), 160, 0.5);
                sfx.play(Sfx.Sound.BIG_BOOM);
            }
            case BOSS_VULNERABLE -> {
                text("VULNERABLE!", cx(p), cy(p) - 50, new Color(0xFFD23F), 16);
                sfx.play(Sfx.Sound.VULNERABLE);
            }
            case BOSS_HIT -> {
                bossHitAt = clock;
                hitstop = 0.05;
                trauma = Math.min(1, trauma + 0.4);
                text("-" + e.value(), cx(p), cy(p) - 50, Color.WHITE, 24);
                burst(cx(p), cy(p), 20, new Color(0xFFD23F), 200, 0.5);
            }
            case BOSS_DEFEATED -> {
                slowmo = 0.9;
                ghost(e.text().equalsIgnoreCase("Altair") ? "boss_altair" : "boss_cerberus", p);
                for (int i = 0; i < 6; i++) {
                    Delayed d = new Delayed();
                    d.at = clock + i * 0.18;
                    d.x = cx(p) + (random.nextDouble() - 0.5) * 90;
                    d.y = cy(p) + (random.nextDouble() - 0.5) * 70;
                    delayed.add(d);
                }
                text("+" + e.value(), cx(p), cy(p) - 60, new Color(0xFFD23F), 24);
                whiteFlash = 0.6;
                sfx.play(Sfx.Sound.BIG_BOOM);
            }
            case GAME_WON -> {
                for (int i = 0; i < 160; i++) confetti(random.nextDouble() * GameCanvas.W, -20 - random.nextDouble() * 200);
                sfx.play(Sfx.Sound.WIN);
            }
            case GAME_LOST -> sfx.play(Sfx.Sound.LOSE);
            case PLAYER_MOVED -> {
                if (e.from() != null && random.nextInt(3) == 0) {
                    burst(cx(e.from()), cy(e.from()) + 24, 2, new Color(0x5A6070), 30, 0.35);
                }
            }
            case GATES_OPENED, GATES_CLOSED -> sfx.play(Sfx.Sound.SWITCH);
            default -> { }
        }
    }

    private static String pickupLabel(String name) {
        return switch (name) {
            case "Bomb Up" -> "+BOMB UP";
            case "Fire Up" -> "+FIRE UP";
            case "Speed Up" -> "+SPEED UP";
            case "Heart" -> "+1 LIFE";
            case "Remote Detonator" -> "REMOTE UNLOCKED!";
            default -> "+" + name.toUpperCase();
        };
    }

    // ------------------------------------------------------------------ spawners

    private Particle particle() {
        if (particles.size() >= MAX_PARTICLES) particles.remove(0);
        Particle p = new Particle();
        particles.add(p);
        return p;
    }

    private void burst(double x, double y, int n, Color c, double speed, double life) {
        for (int i = 0; i < n; i++) {
            Particle p = particle();
            double a = random.nextDouble() * Math.PI * 2;
            double v = speed * (0.3 + random.nextDouble() * 0.7);
            p.x = x;
            p.y = y;
            p.vx = Math.cos(a) * v;
            p.vy = Math.sin(a) * v;
            p.life = p.maxLife = life * (0.6 + random.nextDouble() * 0.6);
            p.size = 3 + random.nextInt(4);
            p.color = c;
            p.gravity = 60;
        }
    }

    private void debris(double x, double y) {
        Color[] cols = {new Color(0xB8642A), new Color(0x8A4A1E), new Color(0xFFB340), new Color(0x2E2E2E)};
        for (int i = 0; i < 18; i++) {
            Particle p = particle();
            p.x = x + (random.nextDouble() - 0.5) * 30;
            p.y = y + (random.nextDouble() - 0.5) * 30;
            p.vx = (random.nextDouble() - 0.5) * 260;
            p.vy = -80 - random.nextDouble() * 180;
            p.life = p.maxLife = 0.6 + random.nextDouble() * 0.4;
            p.size = 4 + random.nextInt(5);
            p.color = cols[random.nextInt(cols.length)];
            p.gravity = 600;
        }
    }

    private void sparkle(double x, double y, int n) {
        for (int i = 0; i < n; i++) {
            Particle p = particle();
            p.x = x + (random.nextDouble() - 0.5) * 40;
            p.y = y + (random.nextDouble() - 0.5) * 40;
            p.vx = (random.nextDouble() - 0.5) * 40;
            p.vy = -40 - random.nextDouble() * 60;
            p.life = p.maxLife = 0.5 + random.nextDouble() * 0.5;
            p.size = 3;
            p.color = random.nextBoolean() ? Color.WHITE : new Color(0xFFD23F);
            p.gravity = 0;
        }
    }

    private void confetti(double x, double y) {
        Color[] cols = {new Color(0xFF8A1F), new Color(0x38D6E8), new Color(0xFFD23F), new Color(0x3DD16F), new Color(0xE23B3B)};
        Particle p = particle();
        p.x = x;
        p.y = y;
        p.vx = (random.nextDouble() - 0.5) * 120;
        p.vy = 80 + random.nextDouble() * 120;
        p.life = p.maxLife = 2.5 + random.nextDouble();
        p.size = 5 + random.nextInt(4);
        p.color = cols[random.nextInt(cols.length)];
        p.gravity = 40;
    }

    private void ring(double x, double y, Color c, double life, double radius) {
        Ring r = new Ring();
        r.x = x;
        r.y = y;
        r.color = c;
        r.life = r.maxLife = life;
        r.radius = radius;
        rings.add(r);
    }

    private void text(String s, double x, double y, Color c, int size) {
        FloatText t = new FloatText();
        t.text = s;
        t.x = x;
        t.y = y;
        t.color = c;
        t.size = size;
        t.life = t.maxLife = 1.1;
        texts.add(t);
    }

    private void ghost(String sprite, Position p) {
        Ghost g = new Ghost();
        g.sprite = sprite;
        g.x = Layout.px(p.getX());
        g.y = Layout.py(p.getY());
        g.life = 0.5;
        ghosts.add(g);
    }

    /** Dust puff when a gate opens or closes. */
    public void dust(Position p) {
        for (int i = 0; i < 12; i++) {
            Particle d = particle();
            d.x = cx(p) + (random.nextDouble() - 0.5) * T;
            d.y = cy(p) + T / 2.0 - 6;
            d.vx = (random.nextDouble() - 0.5) * 90;
            d.vy = -20 - random.nextDouble() * 40;
            d.life = d.maxLife = 0.5 + random.nextDouble() * 0.4;
            d.size = 4 + random.nextInt(4);
            d.color = new Color(0x6B7280);
            d.gravity = 30;
        }
    }

    /** Slow floating motes over the board, just for atmosphere. */
    private void ambient(double dt) {
        ambientTimer -= dt;
        if (ambientTimer > 0) return;
        ambientTimer = 0.12;
        Particle d = particle();
        d.x = Layout.BOARD_X + random.nextDouble() * Layout.BOARD_W;
        d.y = Layout.BOARD_Y + Layout.BOARD_H - random.nextDouble() * 60;
        d.vx = (random.nextDouble() - 0.5) * 10;
        d.vy = -12 - random.nextDouble() * 14;
        d.life = d.maxLife = 4 + random.nextDouble() * 3;
        d.size = 2;
        d.color = random.nextInt(4) == 0 ? new Color(255, 138, 31, 120) : new Color(180, 190, 210, 70);
        d.gravity = 0;
    }

    public void showBanner(String image, String fallback, String subtitle, double secs, int width) {
        Banner b = new Banner();
        b.image = assets.image(image);
        b.fallback = fallback;
        b.subtitle = subtitle;
        b.life = b.maxLife = secs;
        b.width = width;
        banner = b;
    }

    // ------------------------------------------------------------------ rendering

    /** Effects that live on the board (drawn with the same shake as the board). */
    public void renderWorld(Graphics2D g) {
        Composite old = g.getComposite();
        for (Ghost gh : ghosts) {
            float a = (float) Math.max(0, gh.life / 0.5);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            int size = (int) (T * (1 + (1 - a) * 0.4));
            g.drawImage(assets.sprite(gh.sprite, size), (int) gh.x - (size - T) / 2, (int) gh.y - (size - T), null);
        }
        g.setComposite(old);
        for (Ring r : rings) {
            double t = 1 - r.life / r.maxLife;
            int rad = (int) (r.radius * Easing.outCubic(t));
            g.setStroke(new BasicStroke((float) (6 * (1 - t) + 1)));
            g.setColor(Text.withAlpha(r.color, (int) (220 * (1 - t))));
            g.drawOval((int) r.x - rad, (int) r.y - rad, rad * 2, rad * 2);
        }
        g.setStroke(new BasicStroke(1));
        for (Particle p : particles) {
            int a = (int) (255 * Math.min(1, p.life / p.maxLife * 1.5));
            g.setColor(Text.withAlpha(p.color, a));
            int s = (int) Math.max(1, p.size * (0.4 + 0.6 * p.life / p.maxLife));
            g.fillRect((int) p.x - s / 2, (int) p.y - s / 2, s, s);
        }
        for (FloatText t : texts) {
            int a = (int) (255 * Math.min(1, t.life / t.maxLife * 2));
            double pop = 1 + 0.3 * Math.max(0, (t.life - (t.maxLife - 0.15)) / 0.15);
            Text.draw(g, t.text, t.x, t.y, Fonts.silkBold((float) (t.size * pop)), Text.withAlpha(t.color, a),
                    Text.OUTLINE, Text.Align.CENTER);
        }
    }

    /** Screen-space effects: hit vignette, flashes and banners. */
    public void renderOverlay(Graphics2D g) {
        if (redFlash > 0) {
            int a = (int) (Math.min(1, redFlash) * 150);
            g.setPaint(new RadialGradientPaint(new Point2D.Double(640, 400), 720, new float[] {0.45f, 1f},
                    new Color[] {new Color(255, 0, 0, 0), new Color(200, 0, 0, a)}));
            g.fillRect(0, 0, GameCanvas.W, GameCanvas.H);
            g.setColor(new Color(255, 30, 30, (int) (Math.min(1, redFlash) * 50)));
            g.fillRect(0, 0, GameCanvas.W, GameCanvas.H);
        }
        if (whiteFlash > 0) {
            g.setColor(new Color(255, 255, 255, (int) (Math.min(1, whiteFlash) * 140)));
            g.fillRect(Layout.BOARD_X, Layout.BOARD_Y, Layout.BOARD_W, Layout.BOARD_H);
        }
        if (banner != null) {
            g.setClip(Layout.BOARD_X, Layout.BOARD_Y, Layout.BOARD_W, Layout.BOARD_H);
            drawBanner(g, banner);
            g.setClip(null);
        }
    }

    private void drawBanner(Graphics2D g, Banner b) {
        double age = b.maxLife - b.life;
        double in = Easing.outBack(Math.min(1, age / 0.3));
        double out = b.life < 0.25 ? Easing.inOutSine(1 - b.life / 0.25) : 0;
        int w = b.width;
        int h = b.image != null ? (int) Math.round(b.image.getHeight() * (w / (double) b.image.getWidth())) : 90;
        double centerX = Layout.BOARD_X + Layout.BOARD_W / 2.0;
        double x = centerX - w / 2.0 + (1 - in) * -1100 + out * 1100;
        int y = Layout.BOARD_Y + 120;
        if (b.image != null) {
            g.drawImage(b.image, (int) x, y, w, h, null);
        } else {
            g.setColor(new Color(20, 10, 12, 220));
            g.fillRect((int) x, y, w, h);
            Text.draw(g, b.fallback, x + w / 2.0, y + h / 2.0 + 16, Fonts.press(32), new Color(0xFF4D4D), Text.SHADOW,
                    Text.Align.CENTER);
        }
        if (!b.subtitle.isEmpty()) {
            Text.draw(g, b.subtitle, x + w / 2.0, y + h + 34, Fonts.press(24), new Color(0xFFD23F), Text.OUTLINE,
                    Text.Align.CENTER);
        }
    }
}
