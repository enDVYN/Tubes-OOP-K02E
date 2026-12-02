import java.util.List;

/**
 * Normal Enemy (F05.2): 1 health, 100 points. Walks back and forth along its patrol
 * route; subclasses decide when to chase. Moves one tile every 1/speed seconds.
 */
public abstract class NormalEnemy extends Enemy {
    public static final double STEP_SECONDS = 0.6;

    protected final List<Position> patrolRoute;
    protected int routeIndex;
    private int routeStep = 1;
    private double moveTimer = STEP_SECONDS;
    protected Direction direction = Direction.DOWN;

    protected NormalEnemy(Position position, List<Position> patrolRoute) {
        super(position, 1, 1.0 / STEP_SECONDS, 100);
        this.patrolRoute = patrolRoute == null || patrolRoute.isEmpty() ? List.of(position) : List.copyOf(patrolRoute);
    }

    public Direction getDirection() { return direction; }

    public boolean isChasing() { return false; }

    /** @return true when enough time has passed to take the next step. */
    protected boolean readyToStep(double dt) {
        moveTimer -= dt;
        if (moveTimer > 0) return false;
        moveTimer = 1.0 / speed;
        return true;
    }

    protected void patrolStep(GameWorld world) {
        if (position.equals(patrolRoute.get(routeIndex)) && patrolRoute.size() > 1) {
            if (routeIndex + routeStep < 0 || routeIndex + routeStep >= patrolRoute.size()) routeStep = -routeStep;
            routeIndex += routeStep;
        }
        stepTowards(world, patrolRoute.get(routeIndex));
    }

    protected void chaseStep(GameWorld world) {
        stepTowards(world, world.getPlayer().getPosition());
    }

    private void stepTowards(GameWorld world, Position target) {
        Position next = Pathfinder.firstStep(world.getCurrentMap(), position, target, p -> world.canEnemyEnter(p, this));
        if (next != null && world.canEnemyEnter(next, this)) {
            Direction d = position.directionTo(next);
            if (d != null) direction = d;
            world.moveEnemy(this, next);
        }
    }

    @Override
    public char getSymbol() { return 'E'; }
}
