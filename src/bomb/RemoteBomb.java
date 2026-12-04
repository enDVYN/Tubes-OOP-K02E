package bomb;

import common.BombType;
import common.Position;
import player.Player;

public class RemoteBomb extends Bomb {
    public RemoteBomb(Position position, Player owner) {
        super(position, owner, BombType.REMOTE, 0, owner.getBlastRange());
    }

    @Override
    public boolean usesFuse() {
        return false;
    }

    @Override
    public char getSymbol() {
        return 'Q';
    }
}
