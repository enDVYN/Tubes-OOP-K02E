import java.util.Set;

/**
 * Something that just happened in the game. Views use it for effects and sounds;
 * the game state itself is always read from GameSnapshot.
 */
public record GameEvent(Type type, Position position, Position from, String text, int value, Set<Position> tiles) {

    public enum Type {
        BOMB_PLACED, BOMB_EXPLODED, BLOCK_DESTROYED, ENEMY_KILLED,
        PLAYER_MOVED, PLAYER_HIT, PLAYER_DIED,
        POWERUP_SPAWNED, POWERUP_COLLECTED,
        SWITCH_ACTIVATED, GATES_OPENED, GATES_CLOSED,
        LASER_WARNING, LASER_ACTIVE, LASER_OFF,
        BOSS_SPAWNED, BOSS_WARNING, BOSS_ATTACK, BOSS_VULNERABLE, BOSS_HIT, BOSS_DEFEATED,
        GAME_WON, GAME_LOST, STATE_CHANGED, MESSAGE
    }

    public GameEvent {
        tiles = tiles == null ? Set.of() : Set.copyOf(tiles);
        text = text == null ? "" : text;
    }

    public static GameEvent of(Type type, Position position) {
        return new GameEvent(type, position, null, "", 0, Set.of());
    }

    public static GameEvent of(Type type, Position position, String text, int value) {
        return new GameEvent(type, position, null, text, value, Set.of());
    }

    public static GameEvent moved(Position from, Position to) {
        return new GameEvent(Type.PLAYER_MOVED, to, from, "", 0, Set.of());
    }

    public static GameEvent withTiles(Type type, Position position, String text, Set<Position> tiles) {
        return new GameEvent(type, position, null, text, 0, tiles);
    }
}
