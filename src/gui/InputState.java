import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Which movement keys are held right now. The game screen polls this every frame,
 * so holding a key keeps walking at the player's speed (no OS key-repeat needed).
 */
public final class InputState {
    private final Deque<Direction> held = new ArrayDeque<>();

    public void keyPressed(int code) {
        Direction d = toDirection(code);
        if (d != null && !held.contains(d)) held.addLast(d);
    }

    public void keyReleased(int code) {
        Direction d = toDirection(code);
        if (d != null) held.remove(d);
    }

    /** The most recently pressed direction that is still held, or null. */
    public Direction currentDirection() {
        return held.peekLast();
    }

    public void clear() { held.clear(); }

    public static Direction toDirection(int code) {
        return switch (code) {
            case KeyEvent.VK_W, KeyEvent.VK_UP -> Direction.UP;
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> Direction.DOWN;
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> Direction.LEFT;
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> Direction.RIGHT;
            default -> null;
        };
    }
}
