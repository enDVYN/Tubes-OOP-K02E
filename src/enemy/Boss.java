import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Shared state and attack timing for Black Fortress bosses. */
public abstract class Boss extends Enemy {
    public static final double WARNING_DURATION_SECONDS = 1.0;
    public static final double COOLDOWN_SECONDS = 5.0;
    public static final double VULNERABILITY_SECONDS = 4.0;

    protected final int maxHealth;
    protected int currentPhase = 1;
    protected Direction direction;
    protected AttackPattern attackPattern;
    protected AttackPattern lastAttack;
    protected BossState state;
    /** Remaining time in the current state, in seconds. */
    protected double stateTimer;
    protected boolean vulnerable;

    private final Random random = new Random();
    private Set<Position> targetTiles = Set.of();
    private boolean attackResolutionPending;

    protected Boss(Position position, int maxHealth, double speed, int scoreValue, Direction direction) {
        super(position, maxHealth, speed, scoreValue);
        if (maxHealth <= 0) throw new IllegalArgumentException("Boss max health must be positive.");
        this.maxHealth = maxHealth;
        this.direction = direction == null ? Direction.DOWN : direction;
        this.state = BossState.READY;
        this.stateTimer = 0.0;
    }

    protected abstract List<AttackPattern> availableAttacks();
    public abstract Boss getSuccessor();

    /** Chooses a random usable pattern and avoids repeating the previous one when possible. */
    protected AttackPattern chooseAttack(GameWorld world) {
        List<AttackPattern> options = availableAttacks();
        if (options == null || options.isEmpty()) {
            throw new IllegalStateException(getName() + " has no attack patterns configured.");
        }
        List<AttackPattern> candidates = options.stream()
                .filter(pattern -> options.size() == 1 || pattern != lastAttack)
                .toList();
        attackPattern = candidates.get(random.nextInt(candidates.size()));
        lastAttack = attackPattern;
        return attackPattern;
    }

    @Override
    public boolean takeDamage(int amount, Object source) {
        if (!vulnerable) return false;
        boolean defeated = super.takeDamage(amount, source);
        if (!defeated && health <= maxHealth / 2) currentPhase = 2;
        return defeated;
    }

    @Override
    public boolean isBoss() { return true; }
    public int getMaxHealth() { return maxHealth; }
    public int getCurrentPhase() { return currentPhase; }
    public Direction getDirection() { return direction; }
    public AttackPattern getAttackPattern() { return attackPattern; }
    public BossState getState() { return state; }
    public double getStateTimer() { return stateTimer; }
    public boolean isVulnerable() { return vulnerable; }

    /** Tiles fixed at the start of the warning, so the attack does not track a moving player. */
    public Set<Position> getTargetTiles() {
        return Collections.unmodifiableSet(targetTiles);
    }

    /** True while the warning tiles should be shown to the player. */
    public boolean isWarning() {
        return state == BossState.WARNING;
    }

    /** True while an attack's marked tiles are being resolved. */
    public boolean isAttackActive() {
        return state == BossState.ATTACKING;
    }

    /**
     * GameWorld should call this once per update. A true result means the attack has
     * just finished and its target tiles should be checked against the player.
     */
    public boolean consumeAttackResolution() {
        boolean result = attackResolutionPending;
        attackResolutionPending = false;
        return result;
    }

    protected void setVulnerable(boolean vulnerable) {
        this.vulnerable = vulnerable;
    }

    @Override
    public char getSymbol() { return 'B'; }

    /** Advances the warning, attack, cooldown, and vulnerability timers. */
    @Override
    public void update(GameWorld world, double dt) {
        if (!active) return;
        if (!Double.isFinite(dt) || dt < 0.0) {
            throw new IllegalArgumentException("dt must be a finite, non-negative number.");
        }
        if (dt == 0.0) return;

        // Consume large frame times across state transitions, while avoiding a zero-time loop.
        double remaining = dt;
        while (remaining > 0.0) {
            if (state == BossState.READY) {
                startAttack(world);
                continue;
            }

            double elapsed = Math.min(remaining, stateTimer);
            stateTimer -= elapsed;
            remaining -= elapsed;

            if (state == BossState.COOLDOWN && vulnerable) {
                // Vulnerability lasts for the first four seconds of a five-second cooldown.
                if (stateTimer <= COOLDOWN_SECONDS - VULNERABILITY_SECONDS) {
                    vulnerable = false;
                }
            }

            if (stateTimer > 0.0) continue;
            switch (state) {
                case WARNING -> {
                    state = BossState.ATTACKING;
                    stateTimer = attackPattern.getDuration(currentPhase);
                }
                case ATTACKING -> {
                    attackResolutionPending = true;
                    state = BossState.COOLDOWN;
                    stateTimer = COOLDOWN_SECONDS;
                    vulnerable = attackPattern.makesVulnerable();
                }
                case COOLDOWN -> {
                    vulnerable = false;
                    state = BossState.READY;
                }
                case READY -> { /* handled at the beginning of the loop */ }
            }
        }
    }

    private void startAttack(GameWorld world) {
        chooseAttack(world);
        Set<Position> markedTiles = attackPattern.getTargetTiles(world, this);
        if (markedTiles == null || markedTiles.isEmpty()) {
            throw new IllegalStateException(attackPattern.getName() + " returned no target tiles.");
        }
        targetTiles = new LinkedHashSet<>(markedTiles);
        state = BossState.WARNING;
        stateTimer = WARNING_DURATION_SECONDS;
        vulnerable = false;
    }
}