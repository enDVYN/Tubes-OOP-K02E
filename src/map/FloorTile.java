package map;

import common.Position;

public class FloorTile extends Tile {
    public FloorTile(Position position) {
        super(position);
    }

    @Override
    public char getSymbol() {
        return '.';
    }
}
