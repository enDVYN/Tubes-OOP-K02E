/**
 * Observer for game events. Called from a game-loop thread, outside the world lock;
 * a Swing listener must hand the event over to the EDT itself.
 */
public interface GameEventListener {
    void onEvent(GameEvent event);
}
