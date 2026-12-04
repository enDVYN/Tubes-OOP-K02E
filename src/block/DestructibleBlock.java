package block;

import bomb.Bomb;
import common.Position;
import common.PowerUpType;
import java.util.Random;
import powerup.AbstractPowerUp;

public class DestructibleBlock extends Block {
    public static final double DROP_CHANCE = 0.30;
    private static final Random RANDOM = new Random();

    private final PowerUpType hiddenPowerUp;

    public DestructibleBlock(Position position) {
        this(position, null);
    }

    public DestructibleBlock(Position position, PowerUpType hiddenPowerUp) {
        super(position);
        this.hiddenPowerUp = hiddenPowerUp;
    }

    @Override
    public boolean isDestroyedBy(Bomb bomb) {
        return true;
    }

    public AbstractPowerUp dropPowerUp() {
        if (hiddenPowerUp != null) {
            return AbstractPowerUp.create(hiddenPowerUp, position);
        }
        if (RANDOM.nextDouble() < DROP_CHANCE) {
            PowerUpType[] types = PowerUpType.values();
            return AbstractPowerUp.create(types[RANDOM.nextInt(types.length)], position);
        }
        return null;
    }

    public PowerUpType getHiddenPowerUp() {
        return hiddenPowerUp;
    }

    @Override
    public char getSymbol() {
        return 'D';
    }
}
