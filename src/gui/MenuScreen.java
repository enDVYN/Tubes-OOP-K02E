package gui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

class MenuScreen {
    private static final Color TEXT = new Color(230, 236, 245);
    private static final Color MUTED = new Color(150, 160, 180);
    private static final Color YELLOW = new Color(255, 214, 90);
    private static final Color RED = new Color(255, 80, 90);
    private static final Color CYAN = new Color(80, 220, 255);

    private final Assets assets;

    MenuScreen(Assets assets) {
        this.assets = assets;
    }

    void drawBackground(Graphics2D g, long now) {
        Draw.fill(g, new Color(9, 11, 16), 0, 0, 1280, 720);
        int tile = 64;
        double time = now / 1e9;
        int shift = (int) ((time * 18) % tile);
        BufferedImage floorA = assets.scaled("floor_a", tile, tile);
        BufferedImage floorB = assets.scaled("floor_b", tile, tile);
        for (int y = -1; y < 720 / tile + 2; y++) {
            for (int x = -1; x < 1280 / tile + 2; x++) {
                BufferedImage image = (x * 7 + y * 13) % 5 == 0 ? floorB : floorA;
                Draw.image(g, image, x * tile + shift + tile / 2.0, y * tile + shift + tile / 2.0, 0.55f);
            }
        }
        RadialGradientPaint vignette = new RadialGradientPaint(new Point2D.Double(640, 360), 760,
                new float[] {0f, 0.55f, 1f},
                new Color[] {new Color(0, 0, 0, 0), new Color(0, 0, 0, 120), new Color(0, 0, 0, 235)},
                MultipleGradientPaint.CycleMethod.NO_CYCLE);
        g.setPaint(vignette);
        g.fillRect(0, 0, 1280, 720);
    }

    void drawMainMenu(Graphics2D g, List<MenuButton> buttons, int selected, String pressed, long now) {
        drawBackground(g, now);
        double bob = Math.sin(now / 1e9 * 2) * 6;
        Draw.image(g, assets.fit("title_logo_transparent", 640, 358), 640, 205 + bob);
        drawButtons(g, buttons, selected, pressed, now);
        Draw.centeredText(g, "Map E - Black Fortress  |  K02-E", assets.body(26f), MUTED, 640, 690);
    }

    void drawHowToPlay(Graphics2D g, MenuButton back, String pressed, long now) {
        drawBackground(g, now);
        Draw.image(g, assets.fit("banner_how_to_play", 600, 92), 640, 58);
        g.drawImage(assets.scaled("panel_how_to_play_1000x600", 1000, 520), 140, 108, null);

        Draw.text(g, "KONTROL", assets.pixel(18f), YELLOW, 180, 160);
        int y = 200;
        drawKeys(g, new String[] {"key_w", "key_a", "key_s", "key_d"}, 190, y);
        drawKeys(g, new String[] {"key_arrow_up", "key_arrow_left", "key_arrow_down", "key_arrow_right"}, 346, y);
        Draw.text(g, "Bergerak", assets.body(28f), TEXT, 500, y + 8);
        y += 58;
        Draw.image(g, assets.fit("key_space", 110, 44), 245, y);
        Draw.text(g, "Pasang bomb", assets.body(28f), TEXT, 320, y + 8);
        y += 58;
        drawKeys(g, new String[] {"key_1", "key_2", "key_3"}, 190, y);
        Draw.text(g, "Pilih Normal / Pumped / Remote", assets.body(28f), TEXT, 320, y + 8);
        y += 58;
        drawKeys(g, new String[] {"key_q"}, 190, y);
        Draw.text(g, "Ledakkan semua Remote Bomb", assets.body(28f), TEXT, 230, y + 8);
        y += 58;
        drawKeys(g, new String[] {"key_p"}, 190, y);
        Draw.image(g, assets.fit("key_esc", 62, 40), 258, y);
        Draw.text(g, "Pause", assets.body(28f), TEXT, 300, y + 8);

        Draw.text(g, "POWER-UP", assets.pixel(16f), YELLOW, 180, 512);
        String[] icons = {"powerup_bomb", "powerup_fire", "powerup_speed", "powerup_heart", "powerup_remote"};
        String[] names = {"Bomb+", "Range+", "Speed+", "Nyawa+", "Remote"};
        for (int i = 0; i < icons.length; i++) {
            Draw.image(g, assets.fit(icons[i], 44, 44), 206 + i * 86, 554);
            Draw.centeredText(g, names[i], assets.body(22f), MUTED, 206 + i * 86, 600);
        }

        Draw.text(g, "ATURAN", assets.pixel(18f), YELLOW, 680, 160);
        String[] rules = {
            "Kalahkan 5 musuh, Cerberus, lalu Altair.",
            "Setelah itu masuk ke pintu EXIT untuk menang.",
            "Waktu 300 detik, nyawa awal 3.",
            "Injak SWITCH: Gate terbuka dan Laser mati selama 6 detik.",
            "Boss hanya bisa dilukai saat RENTAN, 4 detik setelah ia menyerang.",
            "Kotak merah = area serangan boss berikutnya. Menghindar!",
            "Pumped Bomb: jangkauan +2 dan damage boss 2."
        };
        int ry = 196;
        for (String rule : rules) {
            List<String> lines = Draw.wrap(g, rule, assets.body(26f), 420);
            for (int i = 0; i < lines.size(); i++) {
                Draw.text(g, (i == 0 ? "> " : "  ") + lines.get(i), assets.body(26f), i == 0 ? TEXT : TEXT, 680, ry);
                ry += 26;
            }
            ry += 10;
        }
        back.paint(g, assets, true, "back".equals(pressed), now);
    }

