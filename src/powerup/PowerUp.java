package powerup;

import common.PowerUpType;
import player.Player;

public interface PowerUp {
    boolean applyTo(Player p);

    PowerUpType getType();

    char getSymbol();
}
