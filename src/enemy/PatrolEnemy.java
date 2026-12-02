import java.util.List;

/** Always follows its patrol route (F05.2 #1). */
public class PatrolEnemy extends NormalEnemy {
    public PatrolEnemy(Position position, List<Position> patrolRoute) {
        super(position, patrolRoute);
    }

    @Override
    public String getName() { return "Patrol Enemy"; }

    @Override
    public void update(GameWorld world, double dt) {
        if (!active || !readyToStep(dt)) return;
        patrolStep(world);
    }
}
