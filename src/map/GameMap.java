import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Floor tiles plus the start layout of the level. Blocks and power-ups are kept as
 * symbols here; GameWorld turns them into entities when a game starts.
 */
public class GameMap {
    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;

    private final int width;
    private final int height;
    private final Tile[][] tiles;
    private final Position playerSpawn;
    private final List<Position> enemySpawns;
    private final Position bossSpawn;
    private final Position exit;
    private final SecuritySystem security = new SecuritySystem();
    private final Map<Position, Character> initialBlocks;
    private final Map<Position, PowerUpType> initialPowerUps;
    private final List<GateTile> gates = new ArrayList<>();
    private final List<LaserTrapTile> lasers = new ArrayList<>();

    public GameMap(Tile[][] tiles, Position playerSpawn, List<Position> enemySpawns, Position bossSpawn,
                   Position exit, Map<Position, Character> initialBlocks, Map<Position, PowerUpType> initialPowerUps) {
        this.tiles = tiles;
        this.height = tiles.length;
        this.width = tiles.length == 0 ? 0 : tiles[0].length;
        this.playerSpawn = playerSpawn;
        this.enemySpawns = List.copyOf(enemySpawns);
        this.bossSpawn = bossSpawn;
        this.exit = exit;
        this.initialBlocks = Collections.unmodifiableMap(new LinkedHashMap<>(initialBlocks));
        this.initialPowerUps = Collections.unmodifiableMap(new LinkedHashMap<>(initialPowerUps));
        for (Tile[] row : tiles) {
            for (Tile t : row) {
                if (t instanceof GateTile g) gates.add(g);
                if (t instanceof LaserTrapTile l) lasers.add(l);
            }
        }
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }

    public boolean isInside(Position p) {
        return p != null && p.getX() >= 0 && p.getY() >= 0 && p.getX() < width && p.getY() < height;
    }

    public Tile getTile(Position p) {
        return isInside(p) ? tiles[p.getY()][p.getX()] : null;
    }

    public Position getPlayerSpawn() { return playerSpawn; }
    public List<Position> getEnemySpawns() { return enemySpawns; }
    public Position getBossSpawn() { return bossSpawn; }
    public Position getExit() { return exit; }
    public SecuritySystem getSecurity() { return security; }
    public Map<Position, Character> getInitialBlocks() { return initialBlocks; }
    public Map<Position, PowerUpType> getInitialPowerUps() { return initialPowerUps; }
    public List<GateTile> getGates() { return Collections.unmodifiableList(gates); }
    public List<LaserTrapTile> getLasers() { return Collections.unmodifiableList(lasers); }
}
