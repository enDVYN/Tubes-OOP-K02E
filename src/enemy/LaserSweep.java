package enemy;

import common.Direction;
import common.Position;
import java.util.Random;
import java.util.Set;
import world.GameWorld;

public class LaserSweep implements AttackPattern {
    private final Random random = new Random();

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
        Position target = world.getPlayer().getPosition();
        Set<Position> tiles = AttackPatternSupport.newTileSet();
        boolean horizontal = random.nextBoolean();
        Direction negative = horizontal ? Direction.LEFT : Direction.UP;
        Direction positive = horizontal ? Direction.RIGHT : Direction.DOWN;
        AttackPatternSupport.addLine(world, target, negative, positive, tiles);
        if (boss.getCurrentPhase() == 2) {
            Direction side = horizontal ? Direction.DOWN : Direction.RIGHT;
            Direction otherSide = horizontal ? Direction.UP : Direction.LEFT;
            if (!AttackPatternSupport.addLine(world, target.translate(side), negative, positive, tiles)) {
                AttackPatternSupport.addLine(world, target.translate(otherSide), negative, positive, tiles);
            }
        }
        return tiles;
    }
}
