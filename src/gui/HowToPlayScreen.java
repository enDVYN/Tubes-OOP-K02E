import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.List;

/** How to Play: three pages (controls, legend, goal and tips). Left/right changes page. */
public final class HowToPlayScreen implements Screen {
    private static final String[] TITLES = {"CONTROLS", "LEGEND", "GOAL & TIPS"};
    private static final Color TEXT = new Color(0xE6E8EE);
    private static final Color MUTED = new Color(0x8B93A5);
    private static final Color ORANGE = new Color(0xFF8A1F);
    private static final Color CYAN = new Color(0x38D6E8);
    private static final int PX = 140;
    private static final int PY = 88;

    private final GuiContext ctx;
    private final MenuList back;
    private int page;
    private double time;
    private double pageTime;

    public HowToPlayScreen(GuiContext ctx) {
        this.ctx = ctx;
        back = new MenuList(List.of(new UiButton("back", "BACK", 460, 640, ctx::toTitle)));
    }

    @Override
    public void update(double dt) {
        time += dt;
        pageTime += dt;
    }

    private void turn(int delta) {
        page = (page + delta + TITLES.length) % TITLES.length;
        pageTime = 0;
        ctx.sfx().play(Sfx.Sound.SELECT);
    }

    @Override
    public void render(Graphics2D g) {
        for (int y = 0; y < GameCanvas.H; y += 64) {
            for (int x = 0; x < GameCanvas.W; x += 64) {
                g.setColor(((x + y) / 64) % 2 == 0 ? new Color(0x14161C) : new Color(0x181B22));
                g.fillRect(x, y, 64, 64);
            }
        }
        BufferedImage panel = ctx.assets().image("ui/panels/panel_how_to_play_1000x600.png");
        if (panel != null) g.drawImage(panel, PX, PY, 1000, 540, null);
        else {
            g.setColor(new Color(0x10131A));
            g.fillRoundRect(PX, PY, 1000, 540, 20, 20);
        }
        BufferedImage banner = ctx.assets().image("ui/banners/banner_how_to_play.png");
        if (banner != null) g.drawImage(banner, 640 - 260, 8 + (int) (Math.sin(time * 2) * 2), 520, 79, null);
        else Text.draw(g, "HOW TO PLAY", 640, 60, Fonts.press(32), ORANGE, Text.SHADOW, Text.Align.CENTER);

        Text.draw(g, TITLES[page], 640, PY + 50, Fonts.press(24), ORANGE, Text.SHADOW, Text.Align.CENTER);
        double slide = (1 - Easing.outCubic(Math.min(1, pageTime / 0.25))) * 40;
        g.translate(slide, 0);
        switch (page) {
            case 0 -> controls(g);
            case 1 -> legend(g);
            default -> goal(g);
        }
        g.translate(-slide, 0);

        for (int i = 0; i < TITLES.length; i++) {
            g.setColor(i == page ? ORANGE : new Color(0x4C566A));
            g.fillRoundRect(640 - 36 + i * 28, PY + 512, i == page ? 20 : 12, 10, 6, 6);
        }
        int bob = (int) (Math.sin(time * 5) * 4);
        Text.draw(g, "<", PX + 26 - bob, PY + 290, Fonts.press(32), CYAN, Text.SHADOW, Text.Align.CENTER);
        Text.draw(g, ">", PX + 974 + bob, PY + 290, Fonts.press(32), CYAN, Text.SHADOW, Text.Align.CENTER);
        back.render(g, ctx.assets(), time);
    }

    private void key(Graphics2D g, String name, String label, int x, int y, int w) {
        BufferedImage img = name == null ? null : ctx.assets().image("ui/keys/" + name + ".png");
        if (img != null) {
            g.drawImage(img, x, y, w, 50, null);
        } else {
            g.setColor(new Color(0x3B4252));
            g.fillRoundRect(x, y, w, 50, 10, 10);
            g.setColor(new Color(0x6B7385));
            g.drawRoundRect(x, y, w, 50, 10, 10);
            Text.draw(g, label, x + w / 2.0, y + 33, Fonts.silkBold(16), TEXT, Text.PLAIN, Text.Align.CENTER);
        }
    }

