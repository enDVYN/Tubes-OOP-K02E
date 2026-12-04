package map;

import common.Position;

public class GateTile extends Tile {
    private boolean open;
    private boolean closePending;

    public GateTile(Position position) {
        super(position);
        this.open = false;
        this.closePending = false;
    }

    @Override
    public boolean isWalkable() {
        return open;
    }

    @Override
    public boolean blocksExplosion() {
        return !open;
    }

    public void open() {
        open = true;
        closePending = false;
    }

    public void requestClose() {
        if (open) {
            closePending = true;
        }
    }

    public void tryClose(boolean occupied) {
        if (closePending && !occupied) {
            open = false;
            closePending = false;
        }
    }

    public boolean isOpen() {
        return open;
    }

    public boolean isClosePending() {
        return closePending;
    }

    @Override
    public char getSymbol() {
        return open ? 'g' : 'G';
    }
}
