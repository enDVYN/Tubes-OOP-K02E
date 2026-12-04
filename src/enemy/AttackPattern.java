package enemy;

import common.Position;
import java.util.Set;
import world.GameWorld;

public interface AttackPattern {
    String getName();

    boolean makesVulnerable();

    double getDuration(int phase);

    Set<Position> getTargetTiles(GameWorld world, Boss boss);
}
