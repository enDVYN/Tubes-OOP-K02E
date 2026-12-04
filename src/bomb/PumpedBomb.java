package bomb;

import common.BombType;
import common.Position;
import player.Player;

public class PumpedBomb extends Bomb {
    public static final double FUSE = 4.5;
    public static final int EXTRA_RANGE = 2;
    public static final int MAX_RANGE = 7;

    public PumpedBomb(Position position, Player owner) {
        super(position, owner, BombType.PUMPED, FUSE, Math.min(owner.getBlastRange() + EXTRA_RANGE, MAX_RANGE));
    }

    @Override
    public int getBossDamage() {
        return 2;
    }

    @Override
    public boolean canDestroyReinforced() {
        return true;
    }

    @Override
    public char getSymbol() {
        return 'O';
    }
}
