package map;

import common.Position;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GameMap {
    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;

    private final int width;
    private final int height;
    private final Tile[][] tiles;
    private final char[][] layout;
    private Position playerSpawn;
    private final List<Position> enemySpawns = new ArrayList<>();
    private Position bossSpawn;
    private Position exit;
    private final Position arenaMin;
    private final Position arenaMax;
    private final Position remotePosition;
    private final SecuritySystem security = new SecuritySystem();

    public GameMap(char[][] layout, Position arenaMin, Position arenaMax, Position remotePosition) {
        this.height = layout.length;
        this.width = layout[0].length;
        this.layout = layout;
        this.tiles = new Tile[height][width];
        this.arenaMin = arenaMin;
        this.arenaMax = arenaMax;
        this.remotePosition = remotePosition;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Position p = new Position(x, y);
                tiles[y][x] = createTile(layout[y][x], p);
                registerSpawn(layout[y][x], p);
            }
        }
    }

    private Tile createTile(char symbol, Position p) {
        switch (symbol) {
            case 'X':
                return new ExitTile(p);
            case 'S':
                return new SwitchTile(p);
            case 'G':
                return new GateTile(p);
            case 'L':
                return new LaserTrapTile(p);
            default:
                return new FloorTile(p);
        }
    }

    private void registerSpawn(char symbol, Position p) {
        if (symbol == 'P') {
            playerSpawn = p;
        } else if (symbol == 'E') {
            enemySpawns.add(p);
        } else if (symbol == 'B') {
            bossSpawn = p;
        } else if (symbol == 'X') {
            exit = p;
        }
    }

    public Tile getTile(Position p) {
        return tiles[p.getY()][p.getX()];
    }

    public char getSymbolAt(Position p) {
        return layout[p.getY()][p.getX()];
    }

    public boolean isInside(Position p) {
        return p.getX() >= 0 && p.getY() >= 0 && p.getX() < width && p.getY() < height;
    }

    public boolean isInArena(Position p) {
        return isInside(p)
                && p.getX() >= arenaMin.getX() && p.getX() <= arenaMax.getX()
                && p.getY() >= arenaMin.getY() && p.getY() <= arenaMax.getY();
    }

    public int countSymbol(char symbol) {
        int count = 0;
        for (char[] row : layout) {
            for (char c : row) {
                if (c == symbol) {
                    count++;
                }
            }
        }
        return count;
    }

    public <T extends Tile> List<T> getTilesOfType(Class<T> type) {
        List<T> result = new ArrayList<>();
        for (Tile[] row : tiles) {
            for (Tile tile : row) {
                if (type.isInstance(tile)) {
                    result.add(type.cast(tile));
                }
            }
        }
        return result;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public Position getPlayerSpawn() {
        return playerSpawn;
    }

    public List<Position> getEnemySpawns() {
        return Collections.unmodifiableList(enemySpawns);
    }

    public Position getBossSpawn() {
        return bossSpawn;
    }

    public Position getExit() {
        return exit;
    }

    public Position getArenaMin() {
        return arenaMin;
    }

    public Position getArenaMax() {
        return arenaMax;
    }

    public Position getRemotePosition() {
        return remotePosition;
    }

    public SecuritySystem getSecurity() {
        return security;
    }
}
