public class FireUp extends AbstractPowerUp implements StatPowerUp {
    public FireUp(Position position) {
        super(PowerUpType.FIRE_UP, position);
    }

    @Override
    public boolean applyTo(Player p) { return p.increaseBlastRange(); }

    @Override
    public int getMaxValue() { return Player.MAX_BLAST; }
}
