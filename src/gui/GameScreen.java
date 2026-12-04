package gui;

import block.Block;
import block.DestructibleBlock;
import block.IndestructibleBlock;
import bomb.Bomb;
import bomb.Explosion;
import bomb.PumpedBomb;
import common.BombType;
import common.Position;
import enemy.Boss;
import enemy.ChaseEnemy;
import enemy.Enemy;
import enemy.MissileBarrage;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import map.ExitTile;
import map.GameMap;
import map.GateTile;
import map.LaserTrapTile;
import map.SecuritySystem;
import map.SwitchTile;
import map.Tile;
import player.Player;
import powerup.AbstractPowerUp;
import world.GameWorld;

class GameScreen {
    static final int TILE = 60;
    static final int MAP_X = 220;
    static final int MAP_Y = 120;

    private static final Color CYAN = new Color(80, 220, 255);
    private static final Color RED = new Color(255, 70, 80);
    private static final Color YELLOW = new Color(255, 214, 90);
    private static final Color GREEN = new Color(110, 230, 120);
    private static final Color TEXT = new Color(230, 236, 245);
    private static final Color MUTED = new Color(140, 150, 170);
    private static final Color PANEL = new Color(17, 21, 30, 235);
    private static final Color PANEL_BORDER = new Color(52, 62, 82);

    private static final class Motion {
        double fromX;
        double fromY;
        double toX;
        double toY;
        long start;
        double duration;

        double[] at(long now) {
            double t = duration <= 0 ? 1 : Math.min(1, (now - start) / 1e9 / duration);
            return new double[] {fromX + (toX - fromX) * t, fromY + (toY - fromY) * t};
        }
    }

    private static final class Effect {
        final String sprite;
        final double x;
        final double y;
        final long start;
        final double duration;
        final double size;
        final boolean shrink;

        Effect(String sprite, double x, double y, long start, double duration, double size, boolean shrink) {
            this.sprite = sprite;
            this.x = x;
            this.y = y;
            this.start = start;
            this.duration = duration;
            this.size = size;
            this.shrink = shrink;
        }
    }

    private static final class Banner {
        final String sprite;
        final double duration;
        final int maxWidth;
        final int centerY;

        Banner(String sprite, double duration, int maxWidth, int centerY) {
            this.sprite = sprite;
            this.duration = duration;
            this.maxWidth = maxWidth;
            this.centerY = centerY;
        }
    }

    private final Assets assets;
    private final Map<Object, Motion> motions = new IdentityHashMap<>();
    private final Map<Enemy, double[]> lastEnemyPositions = new IdentityHashMap<>();
    private final Set<Object> knownExplosions = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Block> knownBlocks = Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<Effect> effects = new ArrayList<>();
    private final Deque<Banner> banners = new ArrayDeque<>();
    private long bannerStart;
    private boolean securityWasActive;
    private String lastBossName;
    private int lastBossHealth;
    private int lastBossPhase;
    private long shakeUntil;
    private double shakeStrength;
    private long bossFlashUntil;
    private double bossBarFill = 1;

    GameScreen(Assets assets) {
        this.assets = assets;
    }

    void reset(long now) {
        motions.clear();
        lastEnemyPositions.clear();
        knownExplosions.clear();
        knownBlocks.clear();
        effects.clear();
        banners.clear();
        securityWasActive = false;
        lastBossName = null;
        lastBossHealth = 0;
        lastBossPhase = 1;
        shakeUntil = 0;
        bossFlashUntil = 0;
        bossBarFill = 1;
        bannerStart = now;
        banners.add(new Banner("banner_map_e_intro", 2.2, 1000, 400));
    }

    void draw(Graphics2D g, GameWorld world, long now) {
        detectEvents(world, now);
        Draw.fill(g, new Color(11, 13, 19), 0, 0, 1280, 720);
        drawSidePanels(g, world, now);
        AffineTransform base = g.getTransform();
        if (now < shakeUntil) {
            double remaining = (shakeUntil - now) / 1e9;
            double amount = shakeStrength * Math.min(1, remaining / 0.18);
            g.translate((Math.random() - 0.5) * 2 * amount, (Math.random() - 0.5) * 2 * amount);
        }
        drawMap(g, world, now);
        g.setTransform(base);
        drawHud(g, world, now);
        drawToast(g, world);
        drawBanner(g, now);
    }

