import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Altair phase-one attack: fire along one row or column through the player. */
public final class VegaBeam implements AttackPattern {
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
        GameMap map = AttackPatternSupport.map(world);
        Position target = AttackPatternSupport.playerPosition(world);
        Set<Position> tiles = AttackPatternSupport.newTileSet();
        if (ThreadLocalRandom.current().nextBoolean())
            AttackPatternSupport.addLine(world, map, target, Direction.LEFT, Direction.RIGHT, tiles);
        else
            AttackPatternSupport.addLine(world, map, target, Direction.UP, Direction.DOWN, tiles);
        return tiles;
    }
}
