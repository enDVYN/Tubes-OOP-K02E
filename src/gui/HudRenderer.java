import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Top HUD bar, the bomb selector on the left and the mission/boss panel on the right. */
public final class HudRenderer {
    private static final Color TEXT = new Color(0xE6E8EE);
    private static final Color MUTED = new Color(0x8B93A5);
    private static final Color ORANGE = new Color(0xFF8A1F);
    private static final Color CYAN = new Color(0x38D6E8);
    private static final Color RED = new Color(0xE23B3B);
    private static final Color YELLOW = new Color(0xFFD23F);
    private static final Color PANEL = new Color(0x161920);
    private static final Color EDGE = new Color(0x333A48);

    private final Assets assets;
    private double shownScore;
    private double shownBossHp = -1;
    private String shownBossName = "";

    public HudRenderer(Assets assets) {
        this.assets = assets;
    }

    /** Score counts up and the boss bar drains smoothly. */
    public void update(GameSnapshot s, double dt) {
        shownScore += (s.score() - shownScore) * Math.min(1, dt * 6);
        if (Math.abs(s.score() - shownScore) < 1) shownScore = s.score();
        if (s.boss() != null) {
            if (!s.boss().name().equals(shownBossName)) {
                shownBossName = s.boss().name();
                shownBossHp = s.boss().health();
            }
            shownBossHp += (s.boss().health() - shownBossHp) * Math.min(1, dt * 2.5);
        }
    }

    public void render(Graphics2D g, GameSnapshot s, double time) {
        drawTopBar(g, s, time);
        drawLeftPanel(g, s, time);
        drawRightPanel(g, s, time);
    }

    // ------------------------------------------------------------------ top bar

    private void drawTopBar(Graphics2D g, GameSnapshot s, double time) {
        BufferedImage bar = assets.image("ui/panels/hud_bar_1280x72.png");
        if (bar != null) {
            g.drawImage(bar, 0, 0, null);
        } else {
            g.setColor(new Color(0x0C0E14));
            g.fillRect(0, 0, GameCanvas.W, Layout.HUD_H);
            g.setColor(CYAN);
            g.fillRect(0, Layout.HUD_H - 4, GameCanvas.W, 2);
        }
        GameSnapshot.PlayerView p = s.player();
        for (int i = 0; i < Player.MAX_LIVES; i++) {
            boolean full = i < p.lives();
            BufferedImage heart = assets.image(full ? "ui/hud/icon_heart_full.png" : "ui/hud/icon_heart_empty.png");
            int bob = full && i == p.lives() - 1 ? (int) (Math.sin(time * 5) * 2) : 0;
            if (heart != null) g.drawImage(heart, 20 + i * 42, 14 + bob, 40, 40, null);
            else Text.draw(g, full ? "<3" : "--", 40 + i * 42, 44, Fonts.press(16), RED, Text.SHADOW, Text.Align.CENTER);
        }
        chip(g, 248, "ui/hud/icon_bomb.png", p.activeBombs() + "/" + p.bombCapacity());
        chip(g, 412, "ui/hud/icon_range.png", "x" + p.blastRange());
        chip(g, 576, null, "+" + p.speedLevel() * 50 + "%");

        BufferedImage star = assets.image("ui/hud/icon_score.png");
        if (star != null) g.drawImage(star, 770, 14, 40, 40, null);
        Text.draw(g, String.format("%06d", Math.round(shownScore)), 822, 48, Fonts.press(24), YELLOW, Text.SHADOW,
                Text.Align.LEFT);

        int secs = (int) Math.ceil(s.timer());
        boolean urgent = secs <= 30;
        Color tc = urgent && ((int) (time * 4)) % 2 == 0 ? RED : TEXT;
        BufferedImage clock = assets.image("ui/hud/icon_timer.png");
        if (clock != null) g.drawImage(clock, 1110, 14, 40, 40, null);
        Text.draw(g, String.format("%d:%02d", secs / 60, secs % 60), 1160, 48, Fonts.press(24), tc, Text.SHADOW,
                Text.Align.LEFT);
    }

    private void chip(Graphics2D g, int x, String icon, String value) {
        BufferedImage bg = assets.image("ui/panels/hud_chip_200x48.png");
        if (bg != null) {
            g.drawImage(bg, x, 12, 152, 48, null);
        } else {
            g.setColor(new Color(0x1E222B));
            g.fillRoundRect(x, 12, 152, 48, 12, 12);
        }
        BufferedImage img = icon == null ? assets.sprite("powerup_speed", 36) : assets.image(icon);
        if (img != null) g.drawImage(img, x + 8, 18, 36, 36, null);
        Text.draw(g, value, x + 54, 46, Fonts.press(16), TEXT, Text.SHADOW, Text.Align.LEFT);
    }

    // ------------------------------------------------------------------ left panel: bomb selector