    private void detectEvents(GameWorld world, long now) {
        for (Explosion explosion : world.getExplosions()) {
            if (knownExplosions.add(explosion)) {
                shakeUntil = now + 180_000_000L;
                shakeStrength = explosion.getBombType() == BombType.PUMPED ? 7 : 4;
            }
        }
        knownExplosions.removeIf(e -> !((Explosion) e).isActive());

        Set<Block> current = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Block block : world.getBlocks()) {
            if (block.isActive() && !(block instanceof IndestructibleBlock)) {
                current.add(block);
            }
        }
        for (Block block : knownBlocks) {
            if (!current.contains(block)) {
                Position p = block.getPosition();
                effects.add(new Effect(spriteForBlock(block, p), centerX(p), centerY(p), now, 0.35, TILE, true));
            }
        }
        knownBlocks.clear();
        knownBlocks.addAll(current);

        Map<Enemy, double[]> seen = new IdentityHashMap<>();
        for (Enemy enemy : world.getEnemies()) {
            if (enemy.isActive()) {
                Motion motion = motions.get(enemy);
                double[] at = motion == null
                        ? new double[] {centerX(enemy.getPosition()), centerY(enemy.getPosition())}
                        : motion.at(now);
                seen.put(enemy, at);
            }
        }
        for (Map.Entry<Enemy, double[]> entry : lastEnemyPositions.entrySet()) {
            if (!seen.containsKey(entry.getKey())) {
                boolean boss = entry.getKey().isBoss();
                double[] at = entry.getValue();
                effects.add(new Effect("explosion_center", at[0], at[1], now, boss ? 0.8 : 0.45,
                        boss ? TILE * 2.2 : TILE * 0.9, false));
                motions.remove(entry.getKey());
                if (boss) {
                    shakeUntil = now + 400_000_000L;
                    shakeStrength = 10;
                }
            }
        }
        lastEnemyPositions.clear();
        lastEnemyPositions.putAll(seen);

        SecuritySystem security = world.getCurrentMap().getSecurity();
        if (security.isActive() && !securityWasActive) {
            banners.add(new Banner("banner_switch_on", 1.3, 420, 190));
        }
        securityWasActive = security.isActive();

