import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads a map text file, builds a GameMap and checks the map rules (F00.3, F07.1). */
public class MapLoader {
    public static final String SUPPORTED_SYMBOLS = "#DR.PEBXSGgL+fsrh";

    /** Behaviour and route of one Normal Enemy, read from the patrol file. */
    public record PatrolSpec(boolean chase, List<Position> route) { }

    public GameMap load(String file) throws InvalidMapException {
        try {
            return parse(Files.readAllLines(Path.of(file), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new InvalidMapException("Map file cannot be read: " + file, e);
        }
    }

    public GameMap parse(List<String> rawLines) throws InvalidMapException {
        List<String> lines = new ArrayList<>();
        for (String l : rawLines) lines.add(l.stripTrailing());
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) lines.remove(lines.size() - 1);

        if (lines.size() != GameMap.HEIGHT) {
            throw new InvalidMapException("Map must have " + GameMap.HEIGHT + " rows, found " + lines.size());
        }
        for (int y = 0; y < lines.size(); y++) {
            if (lines.get(y).length() != GameMap.WIDTH) {
                throw new InvalidMapException("Row " + (y + 1) + " must have " + GameMap.WIDTH
                        + " columns, found " + lines.get(y).length());
            }
        }

        Tile[][] tiles = new Tile[GameMap.HEIGHT][GameMap.WIDTH];
        Position player = null;
        Position boss = null;
        Position exit = null;
        List<Position> enemies = new ArrayList<>();
        Map<Position, Character> blocks = new LinkedHashMap<>();
        Map<Position, PowerUpType> powerUps = new LinkedHashMap<>();
        int players = 0;
        int bosses = 0;
        int exits = 0;

        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                char c = lines.get(y).charAt(x);
                Position p = new Position(x, y);
                if (SUPPORTED_SYMBOLS.indexOf(c) < 0) {
                    throw new InvalidMapException("Unknown symbol '" + c + "' at column " + (x + 1) + ", row " + (y + 1));
                }
                tiles[y][x] = switch (c) {
                    case 'X' -> new ExitTile(p);
                    case 'S' -> new SwitchTile(p);
                    case 'G' -> new GateTile(p, false);
                    case 'g' -> new GateTile(p, true);
                    case 'L' -> new LaserTrapTile(p);
                    default -> new FloorTile(p);
                };
                switch (c) {
                    case '#', 'D', 'R' -> blocks.put(p, c);
                    case 'P' -> { player = p; players++; }
                    case 'B' -> { boss = p; bosses++; }
                    case 'X' -> { exit = p; exits++; }
                    case 'E' -> enemies.add(p);
                    default -> {
                        PowerUpType t = PowerUpType.fromSymbol(c);
                        if (t != null) powerUps.put(p, t);
                    }
                }
            }
        }
        if (players != 1) throw new InvalidMapException("Map needs exactly 1 player spawn, found " + players);
        if (enemies.size() != 5) throw new InvalidMapException("Map needs exactly 5 Normal Enemy spawns, found " + enemies.size());
        if (bosses != 1) throw new InvalidMapException("Map needs exactly 1 boss spawn, found " + bosses);
        if (exits != 1) throw new InvalidMapException("Map needs exactly 1 exit, found " + exits);

        GameMap map = new GameMap(tiles, player, enemies, boss, exit, blocks, powerUps);
        validate(map);
        return map;
    }

    /** Checks that the player can reach the exit, the boss and every enemy. */
    public void validate(GameMap map) throws InvalidMapException {
        boolean hasSwitch = false;
        boolean hasDestructible = map.getInitialBlocks().containsValue('D');
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (map.getTile(new Position(x, y)) instanceof SwitchTile) hasSwitch = true;
            }
        }
        if (!hasDestructible) throw new InvalidMapException("Map needs at least one Destructible Block");
        if (!map.getInitialBlocks().containsValue('#')) throw new InvalidMapException("Map needs Indestructible Blocks");

        // Destructible/Reinforced blocks can be bombed and gates can be opened, so they count as passable.
        final boolean switchExists = hasSwitch;
        Set<Position> seen = new HashSet<>();
        Deque<Position> queue = new ArrayDeque<>();
        queue.add(map.getPlayerSpawn());
        seen.add(map.getPlayerSpawn());
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            for (Direction d : Direction.values()) {
                Position n = cur.translate(d);
                if (!map.isInside(n) || seen.contains(n)) continue;
                Character block = map.getInitialBlocks().get(n);
                if (block != null && block == '#') continue;
                if (map.getTile(n) instanceof GateTile && !switchExists) continue;
                seen.add(n);
                queue.add(n);
            }
        }
        if (!seen.contains(map.getExit())) throw new InvalidMapException("The exit cannot be reached from the player spawn");
        if (!seen.contains(map.getBossSpawn())) throw new InvalidMapException("The boss area cannot be reached from the player spawn");
        for (Position e : map.getEnemySpawns()) {
            if (!seen.contains(e)) throw new InvalidMapException("Enemy at " + e + " cannot be reached");
        }
    }

    /**
     * Patrol file format (0-based): "x,y PATROL|CHASE x,y x,y ...".
     * Missing file or broken lines fall back to an enemy that stays at its spawn.
     */
    public Map<Position, PatrolSpec> loadPatrolRoutes(String file) {
        Map<Position, PatrolSpec> result = new HashMap<>();
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(file), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return result;
        }
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            try {
                String[] tok = line.split("\\s+");
                Position spawn = parsePos(tok[0]);
                boolean chase = tok[1].equalsIgnoreCase("CHASE");
                List<Position> route = new ArrayList<>();
                for (int i = 2; i < tok.length; i++) route.add(parsePos(tok[i]));
                if (route.isEmpty()) route.add(spawn);
                result.put(spawn, new PatrolSpec(chase, route));
            } catch (RuntimeException e) {
                System.err.println("[MapLoader] skipped patrol line: " + line);
            }
        }
        return result;
    }

    private static Position parsePos(String s) {
        String[] p = s.split(",");
        return new Position(Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()));
    }
}
