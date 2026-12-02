
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Menggambar semua sprite Map E (Black Fortress) dengan kode (Graphics2D).
 * Nama sprite SAMA dengan nama file PNG, sehingga SpriteLoader dapat memakai
 * kelas ini sebagai fallback ketika file PNG tidak ditemukan.
 *
 * Semua gambar digambar pada kanvas virtual 48x48 lalu diskalakan ke ukuran tile.
 * Seluruh bentuk adalah desain orisinal berupa bentuk geometris.
 */
public final class FallbackSprites {

    /** Ukuran kanvas virtual tempat semua koordinat di bawah ditulis. */
    private static final int V = 48;

    /** Daftar nama sprite yang didukung (sama dengan nama file PNG). */
    public static final List<String> NAMES = List.of(
            "player_down", "player_up", "player_left", "player_right",
            "enemy_normal", "enemy_chase",
            "bomb_normal", "bomb_pumped", "bomb_remote",
            "explosion_center", "explosion_horizontal", "explosion_vertical",
            "block_indestructible", "block_indestructible_alt",
            "block_destructible", "block_reinforced_locked",
            "gate_closed", "gate_open",
            "switch_off", "switch_on",
            "laser_emitter_a", "laser_emitter_b",
            "laser_warning", "laser_active_h", "laser_active_v",
            "powerup_bomb", "powerup_fire", "powerup_speed",
            "powerup_remote", "powerup_heart", "exit",
            "boss_cerberus", "boss_altair",
            "target_reticle", "missile_impact",
            "beam_horizontal", "beam_vertical");

    private static final Color STEEL_DARK = new Color(0x2E3440);
    private static final Color STEEL = new Color(0x3B4252);
    private static final Color STEEL_LIGHT = new Color(0x4C566A);
    private static final Color CYAN = new Color(0x38D6E8);
    private static final Color ORANGE = new Color(0xFF8A1F);
    private static final Color YELLOW = new Color(0xFFD23F);
    private static final Color RED = new Color(0xE23B3B);
    private static final Color GREEN = new Color(0x3DD16F);

    private FallbackSprites() {
    }

    /** Membuat semua sprite sekaligus (key = nama sprite). */
    public static Map<String, BufferedImage> createAll(int size) {
        Map<String, BufferedImage> result = new LinkedHashMap<>();
        for (String name : NAMES) {
            result.put(name, create(name, size));
        }
        return result;
    }

