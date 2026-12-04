package block;

import bomb.Bomb;
import common.Position;

public class ReinforcedBlock extends Block {
    public ReinforcedBlock(Position position) {
        super(position);
    }

    @Override
    public boolean isDestroyedBy(Bomb bomb) {
        return bomb.canDestroyReinforced();
    }

    @Override
    public char getSymbol() {
        return 'R';
    }
}
