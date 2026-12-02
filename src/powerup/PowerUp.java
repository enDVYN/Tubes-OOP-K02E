public interface PowerUp {
    /** @return true if the power-up changed the player (false when already at max). */
    boolean applyTo(Player p);

    PowerUpType getType();

    char getSymbol();
}
