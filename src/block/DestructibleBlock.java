import java.util.Random;

/** Breaks under any bomb and may hide a power-up (30%, F06.3). */
public class DestructibleBlock extends Block {
    public static final double DROP_CHANCE = 0.30;

    private final PowerUpType hiddenPowerUp;

    public DestructibleBlock(Position position, PowerUpType hiddenPowerUp) {
        super(position);
        this.hiddenPowerUp = hiddenPowerUp;
    }

    /** Rolls the hidden power-up for one block: 30% chance, random type. */
    public static PowerUpType rollHiddenPowerUp(Random random) {
        if (random.nextDouble() >= DROP_CHANCE) return null;
        PowerUpType[] all = PowerUpType.values();
        return all[random.nextInt(all.length)];
    }

    public PowerUpType getHiddenPowerUp() { return hiddenPowerUp; }

    @Override
    public boolean isDestroyedBy(Bomb b) { return true; }

    /** @return the power-up that appears on this tile, or null. */
    public AbstractPowerUp dropPowerUp() {
        return hiddenPowerUp == null ? null : AbstractPowerUp.create(hiddenPowerUp, position);
    }

    @Override
    public char getSymbol() { return 'D'; }
}