    private void controls(Graphics2D g) {
        int x = PX + 90;
        int y = PY + 82;
        key(g, "key_w", "W", x + 50, y, 46);
        key(g, "key_a", "A", x, y + 54, 46);
        key(g, "key_s", "S", x + 50, y + 54, 46);
        key(g, "key_d", "D", x + 100, y + 54, 46);
        Text.draw(g, "OR", x + 175, y + 90, Fonts.silk(16), MUTED, Text.PLAIN, Text.Align.CENTER);
        key(g, "key_arrow_up", "^", x + 250, y, 46);
        key(g, "key_arrow_left", "<", x + 200, y + 54, 46);
        key(g, "key_arrow_down", "v", x + 250, y + 54, 46);
        key(g, "key_arrow_right", ">", x + 300, y + 54, 46);
        line(g, "MOVE - hold to keep walking", x + 380, y + 72);

        int r = y + 132;
        key(g, "key_space", "SPACE", x, r, 150);
        line(g, "PLACE THE SELECTED BOMB", x + 380, r + 34);
        key(g, "key_1", "1", x, r + 64, 46);
        key(g, "key_2", "2", x + 52, r + 64, 46);
        key(g, "key_3", "3", x + 104, r + 64, 46);
        line(g, "SELECT NORMAL / PUMPED / REMOTE", x + 380, r + 98);
        key(g, "key_e", "E", x, r + 128, 46);
        line(g, "DETONATE ALL REMOTE BOMBS", x + 380, r + 162);
        key(g, "key_p", "P", x, r + 192, 46);
        key(g, "key_esc", "ESC", x + 54, r + 192, 80);
        line(g, "PAUSE / RESUME", x + 380, r + 226);
        key(g, "key_enter", "ENTER", x, r + 256, 130);
        key(g, null, "M", x + 140, r + 256, 46);
        key(g, null, "F12", x + 194, r + 256, 60);
        line(g, "MENU CONFIRM / MUTE / SCREENSHOT", x + 380, r + 290);
    }

    private void line(Graphics2D g, String s, int x, int y) {
        Text.draw(g, s, x, y, Fonts.vt(32), TEXT, Text.PLAIN, Text.Align.LEFT);
    }

    private void legend(Graphics2D g) {
        String[][] left = {
            {"bomb_normal", "NORMAL BOMB", "3 s fuse, range = Fire"},
            {"bomb_pumped", "PUMPED BOMB", "4.5 s, range +2, 2 boss dmg"},
            {"bomb_remote", "REMOTE BOMB", "explodes when you press E"},
            {"powerup_bomb", "BOMB UP", "+1 bomb at once (max 3)"},
            {"powerup_fire", "FIRE UP", "+1 range (max 5)"},
            {"powerup_speed", "SPEED UP", "+50% speed (max +100%)"},
            {"powerup_heart", "HEART", "+1 life (max 5)"},
        };
        String[][] right = {
            {"powerup_remote", "REMOTE DETONATOR", "unlocks Remote Bomb"},
            {"switch_off", "SWITCH", "gates open, lasers off 6 s"},
            {"gate_closed", "GATE", "closes again when empty"},
            {"laser_active_h", "LASER TRAP", "red = hurts, blinks at 5 s"},
            {"block_destructible", "CRATE", "breaks, 30% power-up"},
            {"enemy_chase", "ENEMY", "patrols; red one chases you"},
            {"boss_cerberus", "BOSS", "Cerberus, then Altair (4 HP)"},
        };
        column(g, left, PX + 70);
        column(g, right, PX + 530);
    }

    private void column(Graphics2D g, String[][] rows, int x) {
        int y = PY + 78;
        for (String[] r : rows) {
            g.drawImage(ctx.assets().sprite(r[0], 48), x, y, null);
            Text.draw(g, r[1], x + 62, y + 20, Fonts.silkBold(16), ORANGE, Text.PLAIN, Text.Align.LEFT);
            Text.draw(g, r[2], x + 62, y + 44, Fonts.vt(24), TEXT, Text.PLAIN, Text.Align.LEFT);
            y += 58;
        }
    }

    private void goal(Graphics2D g) {
        String[] lines = {
            "GOAL",
            "Defeat all 5 Normal Enemies, then Cerberus and Altair,",
            "and walk onto the EXIT before the 300 s timer ends.",
            "",
            "TIPS",
            "- Step on a SWITCH: every gate opens and lasers stop for 6 s.",
            "  From second 5 the lasers blink. A gate waits until it is empty.",
            "- The boss attacks when you enter its arena (bottom right).",
            "  Red tiles with a target = danger in 1 s. Step away!",
            "- Hurt the boss only while it says VULNERABLE (4 s after an attack).",
            "  Pumped Bomb deals 2 damage, Normal and Remote deal 1.",
            "- Score: enemy 100, each boss 250, plus lives x100 and time x10 on WIN."
        };
        int y = PY + 96;
        for (String s : lines) {
            boolean head = s.equals("GOAL") || s.equals("TIPS");
            Text.draw(g, s, PX + 80, y, head ? Fonts.silkBold(24) : Fonts.vt(32), head ? CYAN : TEXT, Text.PLAIN,
                    Text.Align.LEFT);
            y += head ? 36 : 32;
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_ESCAPE -> ctx.toTitle();
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> turn(-1);
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> turn(1);
            default -> back.keyPressed(e);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) { back.keyReleased(e); }

    @Override
    public void mouseMoved(int x, int y) { back.mouseMoved(x, y); }

    @Override
    public void mousePressed(int x, int y) {
        if (y > PY + 240 && y < PY + 330) {
            if (x < PX + 60) {
                turn(-1);
                return;
            }
            if (x > PX + 940) {
                turn(1);
                return;
            }
        }
        back.mousePressed(x, y);
    }

    @Override
    public void mouseReleased(int x, int y) { back.mouseReleased(x, y); }
}
