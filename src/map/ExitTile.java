/** Exit door. Reaching it only wins once every enemy and boss is defeated (F09.4). */
public class ExitTile extends Tile {
    public ExitTile(Position position) {
        super(position);
    }

    @Override
    public boolean isWalkable() { return true; }

    @Override
    public void onPlayerEnter(GameWorld world) {
        world.checkWin();
    }

    @Override
    public char getSymbol() { return 'X'; }
}
