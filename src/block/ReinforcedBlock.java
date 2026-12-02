/** Only a bomb that can destroy reinforced blocks (Pumped Bomb) breaks it. */
public class ReinforcedBlock extends Block {
    public ReinforcedBlock(Position position) {
        super(position);
    }

    @Override
    public boolean isDestroyedBy(Bomb b) { return b.canDestroyReinforced(); }

    @Override
    public char getSymbol() { return 'R'; }
}
