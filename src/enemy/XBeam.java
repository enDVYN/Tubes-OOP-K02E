import java.util.Set;

/** Altair's attack: one row and one column crossing at the player's tile (a + shape). */
public final class XBeam implements AttackPattern {
    @Override
    public String getName() {
        return "X-Beam";
    }

    @Override
    public boolean makesVulnerable() {
        return true;
    }

    @Override
    public double getDuration(int phase) {
        AttackPatternSupport.requirePhase(phase);
        return 1.5;
    }

    @Override
    public Set<Position> getTargetTiles(GameWorld world, Boss boss) {
        GameMap map = AttackPatternSupport.map(world);
        Position target = AttackPatternSupport.playerPosition(world);
        Set<Position> tiles = AttackPatternSupport.newTileSet();

        AttackPatternSupport.addLine(world, map, target, Direction.LEFT, Direction.RIGHT, tiles);
        AttackPatternSupport.addLine(world, map, target, Direction.UP, Direction.DOWN, tiles);
        return tiles;
    }
}
