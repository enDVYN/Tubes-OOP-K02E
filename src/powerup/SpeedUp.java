package powerup;

import common.Position;
import common.PowerUpType;
import player.Player;

public class SpeedUp extends AbstractPowerUp implements StatPowerUp {
    public static final int MAX_BONUS_PERCENT = 100;

    public SpeedUp(Position position) {
        super(position, PowerUpType.SPEED_UP);
    }

    @Override
    public boolean applyTo(Player p) {
        return p.increaseSpeed();
    }

    @Override
    public int getMaxValue() {
        return MAX_BONUS_PERCENT;
    }
}
