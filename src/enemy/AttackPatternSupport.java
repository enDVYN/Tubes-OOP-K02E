package enemy;

import common.Direction;
import common.Position;
import java.util.LinkedHashSet;
import java.util.Set;
import map.GameMap;
import world.GameWorld;

final class AttackPatternSupport {
    private AttackPatternSupport() {
    }

    static void requirePhase(int phase) {
        if (phase != 1 && phase != 2) {
            throw new IllegalArgumentException("Fase boss harus 1 atau 2.");
        }
    }

    static boolean blocksRay(GameWorld world, Position p) {
        GameMap map = world.getCurrentMap();
        if (!map.isInside(p) || map.getTile(p).blocksExplosion()) {
            return true;
        }
        return world.getBlockAt(p) != null;
    }

    static void addRay(GameWorld world, Position origin, Direction direction, Set<Position> tiles) {
        Position current = origin.translate(direction);
        while (!blocksRay(world, current)) {
            tiles.add(current);
            current = current.translate(direction);
        }
    }

    static boolean addLine(GameWorld world, Position origin, Direction negative, Direction positive, Set<Position> tiles) {
        if (blocksRay(world, origin)) {
            return false;
        }
        tiles.add(origin);
        addRay(world, origin, negative, tiles);
        addRay(world, origin, positive, tiles);
        return true;
    }

    static Set<Position> newTileSet() {
        return new LinkedHashSet<>();
    }
}
