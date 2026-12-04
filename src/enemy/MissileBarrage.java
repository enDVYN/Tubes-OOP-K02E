package enemy;

import common.Position;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import map.GameMap;
import world.GameWorld;

public class MissileBarrage implements AttackPattern {
    public static final int TARGETS_PHASE_ONE = 3;
    public static final int TARGETS_PHASE_TWO = 5;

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
        GameMap map = world.getCurrentMap();
        Position playerPosition = world.getPlayer().getPosition();
        Set<Position> targets = AttackPatternSupport.newTileSet();
        targets.add(playerPosition);
        List<Position> candidates = new ArrayList<>();
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Position candidate = new Position(x, y);
                if (!candidate.equals(playerPosition) && world.canPlayerEnter(candidate)) {
                    candidates.add(candidate);
                }
            }
        }
        Collections.shuffle(candidates);
        int total = boss.getCurrentPhase() == 2 ? TARGETS_PHASE_TWO : TARGETS_PHASE_ONE;
        int extra = Math.min(total - 1, candidates.size());
        targets.addAll(candidates.subList(0, extra));
        return targets;
    }
}
