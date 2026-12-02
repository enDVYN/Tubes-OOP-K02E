public class SwitchTile extends Tile {
    public SwitchTile(Position position) {
        super(position);
    }

    @Override
    public boolean isWalkable() { return true; }

    @Override
    public void onPlayerEnter(GameWorld world) {
        world.activateSwitch(position);
    }

    @Override
    public char getSymbol() { return 'S'; }
}
