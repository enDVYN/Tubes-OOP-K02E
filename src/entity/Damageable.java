public interface Damageable {
    /** @return true if this damage removed the last life/health point. */
    boolean takeDamage(int amount, Object source);
}
