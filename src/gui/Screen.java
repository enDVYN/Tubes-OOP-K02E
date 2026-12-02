import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

/** One full-screen state of the GUI (State pattern). Coordinates are in the 1280x720 logical space. */
public interface Screen {
    default void enter() { }

    default void exit() { }

    void update(double dt);

    void render(Graphics2D g);

    default void keyPressed(KeyEvent e) { }

    default void keyReleased(KeyEvent e) { }

    default void mouseMoved(int x, int y) { }

    default void mousePressed(int x, int y) { }

    default void mouseReleased(int x, int y) { }

    /** Called when the window loses focus. */
    default void focusLost() { }
}
