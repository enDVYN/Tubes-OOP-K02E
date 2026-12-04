package enemy;

import common.Direction;
import common.Position;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import map.GameMap;
import world.GameWorld;

public abstract class NormalEnemy extends Enemy {
    public static final int SCORE = 100;

    protected List<Position> patrolRoute = new ArrayList<>();
    protected int routeIndex;
    private int routeStep = 1;

    protected NormalEnemy(Position position, double speed) {
        super(position, 1, speed, SCORE);
    }

    protected void patrolStep(GameWorld world) {
        buildRouteIfNeeded(world);
        int current = patrolRoute.indexOf(position);
        if (current < 0) {
            returnToRoute(world);
            return;
        }
        routeIndex = current;
        if (patrolRoute.size() < 2) {
            return;
        }
        int nextIndex = routeIndex + routeStep;
        if (nextIndex < 0 || nextIndex >= patrolRoute.size()) {
            routeStep = -routeStep;
            nextIndex = routeIndex + routeStep;
        }
        if (stepTo(world, patrolRoute.get(nextIndex))) {
            routeIndex = nextIndex;
        } else {
            routeStep = -routeStep;
        }
    }

    protected void chaseStep(GameWorld world) {
        stepTo(world, nextStepToward(world, world.getPlayer().getPosition()));
    }

    private void returnToRoute(GameWorld world) {
        List<Position> targets = new ArrayList<>(patrolRoute);
        targets.sort(Comparator.comparingInt(p -> p.distanceTo(position)));
        for (Position target : targets) {
            Position step = nextStepToward(world, target);
            if (step != null) {
                stepTo(world, step);
                return;
            }
        }
    }

    private void buildRouteIfNeeded(GameWorld world) {
        if (!patrolRoute.isEmpty()) {
            return;
        }
        List<Position> horizontal = buildLine(world, Direction.LEFT, Direction.RIGHT);
        List<Position> vertical = buildLine(world, Direction.UP, Direction.DOWN);
        patrolRoute = horizontal.size() >= vertical.size() ? horizontal : vertical;
        routeIndex = patrolRoute.indexOf(position);
    }

    private List<Position> buildLine(GameWorld world, Direction backward, Direction forward) {
        LinkedList<Position> line = new LinkedList<>();
        line.add(position);
        Position p = position.translate(backward);
        while (isOpen(world, p)) {
            line.addFirst(p);
            p = p.translate(backward);
        }
        p = position.translate(forward);
        while (isOpen(world, p)) {
            line.addLast(p);
            p = p.translate(forward);
        }
        return new ArrayList<>(line);
    }

    private boolean isOpen(GameWorld world, Position p) {
        GameMap map = world.getCurrentMap();
        return map.isInside(p) && map.getTile(p).isWalkable() && world.getBlockAt(p) == null;
    }

    public List<Position> getPatrolRoute() {
        return patrolRoute;
    }

    @Override
    public char getSymbol() {
        return 'E';
    }
}
