import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Cerberus attack: sweep one row or column, then a neighboring line in phase two. */
public final class LaserSweep implements AttackPattern {
    @Override 
    public String getName() { 
        return "Laser Sweep"; 
    }

    @Override 
    public boolean makesVulnerable() { 
        return true; 
    }

    @Override 
    public double getDuration(int phase) {
        AttackPatternSupport.requirePhase(phase);
        return 1.0;
    }

    @Override
    public Set<Position> getTargetTiles(GameWorld world, Boss boss) {
        GameMap map = AttackPatternSupport.map(world);
        Position target = AttackPatternSupport.playerPosition(world);
        Set<Position> tiles = AttackPatternSupport.newTileSet();
        boolean horizontal = ThreadLocalRandom.current().nextBoolean();
        if (horizontal) {
            AttackPatternSupport.addLine(world, map, target, Direction.LEFT, Direction.RIGHT, tiles);
            if (boss.getCurrentPhase() == 2) {
                int adjacentY = target.getY() + 1 < map.getHeight() ? target.getY() + 1 : target.getY() - 1;
                Position adjacentLine = new Position(target.getX(), adjacentY);
                AttackPatternSupport.addLine(world, map, adjacentLine, Direction.LEFT, Direction.RIGHT, tiles);
            }
        } else {
            AttackPatternSupport.addLine(world, map, target, Direction.UP, Direction.DOWN, tiles);
            if (boss.getCurrentPhase() == 2) {
                int adjacentX = target.getX() + 1 < map.getWidth() ? target.getX() + 1 : target.getX() - 1;
                Position adjacentLine = new Position(adjacentX, target.getY());
                AttackPatternSupport.addLine(world, map, adjacentLine, Direction.UP, Direction.DOWN, tiles);
            }
        }
        return tiles;
    }
}
