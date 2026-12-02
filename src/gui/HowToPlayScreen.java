import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.List;

/** How to Play. Basic version; pages with keycaps and legend come in phase C6. */
public final class HowToPlayScreen implements Screen {
    private final GuiContext ctx;
    private final MenuList back;
    private double time;

    public HowToPlayScreen(GuiContext ctx) {
        this.ctx = ctx;
        back = new MenuList(List.of(new UiButton("back", "BACK", 460, 620, ctx::toTitle)));
    }

    @Override
    public void update(double dt) { time += dt; }

    @Override
    public void render(Graphics2D g) {
        g.setColor(new Color(0x12141A));
        g.fillRect(0, 0, GameCanvas.W, GameCanvas.H);
        BufferedImage panel = ctx.assets().image("ui/panels/panel_how_to_play_1000x600.png");
        if (panel != null) g.drawImage(panel, 140, 20, 1000, 590, null);
        BufferedImage banner = ctx.assets().image("ui/banners/banner_how_to_play.png");
        if (banner != null) g.drawImage(banner, 640 - 300, 36, 600, 91, null);
        String[] lines = {
            "GOAL: defeat 5 Normal Enemies, Cerberus and Altair,",
            "      then reach the EXIT before 300 seconds run out.",
            "",
            "W A S D / ARROWS  move        SPACE  place bomb",
            "1 / 2 / 3         Normal / Pumped / Remote bomb",
            "E                 detonate Remote Bombs",
            "P / ESC           pause",
            "",
            "SWITCH: opens every gate and turns lasers off for 6 s.",
            "Lasers blink from second 5, then switch back on.",
            "BOSS: attacks when you enter its arena (bottom right).",
            "Hurt it only while it is VULNERABLE after an attack."
        };
        for (int i = 0; i < lines.length; i++) {
            Text.draw(g, lines[i], 200, 170 + i * 34, Fonts.vt(32), new Color(0xE6E8EE), Text.PLAIN, Text.Align.LEFT);
        }
        back.render(g, ctx.assets(), time);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ESCAPE) ctx.toTitle();
        else back.keyPressed(e);
    }

    @Override
    public void keyReleased(KeyEvent e) { back.keyReleased(e); }

    @Override
    public void mouseMoved(int x, int y) { back.mouseMoved(x, y); }

    @Override
    public void mousePressed(int x, int y) { back.mousePressed(x, y); }

    @Override
    public void mouseReleased(int x, int y) { back.mouseReleased(x, y); }
}
