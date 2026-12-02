import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Base class of all bombs (F02). Subclasses set fuse, range and boss damage. */
public abstract class Bomb extends Entity {
    protected final BombType type;
    protected final Player owner;
    protected final double fuseTotal;
    protected double fuseTime;
    protected final int blastRange;
    private boolean detonationRequested;

    protected Bomb(BombType type, Position position, Player owner, double fuseTime, int blastRange) {
        super(position);
        this.type = type;
        this.owner = owner;
        this.fuseTotal = fuseTime;
        this.fuseTime = fuseTime;
        this.blastRange = blastRange;
    }

    public BombType getType() { return type; }
    public Player getOwner() { return owner; }
    public double getFuseTime() { return fuseTime; }
    public int getBlastRange() { return blastRange; }

    /** 0 when placed, 1 when about to explode. Remote bombs stay at 0. */
    public double getFuseProgress() {
        if (!usesFuse() || fuseTotal <= 0) return 0;
        return Math.min(1.0, Math.max(0.0, 1.0 - fuseTime / fuseTotal));
    }

    public void tick(double dt) {
        if (usesFuse()) fuseTime -= dt;
    }

    public boolean shouldExplode() {
        return active && (detonationRequested || (usesFuse() && fuseTime <= 0));
    }

    /** Used by remote detonation and by chain reactions. */
    public void requestDetonation() {
        detonationRequested = true;
    }

    public boolean usesFuse() { return true; }

    public int getBossDamage() { return 1; }

    public boolean canDestroyReinforced() { return false; }

    /**
     * Builds the explosion: the bomb tile plus four arms up to blastRange (F03).
     * An arm stops at the map edge, at a tile that blocks explosions (closed gate),
     * or at a block. A block hit by the arm is not part of the explosion; if this bomb
     * can break it, it is returned in Explosion.getDestroyedBlocks().
     */
    public Explosion explode(GameWorld world) {
        deactivate();
        GameMap map = world.getCurrentMap();
        Set<Position> tiles = new LinkedHashSet<>();
        List<Block> destroyed = new ArrayList<>();
        tiles.add(position);
        for (Direction d : Direction.values()) {
            Position p = position;
            for (int i = 1; i <= blastRange; i++) {
                p = p.translate(d);
                if (!map.isInside(p)) break;
                Block block = world.getBlockAt(p);
                if (block != null) {
                    if (block.isDestroyedBy(this)) destroyed.add(block);
                    break;
                }
                if (map.getTile(p).blocksExplosion()) break;
                tiles.add(p);
            }
        }
        return new Explosion(position, tiles, destroyed, this);
    }
}
