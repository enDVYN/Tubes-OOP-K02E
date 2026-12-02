import java.util.LinkedHashSet;
import java.util.Set;

/** Shared tile and ray helpers for boss attack patterns. */
final class AttackPatternSupport {
    private AttackPatternSupport() { }

    static void requirePhase(int phase) {
        if (phase != 1 && phase != 2) throw new IllegalArgumentException("Boss phase must be 1 or 2.");
    }

    static GameMap map(GameWorld world) {
        if (world == null || world.getCurrentMap() == null) throw new IllegalStateException("The active map is not available.");
        return world.getCurrentMap();
    }

    static Position playerPosition(GameWorld world) {
        if (world == null || world.getPlayer() == null || world.getPlayer().getPosition() == null)
            throw new IllegalStateException("The player position is not available.");
        return world.getPlayer().getPosition();
    }

    static boolean blocksRay(GameWorld world, GameMap map, Position position) {
        if (!map.isInside(position)) return true;
        Tile tile = map.getTile(position);
        if (tile == null || tile.blocksExplosion()) return true;
        Block block = world.getBlockAt(position);
        return block != null && block.isActive();
    }

    static void addRay(GameWorld world, GameMap map, Position origin, Direction direction, Set<Position> tiles) {
        Position current = origin;
        while (true) {
            current = current.translate(direction);
            if (blocksRay(world, map, current)) return;
            tiles.add(current);
        }
    }

    static void addLine(GameWorld world, GameMap map, Position origin,
                        Direction negativeDirection, Direction positiveDirection, Set<Position> tiles) {
        if (!blocksRay(world, map, origin)) tiles.add(origin);
        addRay(world, map, origin, negativeDirection, tiles);
        addRay(world, map, origin, positiveDirection, tiles);
    }

    static Set<Position> newTileSet() { return new LinkedHashSet<>(); }
}