    private void panelBackground(Graphics2D g, int x) {
        g.setPaint(new GradientPaint(0, Layout.HUD_H, PANEL, 0, GameCanvas.H, new Color(0x0E1015)));
        g.fillRect(x, Layout.HUD_H, Layout.PANEL_W, GameCanvas.H - Layout.HUD_H);
        g.setColor(EDGE);
        g.drawLine(x == 0 ? Layout.PANEL_W - 1 : x, Layout.HUD_H, x == 0 ? Layout.PANEL_W - 1 : x, GameCanvas.H);
    }

    private void drawLeftPanel(Graphics2D g, GameSnapshot s, double time) {
        panelBackground(g, 0);
        Text.draw(g, "BOMB", 96, 116, Fonts.silkBold(24), ORANGE, Text.SHADOW, Text.Align.CENTER);
        BombType[] types = BombType.values();
        String[] names = {"NORMAL", "PUMPED", "REMOTE"};
        String[] sprites = {"bomb_normal", "bomb_pumped", "bomb_remote"};
        String[] keys = {"ui/keys/key_1.png", "ui/keys/key_2.png", "ui/keys/key_3.png"};
        GameSnapshot.PlayerView p = s.player();
        for (int i = 0; i < 3; i++) {
            int x = 16;
            int y = 140 + i * 150;
            boolean selected = p.selectedBomb() == types[i];
            boolean locked = types[i] == BombType.REMOTE && !p.remoteUnlocked();
            g.setColor(selected ? new Color(255, 138, 31, 40) : new Color(255, 255, 255, 10));
            g.fillRoundRect(x, y, 160, 132, 14, 14);
            if (selected) {
                float pulse = (float) (0.6 + 0.4 * Math.sin(time * 6));
                g.setStroke(new BasicStroke(3));
                g.setColor(new Color(1f, 0.54f, 0.12f, pulse));
                g.drawRoundRect(x, y, 160, 132, 14, 14);
                g.setStroke(new BasicStroke(1));
            } else {
                g.setColor(EDGE);
                g.drawRoundRect(x, y, 160, 132, 14, 14);
            }
            BufferedImage key = assets.image(keys[i]);
            if (key != null) g.drawImage(key, x + 8, y + 8, 34, 38, null);
            else Text.draw(g, String.valueOf(i + 1), x + 24, y + 34, Fonts.press(16), TEXT, Text.SHADOW, Text.Align.CENTER);
            BufferedImage bomb = assets.sprite(sprites[i], 64);
            if (locked) bomb = grey(bomb);
            double bounce = selected ? Math.sin(time * 5) * 3 : 0;
            g.drawImage(bomb, x + 48, (int) (y + 16 + bounce), null);
            Text.draw(g, locked ? "LOCKED" : names[i], x + 80, y + 116, Fonts.silkBold(16),
                    locked ? MUTED : selected ? YELLOW : TEXT, Text.SHADOW, Text.Align.CENTER);
        }
        Text.draw(g, "SPACE: PLACE", 96, 612, Fonts.silk(16), MUTED, Text.PLAIN, Text.Align.CENTER);
        Text.draw(g, "E: DETONATE", 96, 636, Fonts.silk(16), MUTED, Text.PLAIN, Text.Align.CENTER);
        Text.draw(g, "P: PAUSE", 96, 660, Fonts.silk(16), MUTED, Text.PLAIN, Text.Align.CENTER);
    }

    private final java.util.Map<BufferedImage, BufferedImage> greyCache = new java.util.HashMap<>();

    private BufferedImage grey(BufferedImage src) {
        return greyCache.computeIfAbsent(src, s -> {
            BufferedImage out = Assets.blank(s.getWidth(), s.getHeight());
            for (int y = 0; y < s.getHeight(); y++) {
                for (int x = 0; x < s.getWidth(); x++) {
                    int argb = s.getRGB(x, y);
                    int a = argb >>> 24;
                    int l = (((argb >> 16) & 255) + ((argb >> 8) & 255) + (argb & 255)) / 3 / 2;
                    out.setRGB(x, y, (a / 2) << 24 | l << 16 | l << 8 | l);
                }
            }
            return out;
        });
    }

    // ------------------------------------------------------------------ right panel: mission, switch, boss

    private void drawRightPanel(Graphics2D g, GameSnapshot s, double time) {
        int x0 = Layout.RIGHT_X;
        int cx = x0 + Layout.PANEL_W / 2;
        panelBackground(g, x0);
        Text.draw(g, "MISSION", cx, 116, Fonts.silkBold(24), ORANGE, Text.SHADOW, Text.Align.CENTER);
        boolean bossesDone = s.boss() == null && s.bossesDefeated() >= 2;
        boolean allDown = s.normalEnemiesLeft() == 0 && bossesDone;
        Text.draw(g, allDown ? "REACH THE EXIT!" : "DEFEAT ALL", cx, 146, Fonts.vt(24),
                allDown ? new Color(0x3DD16F) : TEXT, Text.PLAIN, Text.Align.CENTER);
        if (!allDown) Text.draw(g, "THEN REACH EXIT", cx, 168, Fonts.vt(24), TEXT, Text.PLAIN, Text.Align.CENTER);

        g.drawImage(assets.sprite("enemy_normal", 44), x0 + 22, 186, null);
        Text.draw(g, "x " + s.normalEnemiesLeft(), x0 + 76, 218, Fonts.press(16),
                s.normalEnemiesLeft() == 0 ? new Color(0x3DD16F) : TEXT, Text.SHADOW, Text.Align.LEFT);

        drawSwitchRing(g, s, cx, 300, time);
        drawBossBox(g, s, x0, time);
    }