        Boss boss = world.getActiveBoss();
        if (boss != null) {
            if (!boss.getName().equals(lastBossName)) {
                banners.add(new Banner("banner_boss_" + boss.getName().toLowerCase(), 2.0, 1000, 400));
                lastBossHealth = boss.getHealth();
                lastBossPhase = boss.getCurrentPhase();
                bossBarFill = 1;
            }
            if (boss.getHealth() < lastBossHealth) {
                bossFlashUntil = now + 300_000_000L;
            }
            if (boss.getCurrentPhase() == 2 && lastBossPhase == 1) {
                banners.add(new Banner("banner_warning", 1.4, 1000, 400));
            }
            lastBossName = boss.getName();
            lastBossHealth = boss.getHealth();
            lastBossPhase = boss.getCurrentPhase();
        }
    }

    private double centerX(Position p) {
        return MAP_X + p.getX() * TILE + TILE / 2.0;
    }

    private double centerY(Position p) {
        return MAP_Y + p.getY() * TILE + TILE / 2.0;
    }

    private double[] visual(Object key, Position p, double duration, long now) {
        double tx = centerX(p);
        double ty = centerY(p);
        Motion motion = motions.get(key);
        if (motion == null) {
            motion = new Motion();
            motion.fromX = tx;
            motion.fromY = ty;
            motion.toX = tx;
            motion.toY = ty;
            motion.start = now;
            motions.put(key, motion);
        } else if (motion.toX != tx || motion.toY != ty) {
            double[] currentPosition = motion.at(now);
            boolean teleport = Math.abs(tx - currentPosition[0]) > TILE * 1.5 || Math.abs(ty - currentPosition[1]) > TILE * 1.5;
            motion.fromX = teleport ? tx : currentPosition[0];
            motion.fromY = teleport ? ty : currentPosition[1];
            motion.toX = tx;
            motion.toY = ty;
            motion.start = now;
            motion.duration = duration;
        }
        return motion.at(now);
    }

    private void drawMap(Graphics2D g, GameWorld world, long now) {
        GameMap map = world.getCurrentMap();
        g.setColor(PANEL_BORDER);
        g.setStroke(new BasicStroke(4));
        g.drawRect(MAP_X - 4, MAP_Y - 4, map.getWidth() * TILE + 8, map.getHeight() * TILE + 8);
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Position p = new Position(x, y);
                String floor = map.isInArena(p) ? "floor_arena" : ((x * 7 + y * 13) % 5 == 0 ? "floor_b" : "floor_a");
                g.drawImage(assets.scaled(floor, TILE, TILE), MAP_X + x * TILE, MAP_Y + y * TILE, null);
            }
        }
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                drawTile(g, world, map.getTile(new Position(x, y)), now);
            }
        }
        for (Block block : world.getBlocks()) {
            if (block.isActive()) {
                Position p = block.getPosition();
                g.drawImage(assets.scaled(spriteForBlock(block, p), TILE, TILE), MAP_X + p.getX() * TILE, MAP_Y + p.getY() * TILE, null);
            }
        }
        double time = now / 1e9;
        for (AbstractPowerUp powerUp : world.getPowerUps()) {
            if (powerUp.isActive()) {
                Position p = powerUp.getPosition();
                double bob = Math.sin(time * 3 + p.getX()) * 4;
                Draw.image(g, assets.fit(powerUpSprite(powerUp), 46, 46), centerX(p), centerY(p) + bob);
            }
        }
        Boss boss = world.getActiveBoss();
        if (boss != null && boss.isWarning()) {
            drawBossWarning(g, boss, now);
        }
        for (Bomb bomb : world.getBombs()) {
            if (bomb.isActive()) {
                drawBomb(g, bomb, now);
            }
        }
        for (Explosion explosion : world.getExplosions()) {
            if (explosion.isActive()) {
                drawExplosion(g, explosion);
            }
        }
        if (boss != null && boss.isAttackActive()) {
            drawBossAttack(g, boss, now);
        }
        for (Enemy enemy : world.getEnemies()) {
            if (enemy.isActive()) {
                drawEnemy(g, enemy, now);
            }
        }
        drawPlayer(g, world.getPlayer(), now);
        drawEffects(g, now);
    }

    private String spriteForBlock(Block block, Position p) {
        if (block instanceof DestructibleBlock) {
            return "block_destructible";
        }
        if (block instanceof IndestructibleBlock) {
            boolean border = p.getX() == 0 || p.getY() == 0 || p.getX() == GameMap.WIDTH - 1 || p.getY() == GameMap.HEIGHT - 1;
            return border ? "block_indestructible_alt" : "block_indestructible";
        }
        return "block_reinforced_locked";
    }

    private String powerUpSprite(AbstractPowerUp powerUp) {
        switch (powerUp.getType()) {
            case BOMB_UP:
                return "powerup_bomb";
            case FIRE_UP:
                return "powerup_fire";
            case SPEED_UP:
                return "powerup_speed";
            case REMOTE_DETONATOR:
                return "powerup_remote";
            default:
                return "powerup_heart";
        }
    }

    private void drawTile(Graphics2D g, GameWorld world, Tile tile, long now) {
        Position p = tile.getPosition();
        double cx = centerX(p);
        double cy = centerY(p);
        if (tile instanceof ExitTile) {
            boolean locked = world.remainingEnemies() > 0;
            if (!locked) {
                float glow = (float) (0.25 + 0.35 * Draw.pulse(now, 1.2));
                g.setColor(new Color(110, 255, 140, (int) (glow * 255)));
                g.fillOval((int) cx - 30, (int) cy - 30, 60, 60);
            }
            Draw.image(g, assets.fit("exit", TILE - 4, TILE - 4), cx, cy, locked ? 0.55f : 1f);
        } else if (tile instanceof SwitchTile) {
            boolean on = world.getCurrentMap().getSecurity().isActive();
            Draw.image(g, assets.fit(on ? "switch_on" : "switch_off", TILE - 10, TILE - 10), cx, cy);
        } else if (tile instanceof GateTile) {
            boolean open = ((GateTile) tile).isOpen();
            g.drawImage(assets.scaled(open ? "gate_open" : "gate_closed", TILE, TILE), MAP_X + p.getX() * TILE, MAP_Y + p.getY() * TILE, null);
        } else if (tile instanceof LaserTrapTile) {
            drawLaser(g, world, (LaserTrapTile) tile, now);
        }
    }

    private void drawLaser(Graphics2D g, GameWorld world, LaserTrapTile laser, long now) {
        Position p = laser.getPosition();
        GameMap map = world.getCurrentMap();
        Position left = new Position(p.getX() - 1, p.getY());
        Position right = new Position(p.getX() + 1, p.getY());
        boolean vertical = map.isInside(left) && map.isInside(right)
                && map.getSymbolAt(left) != '#' && map.getSymbolAt(right) != '#';
        double cx = centerX(p);
        double cy = centerY(p);
        double rotation = vertical ? Math.PI / 2 : 0;
        if (laser.isWarning()) {
            if (Draw.blink(now, 0.25)) {
                BufferedImage warning = assets.fit("laser_warning", TILE, TILE);
                Draw.imageTransformed(g, warning, cx, cy, 1, rotation, 1f);
            }
            drawEmitters(g, cx, cy, vertical);
        } else if (laser.isHazardActive()) {
            float flicker = (float) (0.75 + 0.25 * Draw.pulse(now, 0.15));
            String sprite = vertical ? "laser_active_v" : "laser_active_h";
            Draw.image(g, assets.fit(sprite, TILE, TILE), cx, cy, flicker);
        } else {
            drawEmitters(g, cx, cy, vertical);
        }
    }

    private void drawEmitters(Graphics2D g, double cx, double cy, boolean vertical) {
        BufferedImage a = assets.fit("laser_emitter_a", 18, 24);
        BufferedImage b = assets.fit("laser_emitter_b", 18, 24);
        if (vertical) {
            Draw.imageTransformed(g, a, cx, cy - TILE / 2.0 + 10, 1, Math.PI / 2, 1f);
            Draw.imageTransformed(g, b, cx, cy + TILE / 2.0 - 10, 1, Math.PI / 2, 1f);
        } else {
            Draw.image(g, a, cx - TILE / 2.0 + 10, cy);
            Draw.image(g, b, cx + TILE / 2.0 - 10, cy);
        }
    }

    private void drawBomb(Graphics2D g, Bomb bomb, long now) {
        Position p = bomb.getPosition();
        double[] at = visual(bomb, p, 1.0 / Bomb.SLIDE_SPEED, now);
        String sprite = bomb.getType() == BombType.PUMPED ? "bomb_pumped" : bomb.getType() == BombType.REMOTE ? "bomb_remote" : "bomb_normal";
        double time = now / 1e9;
        double scale;
        boolean danger = false;
        if (bomb.usesFuse()) {
            double total = bomb instanceof PumpedBomb ? PumpedBomb.FUSE : 3.0;
            double progress = 1 - bomb.getFuseTime() / total;
            double speed = 4 + progress * 14;
            scale = 1 + 0.08 * Math.sin(time * speed);
            danger = bomb.getFuseTime() < 1.0 && Draw.blink(now, 0.2);
        } else {
            scale = 1;
            float ring = (float) Draw.pulse(now, 1.0);
            g.setColor(new Color(80, 220, 255, (int) (60 + 120 * ring)));
            g.setStroke(new BasicStroke(2));
            int r = (int) (20 + 6 * ring);
            g.drawOval((int) at[0] - r, (int) at[1] - r, r * 2, r * 2);
        }
        BufferedImage image = assets.fit(sprite, 44, 54);
        if (danger && image != null) {
            image = assets.tinted(sprite, image.getWidth(), image.getHeight(), new Color(255, 60, 60, 140));
        }
        drawShadow(g, at[0], at[1] + 20, 30);
        Draw.imageTransformed(g, image, at[0], at[1], scale, 0, 1f);
    }

    private void drawExplosion(Graphics2D g, Explosion explosion) {
        Position center = explosion.getPosition();
        float alpha = (float) Math.min(1, explosion.getDuration() / Explosion.DURATION * 1.8);
        double scale = 0.9 + 0.2 * (explosion.getDuration() / Explosion.DURATION);
        for (Position p : explosion.getTiles()) {
            String sprite;
            if (p.equals(center)) {
                sprite = "explosion_center";
            } else if (p.getY() == center.getY()) {
                sprite = "explosion_horizontal";
            } else {
                sprite = "explosion_vertical";
            }
            BufferedImage image = sprite.equals("explosion_center")
                    ? assets.fit(sprite, TILE + 6, TILE + 6)
                    : sprite.equals("explosion_horizontal") ? assets.scaled(sprite, TILE + 4, (int) (TILE * 0.55)) : assets.scaled(sprite, (int) (TILE * 0.55), TILE + 4);
            Draw.imageTransformed(g, image, centerX(p), centerY(p), scale, 0, alpha);
        }
    }

    private void drawBossWarning(Graphics2D g, Boss boss, long now) {
        double pulse = Draw.pulse(now, 0.35);
        boolean missile = boss.getAttackPattern() instanceof MissileBarrage;
        double time = now / 1e9;
        for (Position p : boss.getTargetTiles()) {
            int x = MAP_X + p.getX() * TILE;
            int y = MAP_Y + p.getY() * TILE;
            g.setColor(new Color(255, 40, 60, (int) (50 + 80 * pulse)));
            g.fillRect(x + 2, y + 2, TILE - 4, TILE - 4);
            g.setColor(new Color(255, 90, 100, 200));
            g.setStroke(new BasicStroke(2));
            g.drawRect(x + 3, y + 3, TILE - 6, TILE - 6);
            if (missile) {
                Draw.imageTransformed(g, assets.fit("target_reticle", 50, 50), centerX(p), centerY(p),
                        0.85 + 0.2 * pulse, time * 1.5, 1f);
            }
        }
    }

    private void drawBossAttack(Graphics2D g, Boss boss, long now) {
        Set<Position> tiles = boss.getTargetTiles();
        boolean missile = boss.getAttackPattern() instanceof MissileBarrage;
        double pulse = Draw.pulse(now, 0.2);
        for (Position p : tiles) {
            int x = MAP_X + p.getX() * TILE;
            int y = MAP_Y + p.getY() * TILE;
            if (missile) {
                Draw.imageTransformed(g, assets.fit("missile_impact", TILE + 8, TILE + 8), centerX(p), centerY(p),
                        1.0 + 0.1 * pulse, 0, 1f);
                continue;
            }
            g.setColor(new Color(80, 220, 255, (int) (40 + 50 * pulse)));
            g.fillRect(x, y, TILE, TILE);
            boolean horizontal = tiles.contains(new Position(p.getX() - 1, p.getY())) || tiles.contains(new Position(p.getX() + 1, p.getY()));
            boolean vertical = tiles.contains(new Position(p.getX(), p.getY() - 1)) || tiles.contains(new Position(p.getX(), p.getY() + 1));
            if (horizontal || !vertical) {
                Draw.image(g, assets.scaled("beam_horizontal", TILE + 2, (int) (TILE * 0.5)), centerX(p), centerY(p));
            }
            if (vertical) {
                Draw.image(g, assets.scaled("beam_vertical", (int) (TILE * 0.5), TILE + 2), centerX(p), centerY(p));
            }
        }
    }

    private void drawEnemy(Graphics2D g, Enemy enemy, long now) {
        double duration = Math.min(0.6, 1.0 / Math.max(0.1, enemy.getSpeed()));
        double[] at = visual(enemy, enemy.getPosition(), duration, now);
        if (enemy instanceof Boss) {
            drawBoss(g, (Boss) enemy, at, now);
            return;
        }
        String sprite = enemy instanceof ChaseEnemy ? "enemy_chase" : "enemy_normal";
        double hop = Math.abs(Math.sin(now / 1e9 * 6 + System.identityHashCode(enemy))) * 3;
        drawShadow(g, at[0], at[1] + 22, 36);
        Draw.image(g, assets.fit(sprite, TILE - 6, TILE - 6), at[0], at[1] - hop);
        if (enemy instanceof ChaseEnemy && ((ChaseEnemy) enemy).isChasing()) {
            Draw.centeredText(g, "!", assets.pixel(16f), RED, (int) at[0], (int) (at[1] - 30 - hop));
        }
    }

    private void drawBoss(Graphics2D g, Boss boss, double[] at, long now) {
        String sprite = "boss_" + boss.getName().toLowerCase();
        int size = (int) (TILE * 1.3);
        if (boss.isVulnerable()) {
            float glow = (float) Draw.pulse(now, 0.5);
            g.setColor(new Color(80, 220, 255, (int) (70 + 110 * glow)));
            g.fillOval((int) at[0] - 38, (int) at[1] - 30, 76, 66);
        }
        drawShadow(g, at[0], at[1] + 28, 50);
        BufferedImage image = assets.fit(sprite, size, size);
        if (image != null) {
            if (now < bossFlashUntil && Draw.blink(now, 0.1)) {
                image = assets.tinted(sprite, image.getWidth(), image.getHeight(), new Color(255, 255, 255, 200));
            } else if (boss.isWarning() && Draw.blink(now, 0.3)) {
                image = assets.tinted(sprite, image.getWidth(), image.getHeight(), new Color(255, 40, 40, 90));
            }
        }
        double breathe = 1 + 0.03 * Math.sin(now / 1e9 * 3);
        Draw.imageTransformed(g, image, at[0], at[1] - 6, breathe, 0, 1f);
    }

    private void drawPlayer(Graphics2D g, Player player, long now) {
        double[] at = visual(player, player.getPosition(), 1.0 / player.getSpeed(), now);
        String sprite = "player_" + player.getDirection().name().toLowerCase();
        float alpha = player.isInvulnerable() && Draw.blink(now, 0.16) ? 0.3f : 1f;
        Motion motion = motions.get(player);
        boolean moving = motion != null && (now - motion.start) / 1e9 < motion.duration;
        double step = moving ? Math.abs(Math.sin(now / 1e9 * 18)) * 3 : 0;
        drawShadow(g, at[0], at[1] + 24, 34);
        Draw.image(g, assets.fit(sprite, TILE - 6, TILE - 4), at[0], at[1] - 2 - step, alpha);
    }

    private void drawShadow(Graphics2D g, double x, double y, int width) {
        g.setColor(new Color(0, 0, 0, 90));
        g.fillOval((int) (x - width / 2.0), (int) (y - 5), width, 10);
    }

    private void drawEffects(Graphics2D g, long now) {
        Iterator<Effect> iterator = effects.iterator();
        while (iterator.hasNext()) {
            Effect effect = iterator.next();
            double t = (now - effect.start) / 1e9 / effect.duration;
            if (t >= 1) {
                iterator.remove();
                continue;
            }
            int size = (int) effect.size;
            BufferedImage image = effect.shrink ? assets.scaled(effect.sprite, size, size) : assets.fit(effect.sprite, size, size);
            double scale = effect.shrink ? 1 - 0.7 * t : 0.6 + 0.7 * t;
            double rotation = effect.shrink ? t * 0.6 : 0;
            Draw.imageTransformed(g, image, effect.x, effect.y, scale, rotation, (float) (1 - t));
        }
    }

    private void drawHud(Graphics2D g, GameWorld world, long now) {
        BufferedImage bar = assets.get("hud_bar_1280x72");
        if (bar != null) {
            g.drawImage(bar, 0, 0, null);
        }
        Player player = world.getPlayer();
        boolean low = player.getLives() == 1;
        for (int i = 0; i < Player.MAX_LIVES; i++) {
            boolean full = i < player.getLives();
            double scale = full && low ? 1 + 0.15 * Draw.pulse(now, 0.6) : 1;
            Draw.imageTransformed(g, assets.fit(full ? "icon_heart_full" : "icon_heart_empty", 38, 38),
                    40 + i * 42, 36, scale, 0, 1f);
        }
        int seconds = (int) Math.ceil(world.getTimer());
        String time = String.format("%d:%02d", seconds / 60, seconds % 60);
        Color timeColor = seconds <= 30 && Draw.blink(now, 0.5) ? RED : TEXT;
        drawChip(g, 0, "icon_score", String.valueOf(world.getScore()), TEXT);
        drawChip(g, 1, "icon_timer", time, timeColor);
        drawChip(g, 2, "icon_bomb", player.getActiveBombs() + "/" + player.getBombCapacity(), TEXT);
        drawChip(g, 3, "icon_range", String.valueOf(player.getBlastRange()), TEXT);
        drawChip(g, 4, "powerup_speed", "+" + player.getSpeedBonusPercent() + "%", TEXT);
        drawBossBar(g, world, now);
    }

    private void drawChip(Graphics2D g, int index, String icon, String value, Color color) {
        int x = 250 + index * 206;
        int y = 12;
        g.drawImage(assets.scaled("hud_chip_200x48", 196, 48), x, y, null);
        Draw.image(g, assets.fit(icon, 32, 32), x + 26, y + 24);
        Draw.text(g, value, assets.pixel(16f), color, x + 50, y + 33);
    }

    private void drawBossBar(Graphics2D g, GameWorld world, long now) {
        Boss boss = world.getActiveBoss();
        if (boss == null) {
            boolean blink = Draw.blink(now, 0.8);
            Draw.centeredText(g, "SEMUA BOSS KALAH - MENUJU EXIT!", assets.pixel(16f), blink ? GREEN : TEXT, 640, 104);
            return;
        }
        double target = (double) boss.getHealth() / boss.getMaxHealth();
        bossBarFill += (target - bossBarFill) * 0.15;
        g.drawImage(assets.get("bossbar_frame_600x40"), 340, 76, null);
        String fill = boss.getName().equals("Altair") ? "bossbar_fill_cyan_584x24" : "bossbar_fill_red_584x24";
        int width = (int) Math.round(584 * Math.max(0, bossBarFill));
        if (width > 0) {
            g.drawImage(assets.scaled(fill, width, 24), 348, 84, null);
        }
        Color nameColor = boss.getName().equals("Altair") ? CYAN : new Color(255, 140, 90);
        Draw.rightText(g, boss.getName().toUpperCase(), assets.pixel(16f), nameColor, 328, 104);
        String state;
        Color stateColor;
        if (boss.isVulnerable()) {
            state = "RENTAN!";
            stateColor = Draw.blink(now, 0.3) ? CYAN : TEXT;
        } else if (boss.isWarning()) {
            state = "AWAS!";
            stateColor = Draw.blink(now, 0.25) ? RED : YELLOW;
        } else if (boss.isAttackActive()) {
            state = "MENYERANG";
            stateColor = RED;
        } else if (world.isBossWaiting(boss)) {
            state = "MENUNGGU";
            stateColor = MUTED;
        } else {
            state = "FASE " + boss.getCurrentPhase();
            stateColor = MUTED;
        }
        Draw.text(g, state, assets.pixel(16f), stateColor, 952, 104);
        Draw.centeredText(g, boss.getHealth() + " / " + boss.getMaxHealth(), assets.pixel(12f), TEXT, 640, 102);
    }

    private void drawSidePanels(Graphics2D g, GameWorld world, long now) {
        drawPanelBox(g, 12, 130, 196, 580);
        Draw.text(g, "BOMB", assets.pixel(16f), YELLOW, 28, 160);
        Player player = world.getPlayer();
        BombType[] types = BombType.values();
        String[] sprites = {"bomb_normal", "bomb_pumped", "bomb_remote"};
        String[] keys = {"key_1", "key_2", "key_3"};
        for (int i = 0; i < types.length; i++) {
            int x = 24;
            int y = 176 + i * 128;
            boolean selected = player.getSelectedBomb() == types[i];
            boolean locked = types[i] == BombType.REMOTE && !player.isRemoteUnlocked();
            g.setColor(selected ? new Color(30, 50, 66) : new Color(22, 27, 38));
            g.fillRoundRect(x, y, 172, 116, 12, 12);
            g.setStroke(new BasicStroke(selected ? 3 : 1));
            g.setColor(selected ? CYAN : PANEL_BORDER);
            g.drawRoundRect(x, y, 172, 116, 12, 12);
            double scale = selected ? 1 + 0.06 * Draw.pulse(now, 0.8) : 1;
            Draw.imageTransformed(g, assets.fit(sprites[i], 54, 62), x + 46, y + 48, scale, 0, locked ? 0.35f : 1f);
            Draw.image(g, assets.fit(keys[i], 40, 44), x + 132, y + 44, locked ? 0.4f : 1f);
            Draw.text(g, types[i].getDisplayName().toUpperCase(), assets.body(28f), locked ? MUTED : TEXT, x + 14, y + 104);
            if (locked) {
                Draw.rightText(g, "TERKUNCI", assets.body(20f), RED, x + 164, y + 104);
            }
        }
        Draw.text(g, "Q = ledakkan", assets.body(24f), player.isRemoteUnlocked() ? CYAN : MUTED, 28, 584);
        Draw.text(g, "   Remote", assets.body(24f), player.isRemoteUnlocked() ? CYAN : MUTED, 28, 606);

        drawPanelBox(g, 1072, 130, 196, 580);
        Draw.text(g, "MUSUH", assets.pixel(16f), YELLOW, 1088, 160);
        Draw.image(g, assets.fit("enemy_normal", 46, 46), 1112, 200);
        Draw.text(g, "x " + world.remainingEnemies(), assets.pixel(16f), TEXT, 1146, 208);

        Draw.text(g, "SECURITY", assets.pixel(14f), YELLOW, 1088, 262);
        SecuritySystem security = world.getCurrentMap().getSecurity();
        Draw.image(g, assets.fit(security.isActive() ? "switch_on" : "switch_off", 48, 40), 1112, 300);
        if (security.isActive()) {
            Draw.text(g, String.format("%.1fs", security.getRemaining()), assets.pixel(14f),
                    security.isWarning() && Draw.blink(now, 0.25) ? RED : GREEN, 1146, 306);
            int width = (int) (164 * security.getRemaining() / SecuritySystem.DURATION);
            Draw.fill(g, new Color(40, 46, 60), 1088, 330, 164, 10);
            Draw.fill(g, security.isWarning() ? RED : GREEN, 1088, 330, width, 10);
            Draw.text(g, "Gate terbuka", assets.body(22f), TEXT, 1088, 364);
            Draw.text(g, "Laser mati", assets.body(22f), TEXT, 1088, 384);
        } else {
            Draw.text(g, "OFF", assets.pixel(14f), MUTED, 1146, 306);
            Draw.text(g, "Gate tertutup", assets.body(22f), MUTED, 1088, 364);
            Draw.text(g, "Laser aktif", assets.body(22f), MUTED, 1088, 384);
        }

        Draw.text(g, "KONTROL", assets.pixel(14f), YELLOW, 1088, 432);
        int[] keyX = {1092, 1120, 1148, 1176};
        String[] wasd = {"key_w", "key_a", "key_s", "key_d"};
        for (int i = 0; i < wasd.length; i++) {
            Draw.image(g, assets.fit(wasd[i], 26, 29), keyX[i] + 10, 464);
        }
        Draw.text(g, "gerak", assets.body(22f), MUTED, 1208, 472);
        Draw.image(g, assets.fit("key_space", 74, 29), 1126, 504);
        Draw.text(g, "bomb", assets.body(22f), MUTED, 1170, 512);
        Draw.image(g, assets.fit("key_1", 26, 29), 1102, 544);
        Draw.image(g, assets.fit("key_2", 26, 29), 1130, 544);
        Draw.image(g, assets.fit("key_3", 26, 29), 1158, 544);
        Draw.text(g, "pilih", assets.body(22f), MUTED, 1176, 552);
        Draw.image(g, assets.fit("key_q", 26, 29), 1102, 584);
        Draw.text(g, "detonate", assets.body(22f), MUTED, 1122, 592);
        Draw.image(g, assets.fit("key_p", 26, 29), 1102, 624);
        Draw.image(g, assets.fit("key_esc", 44, 29), 1142, 624);
        Draw.text(g, "pause", assets.body(22f), MUTED, 1170, 632);
    }

    private void drawPanelBox(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(PANEL);
        g.fillRoundRect(x, y, w, h, 14, 14);
        g.setColor(PANEL_BORDER);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(x, y, w, h, 14, 14);
        g.setColor(new Color(80, 220, 255, 120));
        g.drawLine(x + 12, y + 2, x + w - 12, y + 2);
    }

    private void drawToast(Graphics2D g, GameWorld world) {
        String message = world.getMessage();
        if (message == null || message.isEmpty()) {
            return;
        }
        g.setFont(assets.body(28f));
        int width = Math.min(800, g.getFontMetrics().stringWidth(message) + 48);
        int x = 640 - width / 2;
        int y = 652;
        g.setColor(new Color(10, 13, 20, 225));
        g.fillRoundRect(x, y, width, 44, 14, 14);
        g.setColor(CYAN);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(x, y, width, 44, 14, 14);
        Draw.centeredText(g, message, assets.body(28f), TEXT, 640, y + 31);
    }

    private void drawBanner(Graphics2D g, long now) {
        Banner banner = banners.peek();
        if (banner == null) {
            return;
        }
        double t = (now - bannerStart) / 1e9;
        if (t < 0) {
            bannerStart = now;
            t = 0;
        }
        if (t >= banner.duration) {
            banners.poll();
            bannerStart = now;
            return;
        }
        BufferedImage image = assets.fit(banner.sprite, banner.maxWidth, 220);
        if (image == null) {
            return;
        }
        double enter = Math.min(1, t / 0.25);
        double exit = Math.min(1, (banner.duration - t) / 0.3);
        float alpha = (float) Math.min(enter, exit);
        double offset = (1 - easeOut(enter)) * -160;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        Draw.image(g, image, 640 + offset, banner.centerY, alpha);
    }

    private double easeOut(double t) {
        return 1 - Math.pow(1 - t, 3);
    }
}
