/** +50% of the base speed per pickup, at most +100% (two levels). */
public class SpeedUp extends AbstractPowerUp implements StatPowerUp {
    public SpeedUp(Position position) {
        super(PowerUpType.SPEED_UP, position);
    }

    @Override
    public boolean applyTo(Player p) { return p.increaseSpeed(); }

    @Override
    public int getMaxValue() { return Player.MAX_SPEED_LEVEL; }
}