    private void drawSwitchRing(Graphics2D g, GameSnapshot s, int cx, int cy, double time) {
        Text.draw(g, "SWITCH", cx, cy - 46, Fonts.silkBold(16), CYAN, Text.SHADOW, Text.Align.CENTER);
        int r = 30;
        g.setStroke(new BasicStroke(7));
        g.setColor(new Color(0x2A2F3A));
        g.drawOval(cx - r, cy - r + 6, r * 2, r * 2);
        if (s.securityRunning()) {
            double frac = s.securityRemaining() / SecuritySystem.DURATION;
            boolean warn = s.securityWarning();
            g.setColor(warn && ((int) (time * 8)) % 2 == 0 ? YELLOW : CYAN);
            g.drawArc(cx - r, cy - r + 6, r * 2, r * 2, 90, (int) Math.round(360 * frac));
            g.setStroke(new BasicStroke(1));
            Text.draw(g, String.format("%.1f", s.securityRemaining()), cx, cy + 14, Fonts.press(16),
                    warn ? YELLOW : TEXT, Text.SHADOW, Text.Align.CENTER);
            Text.draw(g, warn ? "LASER SOON!" : "GATES OPEN", cx, cy + 62, Fonts.silk(16), warn ? YELLOW : CYAN,
                    Text.SHADOW, Text.Align.CENTER);
        } else {
            g.setStroke(new BasicStroke(1));
            Text.draw(g, "OFF", cx, cy + 14, Fonts.press(16), MUTED, Text.SHADOW, Text.Align.CENTER);
            Text.draw(g, "LASER ON", cx, cy + 62, Fonts.silk(16), RED, Text.SHADOW, Text.Align.CENTER);
        }
    }

    private void drawBossBox(Graphics2D g, GameSnapshot s, int x0, double time) {
        int cx = x0 + Layout.PANEL_W / 2;
        int y = 420;
        Text.draw(g, "BOSS", cx, y, Fonts.silkBold(16), RED, Text.SHADOW, Text.Align.CENTER);
        GameSnapshot.BossView b = s.boss();
        if (b == null) {
            String text = s.bossesDefeated() >= 2 ? "ALL DEFEATED" : "-";
            Text.draw(g, text, cx, y + 40, Fonts.silk(16), new Color(0x3DD16F), Text.SHADOW, Text.Align.CENTER);
            return;
        }
        String sprite = b.name().equalsIgnoreCase("Altair") ? "boss_altair" : "boss_cerberus";
        g.drawImage(assets.sprite(sprite, 80), cx - 40, y + 8, null);
        Text.draw(g, b.name().toUpperCase(), cx, y + 108, Fonts.press(16), TEXT, Text.SHADOW, Text.Align.CENTER);
        Text.draw(g, "PHASE " + b.phase(), cx, y + 130, Fonts.silk(16), MUTED, Text.PLAIN, Text.Align.CENTER);

        int bw = 168;
        int bx = x0 + 12;
        int by = y + 142;
        BufferedImage frame = assets.scaled("ui/hud/bossbar_frame_600x40.png", bw, 14);
        BufferedImage fill = assets.scaled("ui/hud/bossbar_fill_red_584x24.png", bw - 6, 8);
        double frac = b.health() / (double) b.maxHealth();
        double chip = Math.max(frac, shownBossHp / b.maxHealth());
        g.setColor(new Color(0x10121A));
        g.fillRect(bx, by, bw, 14);
        g.setColor(new Color(255, 240, 200));
        g.fillRect(bx + 3, by + 3, (int) ((bw - 6) * chip), 8);
        int fw = (int) ((bw - 6) * frac);
        if (fill != null && fw > 0) g.drawImage(fill.getSubimage(0, 0, fw, 8), bx + 3, by + 3, null);
        else if (fw > 0) {
            g.setColor(RED);
            g.fillRect(bx + 3, by + 3, fw, 8);
        }
        if (frame != null) g.drawImage(frame, bx, by, null);
        Text.draw(g, "HP " + b.health() + "/" + b.maxHealth(), cx, by + 34, Fonts.silk(16), TEXT, Text.PLAIN,
                Text.Align.CENTER);
        if (b.vulnerable()) {
            if (((int) (time * 6)) % 2 == 0) {
                Text.draw(g, "VULNERABLE!", cx, by + 60, Fonts.silkBold(16), YELLOW, Text.OUTLINE, Text.Align.CENTER);
            }
        } else {
            String state = switch (b.state()) {
                case READY -> "WAITING";
                case WARNING -> "CHARGING";
                case ATTACKING -> "ATTACKING";
                case COOLDOWN -> "COOLDOWN";
            };
            Text.draw(g, state, cx, by + 60, Fonts.silk(16), MUTED, Text.PLAIN, Text.Align.CENTER);
        }
    }
}