    /**
     * Membuat satu sprite.
     *
     * @throws IllegalArgumentException jika nama tidak dikenal atau size tidak valid
     */
    public static BufferedImage create(String name, int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("size harus > 0: " + size);
        }
        if (!NAMES.contains(name)) {
            throw new IllegalArgumentException("Sprite tidak dikenal: " + name);
        }
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.scale(size / (double) V, size / (double) V);
            draw(name, g);
        } finally {
            g.dispose();
        }
        return img;
    }

    // ------------------------------------------------------------------ dispatcher

    private static void draw(String name, Graphics2D g) {
        switch (name) {
            case "player_down", "player_up", "player_left", "player_right" ->
                    player(g, name.substring("player_".length()));
            case "enemy_normal" -> enemy(g, false);
            case "enemy_chase" -> enemy(g, true);
            case "bomb_normal" -> bomb(g, 0);
            case "bomb_pumped" -> bomb(g, 1);
            case "bomb_remote" -> bomb(g, 2);
            case "explosion_center" -> explosionCenter(g);
            case "explosion_horizontal" -> explosionArm(g);
            case "explosion_vertical" -> rotated(g, () -> explosionArm(g));
            case "block_indestructible" -> blockSteel(g, false);
            case "block_indestructible_alt" -> blockSteel(g, true);
            case "block_destructible" -> blockCrate(g);
            case "block_reinforced_locked" -> blockLocked(g);
            case "gate_closed" -> gate(g, true);
            case "gate_open" -> gate(g, false);
            case "switch_off" -> floorSwitch(g, false);
            case "switch_on" -> floorSwitch(g, true);
            case "laser_emitter_a" -> emitter(g, 6, false);
            case "laser_emitter_b" -> emitter(g, 26, false);
            case "laser_warning" -> laser(g, true);
            case "laser_active_h" -> laser(g, false);
            case "laser_active_v" -> rotated(g, () -> laser(g, false));
            case "powerup_bomb" -> powerBomb(g);
            case "powerup_fire" -> powerFire(g);
            case "powerup_speed" -> powerSpeed(g);
            case "powerup_remote" -> powerRemote(g);
            case "powerup_heart" -> powerHeart(g);
            case "exit" -> exitDoor(g);
            case "boss_cerberus" -> bossCerberus(g);
            case "boss_altair" -> bossAltair(g);
            case "target_reticle" -> reticle(g);
            case "missile_impact" -> missileImpact(g);
            case "beam_horizontal" -> beam(g);
            case "beam_vertical" -> rotated(g, () -> beam(g));
            default -> throw new IllegalStateException("Belum ada gambar untuk: " + name);
        }
    }

    /** Menjalankan gambar dengan rotasi 90 derajat di sekitar pusat kanvas. */
    private static void rotated(Graphics2D g, Runnable body) {
        var saved = g.getTransform();
        g.rotate(Math.PI / 2, V / 2.0, V / 2.0);
        body.run();
        g.setTransform(saved);
    }

    // ------------------------------------------------------------------ karakter

    private static void player(Graphics2D g, String dir) {
        shadow(g, 12, 40, 24, 6);
        // kaki
        g.setColor(new Color(0x2A2F3A));
        g.fillRoundRect(17, 37, 6, 7, 3, 3);
        g.fillRoundRect(25, 37, 6, 7, 3, 3);
        // badan
        g.setColor(new Color(0x2A9D8F));
        g.fillRoundRect(15, 25, 18, 15, 7, 7);
        if (dir.equals("up")) {
            g.setColor(new Color(0x7A4E2D)); // ransel
            g.fillRoundRect(18, 27, 12, 10, 4, 4);
        }
        // kepala
        g.setColor(new Color(0xF2C9A0));
        g.fillOval(11, 8, 26, 24);
        // topi
        g.setColor(new Color(0x2B4C9B));
        if (dir.equals("up")) {
            g.fillOval(10, 5, 28, 24);
            g.setColor(new Color(0x203A78));
            g.fillRoundRect(21, 6, 6, 3, 2, 2);
        } else {
            g.fill(new Arc2D.Double(10, 5, 28, 24, 0, 180, Arc2D.PIE));
            g.setColor(new Color(0x203A78));
            switch (dir) {
                case "down" -> g.fillRoundRect(11, 15, 26, 5, 4, 4);
                case "left" -> g.fillRoundRect(2, 15, 22, 5, 4, 4);
                default -> g.fillRoundRect(24, 15, 22, 5, 4, 4);
            }
        }
        // mata
        g.setColor(new Color(0x1B1B24));
        switch (dir) {
            case "down" -> {
                g.fillOval(17, 22, 4, 5);
                g.fillOval(27, 22, 4, 5);
            }
            case "left" -> {
                g.fillOval(14, 22, 4, 5);
                g.fillOval(22, 22, 4, 5);
            }
            case "right" -> {
                g.fillOval(22, 22, 4, 5);
                g.fillOval(30, 22, 4, 5);
            }
            default -> { }
        }
    }

    private static void enemy(Graphics2D g, boolean chase) {
        Color body = chase ? new Color(0xB23A48) : new Color(0x7B8794);
        Color dark = chase ? new Color(0x6E1F2B) : new Color(0x4B5563);
        shadow(g, 10, 40, 28, 5);
        // antena
        g.setColor(dark);
        g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(16, 14, 12, 6);
        g.drawLine(32, 14, 36, 6);
        g.fillOval(9, 3, 6, 6);
        g.fillOval(33, 3, 6, 6);
        // badan
        g.setColor(body);
        g.fillRoundRect(7, 13, 34, 24, 16, 16);
        g.setColor(dark);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(7, 13, 34, 24, 16, 16);
        // kaki
        g.fillRoundRect(12, 35, 8, 7, 3, 3);
        g.fillRoundRect(28, 35, 8, 7, 3, 3);
        // visor
        g.setColor(new Color(0x14181F));
        g.fillRoundRect(13, 19, 22, 11, 8, 8);
        g.setColor(chase ? new Color(0xFF4D4D) : CYAN);
        g.fillOval(17, 22, 5, 5);
        g.fillOval(26, 22, 5, 5);
        if (chase) { // alis marah
            g.setColor(new Color(0xFFD0D0));
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(15, 19, 22, 22);
            g.drawLine(33, 19, 26, 22);
        }
    }

    // ------------------------------------------------------------------ bom & ledakan

    private static void bomb(Graphics2D g, int type) {
        shadow(g, 9, 41, 30, 5);
        Color body = switch (type) {
            case 1 -> new Color(0x3A3F4B);
            case 2 -> new Color(0x34475F);
            default -> new Color(0x1B1B24);
        };
        g.setColor(body);
        g.fillOval(8, 14, 32, 30);
        g.setColor(new Color(255, 255, 255, 70));
        g.fillOval(14, 19, 9, 6);
        if (type == 1) { // pumped: pita oranye dan retakan
            g.setColor(ORANGE);
            g.fillRoundRect(13, 27, 22, 8, 4, 4);
            g.setColor(YELLOW);
            g.fillRoundRect(19, 29, 10, 4, 2, 2);
        }
        if (type == 2) { // remote: cincin cyan + antena
            g.setColor(CYAN);
            g.setStroke(new BasicStroke(2.5f));
            g.drawOval(15, 22, 18, 18);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(24, 14, 24, 6);
            g.fillOval(21, 2, 6, 6);
        } else { // sumbu + percikan
            g.setColor(new Color(0x8B5E3C));
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D fuse = new Path2D.Double();
            fuse.moveTo(24, 15);
            fuse.curveTo(24, 9, 30, 9, 31, 5);
            g.draw(fuse);
            g.setColor(ORANGE);
            g.fillOval(28, 1, 7, 7);
            g.setColor(YELLOW);
            g.fillOval(30, 3, 3, 3);
        }
    }

    private static void explosionCenter(Graphics2D g) {
        g.setColor(ORANGE);
        g.fill(star(24, 24, 23, 13, 12));
        g.setColor(YELLOW);
        g.fill(star(24, 24, 16, 9, 12));
        g.setColor(new Color(0xFFF6D6));
        g.fillOval(15, 15, 18, 18);
    }

    private static void explosionArm(Graphics2D g) {
        g.setColor(ORANGE);
        g.fillRoundRect(0, 11, 48, 26, 22, 22);
        g.setColor(YELLOW);
        g.fillRoundRect(0, 16, 48, 16, 16, 16);
        g.setColor(new Color(0xFFF6D6));
        g.fillRoundRect(0, 21, 48, 6, 6, 6);
    }

    private static Polygon star(int cx, int cy, int outer, int inner, int points) {
        Polygon p = new Polygon();
        for (int i = 0; i < points * 2; i++) {
            double r = (i % 2 == 0) ? outer : inner;
            double a = Math.PI * i / points;
            p.addPoint((int) Math.round(cx + r * Math.cos(a)), (int) Math.round(cy + r * Math.sin(a)));
        }
        return p;
    }

    // ------------------------------------------------------------------ blok, gate, switch

    private static void blockSteel(Graphics2D g, boolean cross) {
        g.setColor(STEEL);
        g.fillRoundRect(1, 1, 46, 46, 8, 8);
        g.setColor(STEEL_DARK);
        g.fillRoundRect(6, 6, 36, 36, 5, 5);
        if (cross) {
            g.setColor(STEEL_LIGHT);
            g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(11, 11, 37, 37);
            g.drawLine(37, 11, 11, 37);
        } else {
            g.setColor(STEEL_LIGHT);
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(10, 10, 28, 28, 3, 3);
        }
        g.setColor(CYAN);
        for (int x : new int[] {4, 42}) {
            for (int y : new int[] {4, 42}) {
                g.fillOval(x - 1, y - 1, 4, 4);
            }
        }
    }

    private static void blockCrate(Graphics2D g) {
        g.setColor(new Color(0x9C5A2A));
        g.fillRoundRect(2, 2, 44, 44, 5, 5);
        g.setColor(new Color(0x6E3E1B));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(2, 2, 44, 44, 5, 5);
        g.drawLine(2, 16, 46, 16);
        // pita hazard kuning-hitam
        Shape oldClip = g.getClip();
        g.setClip(7, 24, 34, 14);
        g.setColor(new Color(0x1B1B24));
        g.fillRect(7, 24, 34, 14);
        g.setColor(YELLOW);
        g.setStroke(new BasicStroke(5f));
        for (int x = -10; x < 60; x += 12) {
            g.drawLine(x, 40, x + 16, 22);
        }
        g.setClip(oldClip);
        g.setColor(new Color(0x6E3E1B));
        g.setStroke(new BasicStroke(2f));
        g.drawRect(7, 24, 34, 14);
    }

    private static void blockLocked(Graphics2D g) {
        g.setColor(STEEL);
        g.fillRoundRect(1, 1, 46, 46, 8, 8);
        g.setColor(new Color(0x1E222B));
        g.fillRoundRect(7, 7, 34, 34, 6, 6);
        g.setColor(new Color(0xB8BEC9));
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(18, 12, 12, 16, 0, 180, Arc2D.OPEN));
        g.setColor(RED);
        g.fillRoundRect(16, 22, 16, 14, 3, 3);
        g.setColor(new Color(0x5B1414));
        g.fillOval(22, 26, 4, 4);
    }

    private static void gate(Graphics2D g, boolean closed) {
        g.setColor(STEEL_DARK);
        g.fillRoundRect(1, 1, 46, 8, 4, 4);
        g.fillRoundRect(1, 1, 8, 46, 4, 4);
        g.fillRoundRect(39, 1, 8, 46, 4, 4);
        g.setColor(closed ? RED : CYAN);
        g.fillRect(3, 12, 3, 24);
        g.fillRect(42, 12, 3, 24);
        g.fillRect(14, 3, 20, 3);
        if (closed) {
            g.setColor(new Color(0x1B1E26));
            g.fillRect(9, 9, 30, 38);
            g.setColor(new Color(0x9AA3B2));
            for (int x = 12; x <= 33; x += 7) {
                g.fillRoundRect(x, 9, 3, 37, 2, 2);
            }
            g.setColor(STEEL_LIGHT);
            g.fillRect(9, 24, 30, 3);
        }
    }

    private static void floorSwitch(Graphics2D g, boolean on) {
        g.setColor(new Color(0x4A505C));
        g.fillRoundRect(5, 9, 38, 30, 12, 12);
        g.setColor(STEEL_DARK);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(5, 9, 38, 30, 12, 12);
        Color c = on ? GREEN : RED;
        g.setColor(c.darker());
        g.fillRoundRect(13, 15, 22, 18, 7, 7);
        g.setColor(c);
        g.fillRoundRect(13, on ? 17 : 14, 22, 16, 7, 7);
        g.setColor(new Color(255, 255, 255, 90));
        g.fillRoundRect(17, on ? 19 : 16, 10, 4, 3, 3);
    }

    // ------------------------------------------------------------------ laser

    private static void emitter(Graphics2D g, int x, boolean hazard) {
        g.setColor(STEEL);
        g.fillRoundRect(x, 8, 16, 32, 8, 8);
        g.setColor(STEEL_DARK);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, 8, 16, 32, 8, 8);
        if (hazard) {
            g.setColor(YELLOW);
            g.fillRect(x + 3, 14, 10, 4);
            g.fillRect(x + 3, 30, 10, 4);
        }
        g.setColor(CYAN);
        g.fillOval(x + 5, 19, 6, 10);
    }

    private static void laser(Graphics2D g, boolean warning) {
        // pemancer di kedua ujung
        g.setColor(STEEL);
        g.fillRoundRect(0, 12, 9, 24, 5, 5);
        g.fillRoundRect(39, 12, 9, 24, 5, 5);
        g.setColor(warning ? YELLOW : RED);
        g.fillOval(3, 21, 4, 6);
        g.fillOval(41, 21, 4, 6);
        if (warning) {
            g.setColor(ORANGE);
            g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                    new float[] {5f, 4f}, 0f));
            g.drawLine(9, 24, 39, 24);
        } else {
            g.setColor(new Color(255, 60, 60, 90));
            g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(9, 24, 39, 24);
            g.setColor(RED);
            g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(9, 24, 39, 24);
            g.setColor(new Color(0xFFD0D0));
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(9, 24, 39, 24);
        }
    }

    // ------------------------------------------------------------------ power-up

    private static void powerBase(Graphics2D g, Color border) {
        g.setColor(new Color(0x1E2430));
        g.fillRoundRect(3, 3, 42, 42, 10, 10);
        g.setColor(border);
        g.setStroke(new BasicStroke(3f));
        g.drawRoundRect(3, 3, 42, 42, 10, 10);
    }

    private static void powerBomb(Graphics2D g) {
        powerBase(g, CYAN);
        g.setColor(new Color(0x0F1117));
        g.fillOval(9, 16, 22, 22);
        g.setColor(new Color(255, 255, 255, 80));
        g.fillOval(13, 20, 6, 4);
        g.setColor(YELLOW);
        g.fillRect(34, 9, 4, 14);
        g.fillRect(29, 14, 14, 4);
    }

    private static void powerFire(Graphics2D g) {
        powerBase(g, ORANGE);
        Path2D flame = new Path2D.Double();
        flame.moveTo(24, 8);
        flame.curveTo(37, 20, 38, 34, 24, 40);
        flame.curveTo(10, 34, 11, 22, 24, 8);
        g.setColor(ORANGE);
        g.fill(flame);
        Path2D inner = new Path2D.Double();
        inner.moveTo(24, 20);
        inner.curveTo(31, 27, 31, 34, 24, 37);
        inner.curveTo(17, 34, 18, 27, 24, 20);
        g.setColor(YELLOW);
        g.fill(inner);
    }

    private static void powerSpeed(Graphics2D g) {
        powerBase(g, new Color(0x6CA8FF));
        g.setColor(new Color(0x6CA8FF));
        g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            int x = 12 + i * 9;
            Path2D chevron = new Path2D.Double();
            chevron.moveTo(x, 12);
            chevron.lineTo(x + 8, 24);
            chevron.lineTo(x, 36);
            g.draw(chevron);
        }
    }

    private static void powerRemote(Graphics2D g) {
        powerBase(g, CYAN);
        g.setColor(CYAN);
        g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(15, 8, 18, 18, 40, 100, Arc2D.OPEN));
        g.draw(new Arc2D.Double(10, 3, 28, 28, 45, 90, Arc2D.OPEN));
        g.setColor(new Color(0x6B7280));
        g.fillRoundRect(13, 24, 22, 16, 6, 6);
        g.setColor(RED);
        g.fillOval(20, 27, 9, 9);
    }

    private static void powerHeart(Graphics2D g) {
        powerBase(g, new Color(0xE84A6F));
        g.setColor(new Color(0xE84A6F));
        g.fillOval(9, 11, 17, 17);
        g.fillOval(22, 11, 17, 17);
        g.fillPolygon(new int[] {10, 38, 24}, new int[] {22, 22, 39}, 3);
        g.setColor(new Color(255, 255, 255, 110));
        g.fillOval(13, 15, 6, 5);
    }

    private static void exitDoor(Graphics2D g) {
        g.setColor(new Color(0x1F3D2B));
        g.fillRoundRect(4, 3, 40, 42, 8, 8);
        g.setColor(GREEN);
        g.setStroke(new BasicStroke(3f));
        g.drawRoundRect(4, 3, 40, 42, 8, 8);
        g.fillPolygon(new int[] {24, 35, 28, 28, 20, 20, 13},
                new int[] {10, 23, 23, 38, 38, 23, 23}, 7);
    }

    // ------------------------------------------------------------------ boss

    private static void bossCerberus(Graphics2D g) {
        shadow(g, 6, 41, 36, 6);
        g.setColor(new Color(0x353A45));
        g.fillOval(7, 24, 34, 20);
        int[][] heads = {{14, 20, 7}, {34, 20, 7}, {24, 14, 9}}; // cx, cy, r
        for (int[] h : heads) {
            int cx = h[0], cy = h[1], r = h[2];
            g.setColor(new Color(0x59606E));
            g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
            g.fillPolygon(new int[] {cx - r, cx - r + 3, cx - r + 6},
                    new int[] {cy - r + 3, cy - r - 4, cy - r}, 3);
            g.fillPolygon(new int[] {cx + r, cx + r - 3, cx + r - 6},
                    new int[] {cy - r + 3, cy - r - 4, cy - r}, 3);
            g.setColor(new Color(0xFF3B3B));
            g.fillOval(cx - r / 2 - 1, cy - 2, 4, 3);
            g.fillOval(cx + r / 2 - 3, cy - 2, 4, 3);
            g.setColor(Color.WHITE);
            g.fillPolygon(new int[] {cx - 2, cx, cx + 2}, new int[] {cy + r - 3, cy + r + 1, cy + r - 3}, 3);
        }
        g.setColor(new Color(0x15171C));
        g.setStroke(new BasicStroke(1.5f));
        g.drawOval(7, 24, 34, 20);
    }

    private static void bossAltair(Graphics2D g) {
        // sayap
        g.setColor(new Color(0x5A6678));
        g.fillPolygon(new int[] {2, 14, 14, 6}, new int[] {14, 18, 34, 38}, 4);
        g.fillPolygon(new int[] {46, 34, 34, 42}, new int[] {14, 18, 34, 38}, 4);
        // thruster
        g.setColor(CYAN);
        g.fillOval(8, 38, 5, 8);
        g.fillOval(35, 38, 5, 8);
        g.fillOval(21, 40, 6, 7);
        // badan heksagon
        Polygon hex = new Polygon();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i + Math.PI / 6;
            hex.addPoint((int) Math.round(24 + 17 * Math.cos(a)), (int) Math.round(24 + 17 * Math.sin(a)));
        }
        g.setColor(new Color(0x3A4252));
        g.fill(hex);
        g.setColor(new Color(0x9AA6BA));
        g.setStroke(new BasicStroke(2f));
        g.draw(hex);
        // kokpit
        g.setColor(new Color(0x14181F));
        g.fillOval(15, 14, 18, 18);
        g.setColor(new Color(0x7FE3F0));
        g.fillOval(18, 17, 12, 12);
        g.setColor(new Color(255, 255, 255, 140));
        g.fillOval(20, 19, 4, 3);
    }

    // ------------------------------------------------------------------ efek serangan

    private static void reticle(Graphics2D g) {
        g.setColor(RED);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawOval(12, 12, 24, 24);
        g.drawLine(24, 5, 24, 18);
        g.drawLine(24, 30, 24, 43);
        g.drawLine(5, 24, 18, 24);
        g.drawLine(30, 24, 43, 24);
        // siku sudut
        int a = 3, b = 12;
        g.drawPolyline(new int[] {a, a, b}, new int[] {b, a, a}, 3);
        g.drawPolyline(new int[] {48 - a, 48 - a, 48 - b}, new int[] {b, a, a}, 3);
        g.drawPolyline(new int[] {a, a, b}, new int[] {48 - b, 48 - a, 48 - a}, 3);
        g.drawPolyline(new int[] {48 - a, 48 - a, 48 - b}, new int[] {48 - b, 48 - a, 48 - a}, 3);
        g.fillOval(22, 22, 4, 4);
    }

    private static void missileImpact(Graphics2D g) {
        g.setColor(new Color(0x6B4E3D));
        g.fillOval(4, 22, 40, 22);
        g.setColor(new Color(0x8A6A55));
        g.fillOval(10, 18, 18, 14);
        g.fillOval(24, 20, 16, 12);
        g.setColor(ORANGE);
        g.fill(star(24, 28, 17, 9, 9));
        g.setColor(YELLOW);
        g.fill(star(24, 28, 11, 6, 9));
        g.setColor(new Color(0x3A2C22));
        g.fillOval(8, 8, 4, 4);
        g.fillOval(34, 6, 5, 5);
        g.fillOval(22, 3, 3, 3);
    }

    private static void beam(Graphics2D g) {
        g.setColor(new Color(56, 214, 232, 90));
        g.fillRoundRect(0, 12, 48, 24, 24, 24);
        g.setColor(CYAN);
        g.fillRoundRect(0, 17, 48, 14, 14, 14);
        g.setColor(new Color(0xE8FDFF));
        g.fillRoundRect(0, 21, 48, 6, 6, 6);
    }

    // ------------------------------------------------------------------ util

    private static void shadow(Graphics2D g, int x, int y, int w, int h) {
        var old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
        g.setColor(Color.BLACK);
        g.fillOval(x, y, w, h);
        g.setComposite(old);
    }

    // ------------------------------------------------------------------ pratinjau

    /** Pratinjau cepat: java FallbackSprites.java [output.png] */
    public static void main(String[] args) throws IOException {
        System.setProperty("java.awt.headless", "true");
        String out = args.length > 0 ? args[0] : "fallback_preview.png";
        int cell = 96;
        int cols = 8;
        int rows = (NAMES.size() + cols - 1) / cols;
        BufferedImage sheet = new BufferedImage(cols * cell, rows * (cell + 16), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        for (int i = 0; i < NAMES.size(); i++) {
            int x = (i % cols) * cell;
            int y = (i / cols) * (cell + 16);
            g.setColor(((i % cols) + (i / cols)) % 2 == 0 ? new Color(0x1C2230) : new Color(0x202737));
            g.fillRect(x, y, cell, cell + 16);
            g.drawImage(create(NAMES.get(i), cell - 8), x + 4, y + 4, null);
            g.setColor(Color.WHITE);
            g.setFont(g.getFont().deriveFont(9f));
            g.drawString(NAMES.get(i), x + 3, y + cell + 10);
        }
        g.dispose();
        ImageIO.write(sheet, "png", new File(out));
        System.out.println("Tersimpan: " + out + " (" + NAMES.size() + " sprite)");
    }
}
