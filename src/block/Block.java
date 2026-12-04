package block;

import bomb.Bomb;
import common.Position;
import entity.Entity;

public abstract class Block extends Entity {
    protected Block(Position position) {
        super(position);
    }

    public abstract boolean isDestroyedBy(Bomb bomb);

    public void destroy() {
        deactivate();
    }
}
