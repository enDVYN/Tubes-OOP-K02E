import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Collections;
import java.util.Random;

/** Cerberus attack: mark the player's tile and additional empty tiles. */
public final class MissileBarrage implements AttackPattern {
    private final Random random = new Random();

    @Override 
    public String getName() { 
        return "Missile Barrage"; 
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
        Position playerPosition = AttackPatternSupport.playerPosition(world);
        Set<Position> targets = AttackPatternSupport.newTileSet();
        targets.add(playerPosition);

        int targetCount = boss.getCurrentPhase() == 2 ? 5 : 3;
        List<Position> candidates = new ArrayList<>();
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Position candidate = new Position(x, y);
                Tile tile = map.getTile(candidate);
                if (candidate.equals(playerPosition) || candidate.equals(boss.getPosition())
                        || tile == null || !tile.isWalkable()
                        || world.getBlockAt(candidate) != null
                        || world.getBombAt(candidate) != null
                        || !world.canPlayerEnter(candidate)) continue;
                candidates.add(candidate);
            }
        }
        Collections.shuffle(candidates, random);
        int additionalTargets = targetCount - 1;
        if (candidates.size() < additionalTargets)
            throw new IllegalStateException("Not enough empty tiles for Missile Barrage.");
        targets.addAll(candidates.subList(0, additionalTargets));
        return targets;
    }
}
