package enemy;

import common.Position;
import world.GameWorld;

public class ChaseEnemy extends NormalEnemy {
    public static final double SPEED = 2.0;

    private boolean chasing;
    private final int detectRange = 3;

    public ChaseEnemy(Position position) {
        super(position, SPEED);
    }

    @Override
    public void update(GameWorld world, double dt) {
        chasing = position.distanceTo(world.getPlayer().getPosition()) <= detectRange;
        if (!readyToStep(dt)) {
            return;
        }
        if (chasing) {
            chaseStep(world);
        } else {
            patrolStep(world);
        }
    }

    public boolean isChasing() {
        return chasing;
    }

    public int getDetectRange() {
        return detectRange;
    }

    @Override
    public String getName() {
        return "Chase Enemy";
    }
}
