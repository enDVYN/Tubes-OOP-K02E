package powerup;

import common.Position;
import common.PowerUpType;
import player.Player;

public class FireUp extends AbstractPowerUp implements StatPowerUp {
    public FireUp(Position position) {
        super(position, PowerUpType.FIRE_UP);
    }

    @Override
    public boolean applyTo(Player p) {
        return p.increaseBlastRange();
    }

    @Override
    public int getMaxValue() {
        return Player.MAX_BLAST;
    }
}
