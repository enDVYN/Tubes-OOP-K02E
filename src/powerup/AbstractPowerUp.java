package powerup;

import common.Position;
import common.PowerUpType;
import entity.Entity;

public abstract class AbstractPowerUp extends Entity implements PowerUp {
    protected final PowerUpType type;

    protected AbstractPowerUp(Position position, PowerUpType type) {
        super(position);
        this.type = type;
    }

    public static AbstractPowerUp create(PowerUpType type, Position position) {
        switch (type) {
            case BOMB_UP:
                return new BombUp(position);
            case FIRE_UP:
                return new FireUp(position);
            case SPEED_UP:
                return new SpeedUp(position);
            case REMOTE_DETONATOR:
                return new RemoteDetonator(position);
            default:
                return new Heart(position);
        }
    }

    @Override
    public PowerUpType getType() {
        return type;
    }

    @Override
    public char getSymbol() {
        return type.getSymbol();
    }
}
