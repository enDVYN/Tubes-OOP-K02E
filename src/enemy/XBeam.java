import java.util.Set;

/** Altair's phase-two attack: mark the two diagonals crossing the player's tile. */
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

        addDiagonal(world, map, target, -1, -1, tiles);
        addDiagonal(world, map, target, 1, -1, tiles);
        addDiagonal(world, map, target, -1, 1, tiles);
        addDiagonal(world, map, target, 1, 1, tiles);
        return tiles;
    }

    private void addDiagonal(GameWorld world, GameMap map, Position origin,
                             int dx, int dy, Set<Position> tiles) {
        int x = origin.getX() + dx;
        int y = origin.getY() + dy;
        while (true) {
            Position position = new Position(x, y);
            if (AttackPatternSupport.blocksRay(world, map, position)) {
                return;
            }
            tiles.add(position);
            x += dx;
            y += dy;
        }
    }
}
