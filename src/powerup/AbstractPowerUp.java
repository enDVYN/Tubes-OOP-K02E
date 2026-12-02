/** A power-up lying on the map. Explosions do not destroy it (F03 #3). */
public abstract class AbstractPowerUp extends Entity implements PowerUp {
    protected final PowerUpType type;

    protected AbstractPowerUp(PowerUpType type, Position position) {
        super(position);
        this.type = type;
    }

    /** Factory: builds the right subclass for a power-up type. */
    public static AbstractPowerUp create(PowerUpType type, Position position) {
        return switch (type) {
            case BOMB_UP -> new BombUp(position);
            case FIRE_UP -> new FireUp(position);
            case SPEED_UP -> new SpeedUp(position);
            case REMOTE_DETONATOR -> new RemoteDetonator(position);
            case HEART -> new Heart(position);
        };
    }

    @Override
    public PowerUpType getType() { return type; }

    @Override
    public char getSymbol() { return type.getSymbol(); }
}
