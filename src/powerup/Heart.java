public class Heart extends AbstractPowerUp implements StatPowerUp {
    public Heart(Position position) {
        super(PowerUpType.HEART, position);
    }

    @Override
    public boolean applyTo(Player p) { return p.addLife(); }

    @Override
    public int getMaxValue() { return Player.MAX_LIVES; }
}
