import java.util.concurrent.atomic.AtomicInteger;

/** Base class for every object that lives on the map. */
public abstract class Entity {
    private static final AtomicInteger NEXT_ID = new AtomicInteger(1);

    private final int id = NEXT_ID.getAndIncrement();
    protected Position position;
    protected boolean active = true;

    protected Entity(Position position) {
        this.position = position;
    }

    /** Stable id, used by the GUI to follow an object between snapshots. */
    public int getId() { return id; }
    public Position getPosition() { return position; }
    public boolean isActive() { return active; }

    public void deactivate() {
        active = false;
    }

    public abstract char getSymbol();
}
