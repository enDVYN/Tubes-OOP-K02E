import java.util.List;

/** Patrols, but chases the player within 3 tiles (Manhattan distance), F05.2 #2-5. */
public class ChaseEnemy extends NormalEnemy {
    private boolean chasing;
    private final int detectRange = 3;

    public ChaseEnemy(Position position, List<Position> patrolRoute) {
        super(position, patrolRoute);
    }

    @Override
    public String getName() { return "Chase Enemy"; }

    @Override
    public boolean isChasing() { return chasing; }

    public int getDetectRange() { return detectRange; }

    @Override
    public void update(GameWorld world, double dt) {
        if (!active) return;
        Player p = world.getPlayer();
        chasing = p.isAlive() && position.manhattan(p.getPosition()) <= detectRange;
        if (!readyToStep(dt)) return;
        if (chasing) chaseStep(world);
        else patrolStep(world);
    }
}
