public class PumpedBomb extends Bomb {
    public static final double FUSE = 4.5;
    public static final int BONUS_RANGE = 2;
    public static final int MAX_RANGE = 7;

    public PumpedBomb(Position p, Player owner) {
        super(BombType.PUMPED, p, owner, FUSE, Math.min(MAX_RANGE, owner.getBlastRange() + BONUS_RANGE));
    }

    @Override
    public int getBossDamage() { return 2; }

    @Override
    public boolean canDestroyReinforced() { return true; }

    @Override
    public char getSymbol() { return 'O'; }
}
