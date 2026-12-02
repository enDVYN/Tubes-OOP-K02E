/** A block blocks movement and explosions (F04). Subclasses decide which bombs break it. */
public abstract class Block extends Entity {
    protected Block(Position position) {
        super(position);
    }

    public abstract boolean isDestroyedBy(Bomb b);

    public void destroy() {
        deactivate();
    }
}
