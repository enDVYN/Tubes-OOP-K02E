public class NormalBomb extends Bomb {
    public static final double FUSE = 3.0;

    public NormalBomb(Position p, Player owner) {
        super(BombType.NORMAL, p, owner, FUSE, owner.getBlastRange());
    }

    @Override
    public char getSymbol() { return 'o'; }
}
