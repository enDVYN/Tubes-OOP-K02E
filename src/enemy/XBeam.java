package enemy;

import common.Direction;
import common.Position;
import java.util.Set;
import world.GameWorld;

public class XBeam implements AttackPattern {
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
        Position target = world.getPlayer().getPosition();
        Set<Position> tiles = AttackPatternSupport.newTileSet();
        AttackPatternSupport.addLine(world, target, Direction.LEFT, Direction.RIGHT, tiles);
        AttackPatternSupport.addLine(world, target, Direction.UP, Direction.DOWN, tiles);
        return tiles;
    }
}
