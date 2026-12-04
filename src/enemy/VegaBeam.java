package enemy;

import common.Direction;
import common.Position;
import java.util.Random;
import java.util.Set;
import world.GameWorld;

public class VegaBeam implements AttackPattern {
    private final Random random = new Random();

    @Override
    public String getName() {
        return "Vega Beam";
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
        Position target = world.getPlayer().getPosition();
        Set<Position> tiles = AttackPatternSupport.newTileSet();
        if (random.nextBoolean()) {
            AttackPatternSupport.addLine(world, target, Direction.LEFT, Direction.RIGHT, tiles);
        } else {
            AttackPatternSupport.addLine(world, target, Direction.UP, Direction.DOWN, tiles);
        }
        return tiles;
    }
}
