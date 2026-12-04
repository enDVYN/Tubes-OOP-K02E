package powerup;

import common.Position;
import common.PowerUpType;
import player.Player;

public class RemoteDetonator extends AbstractPowerUp implements AbilityPowerUp {
    public RemoteDetonator(Position position) {
        super(position, PowerUpType.REMOTE_DETONATOR);
    }

    @Override
    public boolean applyTo(Player p) {
        return p.unlockRemote();
    }

    @Override
    public boolean isUnlockedFor(Player p) {
        return p.isRemoteUnlocked();
    }
}
