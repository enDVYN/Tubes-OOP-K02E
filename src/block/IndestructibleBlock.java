package block;

import bomb.Bomb;
import common.Position;

public class IndestructibleBlock extends Block {
    public IndestructibleBlock(Position position) {
        super(position);
    }

    @Override
    public boolean isDestroyedBy(Bomb bomb) {
        return false;
    }

    @Override
    public char getSymbol() {
        return '#';
    }
}
