package powerup;

import common.Position;
import common.PowerUpType;
import player.Player;

public class BombUp extends AbstractPowerUp implements StatPowerUp {
    public BombUp(Position position) {
        super(position, PowerUpType.BOMB_UP);
    }

    @Override
    public boolean applyTo(Player p) {
        return p.increaseBombCapacity();
    }

    @Override
    public int getMaxValue() {
        return Player.MAX_BOMB;
    }
}
