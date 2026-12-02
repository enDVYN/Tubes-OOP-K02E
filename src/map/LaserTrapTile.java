/**
 * Laser Trap (L). Walkable and does not stop explosions (F03 #14).
 * While active it hurts a player standing on it once per active period.
 */
public class LaserTrapTile extends Tile {
    private LaserState state = LaserState.ACTIVE;

    public LaserTrapTile(Position position) {
        super(position);
    }

    @Override
    public boolean isWalkable() { return true; }

    @Override
    public boolean blocksExplosion() { return false; }

    @Override
    public boolean isHazardActive() { return state == LaserState.ACTIVE; }

    public LaserState getState() { return state; }

    public void activate() { state = LaserState.ACTIVE; }

    public void deactivate() { state = LaserState.OFF; }

    public void warn() {
        if (state == LaserState.OFF) state = LaserState.WARNING;
    }

    @Override
    public char getSymbol() { return 'L'; }
}
