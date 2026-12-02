/** Base class of Normal Enemies and Bosses (F05.1). */
public abstract class Enemy extends Entity implements Damageable {
    protected int health;
    protected final double speed;
    protected final int scoreValue;

    protected Enemy(Position position, int maxHealth, double speed, int scoreValue) {
        super(position);
        this.health = maxHealth;
        this.speed = speed;
        this.scoreValue = scoreValue;
    }

    public abstract String getName();

    public abstract void update(GameWorld world, double dt);

    @Override
    public boolean takeDamage(int amount, Object source) {
        if (!active || amount <= 0) return false;
        health = Math.max(0, health - amount);
        if (health == 0) {
            active = false;
            return true;
        }
        return false;
    }

    public boolean moveTo(Position p) {
        if (p == null) return false;
        position = p;
        return true;
    }

    public boolean isBoss() { return false; }

    public int getHealth() { return health; }
    public double getSpeed() { return speed; }
    public int getScoreValue() { return scoreValue; }
}
