import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws everything that moves or appears on the board. Each snapshot view type has its
 * own EntityPainter in a registry (Strategy), and characters are drawn in y order.
 */
public final class EntityRenderer {
    private static final int T = Layout.TILE;
    private static final Color SHADOW = new Color(0, 0, 0, 90);

    private final Assets assets;
    private final Map<Class<?>, EntityPainter<?>> painters = new HashMap<>();
    private final Map<String, BufferedImage> whiteCache = new HashMap<>();
    private EffectsSystem effects;

    public EntityRenderer(Assets assets) {
        this.assets = assets;
        register(GameSnapshot.PlayerView.class, this::paintPlayer);
        register(GameSnapshot.EnemyView.class, this::paintEnemy);
        register(GameSnapshot.BossView.class, this::paintBoss);
        register(GameSnapshot.BombView.class, this::paintBomb);
        register(GameSnapshot.PowerUpView.class, this::paintPowerUp);
    }

    private <V> void register(Class<V> type, EntityPainter<V> painter) {
        painters.put(type, painter);
    }

    @SuppressWarnings("unchecked")
    private <V> void paint(Graphics2D g, V view, Motion m, double time) {
        EntityPainter<V> p = (EntityPainter<V>) painters.get(view.getClass());
        if (p != null) p.paint(g, view, m, time);
    }

    /** One drawable character with its sort key. */
    private record Actor(Object view, Motion motion, double sortY) { }

    public void render(Graphics2D g, GameSnapshot s, Map<Integer, Motion> motions, double time, EffectsSystem fx) {
        this.effects = fx;
        for (GameSnapshot.PowerUpView p : s.powerUps()) paint(g, p, null, time);
        for (GameSnapshot.BombView b : s.bombs()) paint(g, b, null, time);
        drawExplosions(g, s);

        List<Actor> actors = new ArrayList<>();
        for (GameSnapshot.EnemyView e : s.enemies()) actors.add(actor(e, e.id(), e.position(), motions));
        if (s.boss() != null) actors.add(actor(s.boss(), s.boss().id(), s.boss().position(), motions));
        if (s.player() != null && s.player().alive()) {
            actors.add(actor(s.player(), s.player().id(), s.player().position(), motions));
        }
        actors.sort((a, b) -> Double.compare(a.sortY(), b.sortY()));
        for (Actor a : actors) paint(g, a.view(), a.motion(), time);
    }

    private static Actor actor(Object view, int id, Position p, Map<Integer, Motion> motions) {
        Motion m = motions.get(id);
        return new Actor(view, m, m != null ? m.y() : p.getY());
    }

    // ------------------------------------------------------------------ helpers

    private static double vx(Motion m, Position p) { return Layout.px(m != null ? m.x() : p.getX()); }

    private static double vy(Motion m, Position p) { return Layout.py(m != null ? m.y() : p.getY()); }

    private static void shadow(Graphics2D g, double x, double y, int w) {
        g.setColor(SHADOW);
        g.fillOval((int) (x + (T - w) / 2.0), (int) (y + T - 14), w, 12);
    }

    /** Draws a sprite with horizontal squash, anchored at the bottom centre of the tile. */
    private static void drawSquashed(Graphics2D g, BufferedImage img, double x, double y, double sx, double sy) {
        AffineTransform old = g.getTransform();
        g.translate(x + T / 2.0, y + T);
        g.scale(sx, sy);
        g.drawImage(img, -img.getWidth() / 2, -img.getHeight(), null);
        g.setTransform(old);
    }

    // ------------------------------------------------------------------ painters

