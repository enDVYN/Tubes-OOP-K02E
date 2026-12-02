public class BombUp extends AbstractPowerUp implements StatPowerUp {
    public BombUp(Position position) {
        super(PowerUpType.BOMB_UP, position);
    }

    @Override
    public boolean applyTo(Player p) { return p.increaseBombCapacity(); }

    @Override
    public int getMaxValue() { return Player.MAX_BOMB; }
}
