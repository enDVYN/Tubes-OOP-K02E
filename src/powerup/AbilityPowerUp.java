package powerup;

import player.Player;

public interface AbilityPowerUp extends PowerUp {
    boolean isUnlockedFor(Player p);
}
