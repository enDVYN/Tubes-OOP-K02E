import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

/** Holds the active Screen and fades to black between screens. */
public final class ScreenManager {
    private static final double FADE_TIME = 0.25;

    private enum Phase { NONE, OUT, IN }

    private Screen current;
    private Screen next;
    private Phase phase = Phase.NONE;
    private double fade;

    public void set(Screen screen) {
        if (current != null) current.exit();
        current = screen;
        current.enter();
        phase = Phase.IN;
        fade = 1;
    }

    public void switchTo(Screen screen) {
        if (phase == Phase.OUT) return;
        next = screen;
        phase = Phase.OUT;
    }

    public Screen current() { return current; }

    public void update(double dt) {
        if (phase == Phase.OUT) {
            fade += dt / FADE_TIME;
            if (fade >= 1) {
                fade = 1;
                if (current != null) current.exit();
                current = next;
                next = null;
                current.enter();
                phase = Phase.IN;
            }
        } else if (phase == Phase.IN) {
            fade -= dt / FADE_TIME;
            if (fade <= 0) {
                fade = 0;
                phase = Phase.NONE;
            }
        }
        if (current != null) current.update(dt);
    }

    public void render(Graphics2D g) {
        if (current != null) current.render(g);
        if (fade > 0) {
            g.setColor(new Color(0, 0, 0, (int) (Math.min(1, fade) * 255)));
            g.fillRect(0, 0, GameCanvas.W, GameCanvas.H);
        }
    }

    private boolean acceptsInput() { return current != null && phase != Phase.OUT; }

    public void keyPressed(KeyEvent e) { if (acceptsInput()) current.keyPressed(e); }
    public void keyReleased(KeyEvent e) { if (current != null) current.keyReleased(e); }
    public void mouseMoved(int x, int y) { if (acceptsInput()) current.mouseMoved(x, y); }
    public void mousePressed(int x, int y) { if (acceptsInput()) current.mousePressed(x, y); }
    public void mouseReleased(int x, int y) { if (acceptsInput()) current.mouseReleased(x, y); }
    public void focusLost() { if (current != null) current.focusLost(); }
}
