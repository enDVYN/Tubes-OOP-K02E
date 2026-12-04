package enemy;

import common.Direction;
import common.Position;
import entity.Damageable;
import entity.Entity;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import world.GameWorld;

public abstract class Enemy extends Entity implements Damageable {
    protected int health;
    protected double speed;
    protected final int scoreValue;
    private double stepProgress;

    protected Enemy(Position position, int health, double speed, int scoreValue) {
        super(position);
        this.health = health;
        this.speed = speed;
        this.scoreValue = scoreValue;
    }

    public abstract void update(GameWorld world, double dt);

    public abstract String getName();

    @Override
    public boolean takeDamage(int amount, Object source) {
        if (!active || amount <= 0) {
            return false;
        }
        health = Math.max(0, health - amount);
        if (health == 0) {
            deactivate();
        }
        return true;
    }

    public boolean moveTo(Position p) {
        if (p == null) {
            return false;
        }
        setPosition(p);
        return true;
    }

    protected boolean stepTo(GameWorld world, Position p) {
        if (p == null || !canStepOn(world, p)) {
            return false;
        }
        return moveTo(p);
    }

    protected boolean readyToStep(double dt) {
        stepProgress = Math.min(1.0, stepProgress + dt * speed);
        if (stepProgress >= 1.0) {
            stepProgress = 0;
            return true;
        }
        return false;
    }

    protected boolean canStepOn(GameWorld world, Position p) {
        return world.canEnemyEnter(p);
    }

    protected Position nextStepToward(GameWorld world, Position target) {
        if (position.equals(target)) {
            return null;
        }
        Map<Position, Position> parent = new HashMap<>();
        Deque<Position> queue = new ArrayDeque<>();
        parent.put(position, position);
        queue.add(position);
        while (!queue.isEmpty() && !parent.containsKey(target)) {
            Position current = queue.poll();
            for (Direction d : Direction.values()) {
                Position next = current.translate(d);
                if (!parent.containsKey(next) && canStepOn(world, next)) {
                    parent.put(next, current);
                    queue.add(next);
                }
            }
        }
        if (!parent.containsKey(target)) {
            return null;
        }
        Position step = target;
        while (!parent.get(step).equals(position)) {
            step = parent.get(step);
        }
        return step;
    }

    public boolean isBoss() {
        return false;
    }

    public int getHealth() {
        return health;
    }

    public double getSpeed() {
        return speed;
    }

    public int getScoreValue() {
        return scoreValue;
    }
}
