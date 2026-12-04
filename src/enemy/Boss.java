package enemy;

import common.BossState;
import common.Direction;
import common.Position;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import world.GameWorld;

public abstract class Boss extends Enemy {
    public static final double WARNING_DURATION = 1.0;
    public static final double COOLDOWN_DURATION = 5.0;
    public static final double VULNERABLE_DURATION = 4.0;
    public static final double SPEED = 1.0;

    protected final int maxHealth;
    protected int currentPhase = 1;
    protected Direction direction = Direction.DOWN;
    protected AttackPattern attackPattern;
    protected AttackPattern lastAttack;
    protected BossState state = BossState.IDLE;
    protected double attackCooldown;
    protected boolean vulnerable;
    private final Random random = new Random();
    private Set<Position> targetTiles = new LinkedHashSet<>();
    private boolean playerHitThisAttack;

    protected Boss(Position position, int maxHealth, int scoreValue) {
        super(position, maxHealth, SPEED, scoreValue);
        this.maxHealth = maxHealth;
    }

    protected abstract List<AttackPattern> availableAttacks();

    public abstract Boss getSuccessor();

    @Override
    public void update(GameWorld world, double dt) {
        if (!active) {
            return;
        }
        switch (state) {
            case IDLE:
                startAttack(world);
                break;
            case WARNING:
                attackCooldown -= dt;
                if (attackCooldown <= 0) {
                    state = BossState.ATTACKING;
                    attackCooldown = attackPattern.getDuration(currentPhase);
                    playerHitThisAttack = false;
                }
                break;
            case ATTACKING:
                attackCooldown -= dt;
                if (attackCooldown <= 0) {
                    finishAttack();
                }
                break;
            default:
                attackCooldown -= dt;
                if (vulnerable && attackCooldown <= COOLDOWN_DURATION - VULNERABLE_DURATION) {
                    vulnerable = false;
                }
                if (attackCooldown <= 0) {
                    vulnerable = false;
                    state = BossState.IDLE;
                } else {
                    wander(world, dt);
                }
                break;
        }
    }

    protected AttackPattern chooseAttack(GameWorld world) {
        List<AttackPattern> options = availableAttacks();
        List<AttackPattern> candidates = new ArrayList<>();
        for (AttackPattern pattern : options) {
            if (options.size() == 1 || pattern != lastAttack) {
                candidates.add(pattern);
            }
        }
        attackPattern = candidates.get(random.nextInt(candidates.size()));
        lastAttack = attackPattern;
        return attackPattern;
    }

    private void startAttack(GameWorld world) {
        chooseAttack(world);
        faceToward(world.getPlayer().getPosition());
        targetTiles = new LinkedHashSet<>(attackPattern.getTargetTiles(world, this));
        state = BossState.WARNING;
        attackCooldown = WARNING_DURATION;
        vulnerable = false;
    }

    private void finishAttack() {
        state = BossState.COOLDOWN;
        attackCooldown = COOLDOWN_DURATION;
        vulnerable = attackPattern.makesVulnerable();
        targetTiles = new LinkedHashSet<>();
    }

    private void wander(GameWorld world, double dt) {
        if (!readyToStep(dt)) {
            return;
        }
        Position step = nextStepToward(world, world.getPlayer().getPosition());
        if (step == null) {
            List<Position> options = new ArrayList<>();
            for (Direction d : Direction.values()) {
                Position next = position.translate(d);
                if (canStepOn(world, next)) {
                    options.add(next);
                }
            }
            if (options.isEmpty()) {
                return;
            }
            step = options.get(random.nextInt(options.size()));
        }
        faceToward(step);
        stepTo(world, step);
    }

    private void faceToward(Position target) {
        int dx = target.getX() - position.getX();
        int dy = target.getY() - position.getY();
        if (dx == 0 && dy == 0) {
            return;
        }
        if (Math.abs(dx) >= Math.abs(dy)) {
            direction = dx > 0 ? Direction.RIGHT : Direction.LEFT;
        } else {
            direction = dy > 0 ? Direction.DOWN : Direction.UP;
        }
    }

    @Override
    protected boolean canStepOn(GameWorld world, Position p) {
        return world.getCurrentMap().isInArena(p) && super.canStepOn(world, p);
    }

    @Override
    public boolean takeDamage(int amount, Object source) {
        if (!vulnerable) {
            return false;
        }
        boolean applied = super.takeDamage(amount, source);
        if (applied && active && currentPhase == 1 && health <= maxHealth / 2) {
            currentPhase = 2;
        }
        return applied;
    }

    public boolean isWarning() {
        return state == BossState.WARNING;
    }

    public boolean isAttackActive() {
        return state == BossState.ATTACKING;
    }

    public Set<Position> getTargetTiles() {
        return Collections.unmodifiableSet(targetTiles);
    }

    public boolean hasHitPlayer() {
        return playerHitThisAttack;
    }

    public void markPlayerHit() {
        playerHitThisAttack = true;
    }

    @Override
    public boolean isBoss() {
        return true;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public int getCurrentPhase() {
        return currentPhase;
    }

    public Direction getDirection() {
        return direction;
    }

    public AttackPattern getAttackPattern() {
        return attackPattern;
    }

    public BossState getState() {
        return state;
    }

    public double getAttackCooldown() {
        return attackCooldown;
    }

    public boolean isVulnerable() {
        return vulnerable;
    }

    @Override
    public char getSymbol() {
        return 'B';
    }
}