    private void paintPlayer(Graphics2D g, GameSnapshot.PlayerView p, Motion m, double time) {
        double x = vx(m, p.position());
        double y = vy(m, p.position());
        shadow(g, x, y, 40);
        double sq = m != null ? m.squash() : 1;
        double bob = m != null ? m.bob() : Math.sin(time * 3) * 1.2;
        String name = "player_" + p.direction().name().toLowerCase();
        Composite old = g.getComposite();
        if (p.invulnerable() && ((int) (time * 10)) % 2 == 0) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
        }
        drawSquashed(g, assets.sprite(name, T), x, y + bob - 2, sq, 1 / sq);
        g.setComposite(old);
    }

    private void paintEnemy(Graphics2D g, GameSnapshot.EnemyView e, Motion m, double time) {
        double x = vx(m, e.position());
        double y = vy(m, e.position());
        shadow(g, x, y, 38);
        double bob = m != null && m.isMoving() ? m.bob() : Math.sin(time * 4 + e.id()) * 1.5;
        double sq = m != null ? m.squash() : 1;
        String name = e.chasing() ? "enemy_chase" : "enemy_normal";
        drawSquashed(g, assets.sprite(name, T - 4), x + 2, y + bob - 2, sq, 1 / sq);
        if (e.chasing()) {
            Text.draw(g, "!", x + T - 10, y + 12 + Math.sin(time * 10) * 2, Fonts.press(16),
                    new Color(0xFF4D4D), Text.OUTLINE, Text.Align.CENTER);
        }
    }

    private void paintBoss(Graphics2D g, GameSnapshot.BossView b, Motion m, double time) {
        double x = vx(m, b.position());
        double y = vy(m, b.position());
        int size = (int) (T * 1.4);
        g.setColor(new Color(0, 0, 0, 110));
        g.fillOval((int) x - 6, (int) y + T - 16, T + 12, 16);
        if (b.vulnerable()) {
            float a = (float) (0.45 + 0.35 * Math.sin(time * 10));
            g.setStroke(new BasicStroke(4));
            g.setColor(new Color(1f, 0.85f, 0.2f, a));
            g.drawOval((int) x - 10, (int) y - 14, T + 20, T + 22);
            g.setStroke(new BasicStroke(1));
        }
        String name = b.name().equalsIgnoreCase("Altair") ? "boss_altair" : "boss_cerberus";
        double breathe = 1 + 0.02 * Math.sin(time * 2.5);
        AffineTransform old = g.getTransform();
        g.translate(x + T / 2.0, y + T - 2);
        g.scale(breathe, 1 / breathe);
        g.drawImage(assets.sprite(name, size), -size / 2, -size, null);
        double flash = effects == null ? 0 : effects.bossFlash();
        if (flash > 0) {
            Composite oc = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) flash));
            g.drawImage(white(name, size), -size / 2, -size, null);
            g.setComposite(oc);
        }
        g.setTransform(old);
    }

    /** White silhouette of a sprite, used for the hit flash. */
    private BufferedImage white(String name, int size) {
        return whiteCache.computeIfAbsent(name + size, k -> {
            BufferedImage src = assets.sprite(name, size);
            BufferedImage out = Assets.blank(src.getWidth(), src.getHeight());
            for (int y = 0; y < src.getHeight(); y++) {
                for (int x = 0; x < src.getWidth(); x++) {
                    int a = src.getRGB(x, y) >>> 24;
                    out.setRGB(x, y, a << 24 | 0xFFFFFF);
                }
            }
            return out;
        });
    }

    private void paintBomb(Graphics2D g, GameSnapshot.BombView b, Motion m, double time) {
        double x = Layout.px(b.position().getX());
        double y = Layout.py(b.position().getY());
        shadow(g, x, y, 36);
        double speed = 6 + 22 * b.fuseProgress();
        double pulse = 1 + 0.07 * Math.sin(time * speed);
        String name = switch (b.type()) {
            case NORMAL -> "bomb_normal";
            case PUMPED -> "bomb_pumped";
            case REMOTE -> "bomb_remote";
        };
        drawSquashed(g, assets.sprite(name, T - 8), x + 4, y - 2, pulse, pulse);
        if (b.fuseProgress() > 0.7 && ((int) (time * speed)) % 2 == 0) {
            g.setColor(new Color(255, 60, 40, 70));
            g.fillOval((int) x + 8, (int) y + 8, T - 16, T - 16);
        }
    }

    private void paintPowerUp(Graphics2D g, GameSnapshot.PowerUpView p, Motion m, double time) {
        double x = Layout.px(p.position().getX());
        double y = Layout.py(p.position().getY());
        double bob = Math.sin(time * 3 + p.id()) * 4;
        g.setColor(new Color(255, 255, 255, (int) (30 + 20 * Math.sin(time * 4 + p.id()))));
        g.fillOval((int) x + 8, (int) y + 8, T - 16, T - 16);
        shadow(g, x, y, 30);
        String name = switch (p.type()) {
            case BOMB_UP -> "powerup_bomb";
            case FIRE_UP -> "powerup_fire";
            case SPEED_UP -> "powerup_speed";
            case REMOTE_DETONATOR -> "powerup_remote";
            case HEART -> "powerup_heart";
        };
        double pop = effects == null ? 1 : effects.powerUpScale(p.position());
        if (pop >= 1) {
            g.drawImage(assets.sprite(name, T - 16), (int) x + 8, (int) (y + 6 + bob), null);
        } else {
            int size = Math.max(2, (int) ((T - 16) * pop));
            g.drawImage(assets.sprite(name, T - 16), (int) (x + T / 2.0 - size / 2.0), (int) (y + T / 2.0 - size / 2.0),
                    size, size, null);
        }
    }

    private void drawExplosions(Graphics2D g, GameSnapshot s) {
        Composite old = g.getComposite();
        for (GameSnapshot.ExplosionView e : s.explosions()) {
            float alpha = (float) Math.max(0, 1 - Math.max(0, e.progress() - 0.5) * 2);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            double grow = Easing.outBack(Math.min(1, e.progress() * 4));
            for (Position p : e.tiles()) {
                int x = (int) Layout.px(p.getX());
                int y = (int) Layout.py(p.getY());
                if (p.equals(e.origin())) {
                    int size = (int) (T * (0.8 + 0.4 * grow));
                    g.drawImage(assets.sprite("explosion_center", size), x + (T - size) / 2, y + (T - size) / 2, null);
                } else if (p.getY() == e.origin().getY()) {
                    int h = Math.max(4, (int) (44 * grow));
                    g.drawImage(assets.spriteStretched("explosion_horizontal", T, 44), x, y + T / 2 - h / 2, T, h, null);
                } else {
                    int w = Math.max(4, (int) (44 * grow));
                    g.drawImage(assets.spriteStretched("explosion_vertical", 44, T), x + T / 2 - w / 2, y, w, T, null);
                }
            }
        }
        g.setComposite(old);
    }

    /** Boss warning tiles and the active attack (drawn above the characters). */
    public void renderBossAttack(Graphics2D g, GameSnapshot s, double time) {
        GameSnapshot.BossView b = s.boss();
        if (b == null || b.targetTiles().isEmpty()) return;
        boolean missile = b.attackName().startsWith("Missile");
        boolean warning = b.state() == BossState.WARNING;
        for (Position p : b.targetTiles()) {
            int x = (int) Layout.px(p.getX());
            int y = (int) Layout.py(p.getY());
            if (warning) {
                int a = (int) (70 + 60 * Math.sin(time * 14));
                g.setColor(new Color(255, 40, 40, Math.max(20, a)));
                g.fillRect(x, y, T, T);
                double spin = time * 2;
                int size = (int) (T * (0.8 + 0.1 * Math.sin(time * 8)));
                AffineTransform old = g.getTransform();
                g.rotate(missile ? spin : 0, x + T / 2.0, y + T / 2.0);
                g.drawImage(assets.sprite("target_reticle", size), x + (T - size) / 2, y + (T - size) / 2, null);
                g.setTransform(old);
            } else {
                g.setColor(new Color(255, 90, 40, 80));
                g.fillRect(x, y, T, T);
                if (missile) {
                    g.drawImage(assets.sprite("missile_impact", T + 12), x - 6, y - 10, null);
                } else if (isRowOf(b, p)) {
                    g.drawImage(assets.spriteStretched("beam_horizontal", T, 40), x, y + T / 2 - 20, null);
                } else {
                    g.drawImage(assets.spriteStretched("beam_vertical", 40, T), x + T / 2 - 20, y, null);
                }
            }
        }
    }

    /** A target tile belongs to a horizontal beam when a neighbour on the same row is also a target. */
    private static boolean isRowOf(GameSnapshot.BossView b, Position p) {
        return b.targetTiles().contains(new Position(p.getX() - 1, p.getY()))
                || b.targetTiles().contains(new Position(p.getX() + 1, p.getY()));
    }
}
