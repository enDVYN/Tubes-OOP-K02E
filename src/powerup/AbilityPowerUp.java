/** A power-up that unlocks a new ability. */
public interface AbilityPowerUp extends PowerUp {
    boolean isUnlockedFor(Player p);
}
