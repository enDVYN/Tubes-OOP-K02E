import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Fire that stays on its tiles for 0.5 s (F03). Each target is hurt at most once. */
public class Explosion extends Entity {
    public static final double DURATION = 0.5;

    private final int blastRange;
    private final double duration = DURATION;
    private double remaining = DURATION;
    private final Player owner;
    private final BombType bombType;
    private final int bossDamage;
    private final Set<Position> tiles;
    private final List<Block> destroyedBlocks;
    private final Set<Object> alreadyHit = Collections.newSetFromMap(new IdentityHashMap<>());

    public Explosion(Position origin, Set<Position> tiles, List<Block> destroyedBlocks, Bomb source) {
        super(origin);
        this.tiles = Collections.unmodifiableSet(new LinkedHashSet<>(tiles));
        this.destroyedBlocks = List.copyOf(destroyedBlocks);
        this.owner = source.getOwner();
        this.bombType = source.getType();
        this.bossDamage = source.getBossDamage();
        this.blastRange = source.getBlastRange();
    }

    public void tick(double dt) {
        remaining -= dt;
        if (remaining <= 0) deactivate();
    }

    public boolean covers(Position p) { return tiles.contains(p); }

    /** @return true the first time a target is hit by this explosion. */
    public boolean markHit(Object target) { return alreadyHit.add(target); }

    public Set<Position> getTiles() { return tiles; }
    public List<Block> getDestroyedBlocks() { return destroyedBlocks; }
    public Position getOrigin() { return position; }
    public Player getOwner() { return owner; }
    public BombType getBombType() { return bombType; }
    public int getBossDamage() { return bossDamage; }
    public int getBlastRange() { return blastRange; }

    /** 0 when it starts, 1 when it ends. */
    public double getProgress() {
        return Math.min(1.0, Math.max(0.0, 1.0 - remaining / duration));
    }

    @Override
    public char getSymbol() { return '*'; }
}
