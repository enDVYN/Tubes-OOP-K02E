package powerup;

import common.Position;
import common.PowerUpType;
import player.Player;

public class Heart extends AbstractPowerUp implements StatPowerUp {
    public Heart(Position position) {
        super(position, PowerUpType.HEART);
    }

    @Override
    public boolean applyTo(Player p) {
        return p.addLife();
    }

    @Override
    public int getMaxValue() {
        return Player.MAX_LIVES;
    }
}