    private void drawKeys(Graphics2D g, String[] keys, int startX, int centerY) {
        for (int i = 0; i < keys.length; i++) {
            Draw.image(g, assets.fit(keys[i], 36, 40), startX + i * 38, centerY);
        }
    }

    void drawPause(Graphics2D g, List<MenuButton> buttons, int selected, String pressed, long now) {
        Draw.fill(g, new Color(0, 0, 0, 170), 0, 0, 1280, 720);
        g.drawImage(assets.get("panel_dialog_640x440"), 320, 140, null);
        Draw.image(g, assets.fit("banner_paused", 420, 100), 640, 210);
        drawButtons(g, buttons, selected, pressed, now);
    }

    void drawResult(Graphics2D g, boolean win, int score, String reason, List<MenuButton> buttons,
                    int selected, String pressed, long now) {
        Draw.fill(g, new Color(0, 0, 0, 170), 0, 0, 1280, 720);
        g.drawImage(assets.get("panel_dialog_640x440"), 320, 140, null);
        double scale = 1 + 0.04 * Draw.pulse(now, 1.2);
        Draw.imageTransformed(g, assets.fit(win ? "banner_you_win" : "banner_game_over", 540, 100), 640, 212, scale, 0, 1f);
        Draw.centeredText(g, "SCORE " + score, assets.pixel(22f), YELLOW, 640, 318);
        Draw.centeredText(g, reason, assets.body(28f), win ? CYAN : RED, 640, 358);
        drawButtons(g, buttons, selected, pressed, now);
    }

    void drawError(Graphics2D g, String message, MenuButton back, String pressed, long now) {
        drawBackground(g, now);
        g.drawImage(assets.get("panel_message_520x300"), 380, 170, null);
        Draw.centeredText(g, "MAP TIDAK VALID", assets.pixel(16f), RED, 640, 222);
        int y = 262;
        for (String line : Draw.wrap(g, message, assets.body(26f), 440)) {
            Draw.centeredText(g, line, assets.body(26f), TEXT, 640, y);
            y += 28;
        }
        back.paint(g, assets, true, "back".equals(pressed), now);
    }

    private void drawButtons(Graphics2D g, List<MenuButton> buttons, int selected, String pressed, long now) {
        for (int i = 0; i < buttons.size(); i++) {
            MenuButton button = buttons.get(i);
            button.paint(g, assets, i == selected, button.getId().equals(pressed), now);
        }
    }
}
