/**
 * Gate (G = closed, g = open). A gate asked to close keeps a pending flag and only
 * closes once nothing stands on it; GameWorld checks that every tick.
 */
public class GateTile extends Tile {
    private boolean open;
    private boolean closePending;

    public GateTile(Position position, boolean open) {
        super(position);
        this.open = open;
    }

    @Override
    public boolean isWalkable() { return open; }

    @Override
    public boolean blocksExplosion() { return !open; }

    public boolean isOpen() { return open; }
    public boolean isClosePending() { return closePending; }

    public void open() {
        open = true;
        closePending = false;
    }

    public void requestClose() {
        if (open) closePending = true;
    }

    public void closeNow() {
        open = false;
        closePending = false;
    }

    @Override
    public char getSymbol() { return open ? 'g' : 'G'; }
}
