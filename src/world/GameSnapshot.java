import java.util.List;
import java.util.Set;

/**
 * Immutable copy of everything a view needs to draw one frame. Built by GameWorld
 * while the controller holds the world lock, then read by the view without locking.
 */
public record GameSnapshot(
        int width, int height,
        List<TileView> tiles,
        PlayerView player,
        List<EnemyView> enemies,
        BossView boss,
        List<BombView> bombs,
        List<ExplosionView> explosions,
        List<BlockView> blocks,
        List<PowerUpView> powerUps,
        int score,
        double timer,
        GameState gameState,
        boolean securityRunning,
        double securityRemaining,
        boolean securityWarning,
        int normalEnemiesLeft,
        int bossesDefeated,
        int enemiesKilled,
        int powerUpsCollected,
        double elapsed,
        String message) {

    public enum TileKind { FLOOR, EXIT, SWITCH, GATE, LASER }

    public record TileView(TileKind kind, boolean gateOpen, boolean gateClosePending, LaserState laser) { }

    public record PlayerView(int id, Position position, Direction direction, int lives, int bombCapacity,
                             int activeBombs, int blastRange, double speed, int speedLevel, boolean invulnerable,
                             double invulnerableRemaining, BombType selectedBomb, boolean remoteUnlocked,
                             boolean alive) { }

    public record EnemyView(int id, Position position, Direction direction, String type, boolean chasing) { }

    public record BossView(int id, Position position, String name, int health, int maxHealth, int phase,
                           BossState state, double stateRemaining, boolean vulnerable, String attackName,
                           Set<Position> targetTiles) { }

    public record BombView(int id, Position position, BombType type, double fuseProgress) { }

    public record ExplosionView(int id, Position origin, Set<Position> tiles, double progress, BombType type) { }

    public record BlockView(int id, Position position, char kind) { }

    public record PowerUpView(int id, Position position, PowerUpType type) { }

    public TileView tileAt(int x, int y) {
        return tiles.get(y * width + x);
    }

    public static GameSnapshot empty(GameState state) {
        return new GameSnapshot(0, 0, List.of(), null, List.of(), null, List.of(), List.of(), List.of(), List.of(),
                0, 0, state, false, 0, false, 0, 0, 0, 0, 0, "");
    }
}
