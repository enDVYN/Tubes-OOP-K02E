package enemy;

import common.Position;
import world.GameWorld;

public class PatrolEnemy extends NormalEnemy {
    public static final double SPEED = 1.5;

    public PatrolEnemy(Position position) {
        super(position, SPEED);
    }

    @Override
    public void update(GameWorld world, double dt) {
        if (readyToStep(dt)) {
            patrolStep(world);
        }
    }

    @Override
    public String getName() {
        return "Patrol Enemy";
    }
}
