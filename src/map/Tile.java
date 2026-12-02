/** One cell of the map floor. Blocks are separate entities that sit on top of a tile. */
public abstract class Tile {
    protected final Position position;

    protected Tile(Position position) {
        this.position = position;
    }

    public Position getPosition() { return position; }

    public abstract boolean isWalkable();

    public boolean blocksExplosion() {
        return !isWalkable();
    }

    /** True when standing here hurts the player (an active laser). */
    public boolean isHazardActive() {
        return false;
    }

    public void onPlayerEnter(GameWorld world) {
    }

    public abstract char getSymbol();
}
