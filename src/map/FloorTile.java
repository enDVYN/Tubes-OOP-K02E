public class FloorTile extends Tile {
    public FloorTile(Position position) {
        super(position);
    }

    @Override
    public boolean isWalkable() { return true; }

    @Override
    public char getSymbol() { return '.'; }
}
