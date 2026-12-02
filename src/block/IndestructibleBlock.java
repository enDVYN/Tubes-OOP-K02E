public class IndestructibleBlock extends Block {
    public IndestructibleBlock(Position position) {
        super(position);
    }

    @Override
    public boolean isDestroyedBy(Bomb b) { return false; }

    @Override
    public char getSymbol() { return '#'; }
}
