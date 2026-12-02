/** No fuse: explodes only when the player detonates it (F02.2.3). */
public class RemoteBomb extends Bomb {
    public RemoteBomb(Position p, Player owner) {
        super(BombType.REMOTE, p, owner, 0, owner.getBlastRange());
    }

    @Override
    public boolean usesFuse() { return false; }

    @Override
    public char getSymbol() { return '@'; }
}
