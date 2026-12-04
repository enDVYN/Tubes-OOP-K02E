package map;

import common.Position;
import world.GameWorld;

public abstract class Tile {
    protected final Position position;

    protected Tile(Position position) {
        this.position = position;
    }

    public Position getPosition() {
        return position;
    }

    public boolean isWalkable() {
        return true;
    }

    public boolean blocksExplosion() {
        return false;
    }

    public boolean isHazardActive() {
        return false;
    }

    public void onPlayerEnter(GameWorld world) {
    }

    public abstract char getSymbol();
}
