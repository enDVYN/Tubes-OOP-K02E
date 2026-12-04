package bomb;

import common.BombType;
import common.Position;
import player.Player;

public class NormalBomb extends Bomb {
    public static final double FUSE = 3.0;

    public NormalBomb(Position position, Player owner) {
        super(position, owner, BombType.NORMAL, FUSE, owner.getBlastRange());
    }
}
