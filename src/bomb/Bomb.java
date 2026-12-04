package bomb;

import common.BombType;
import common.Position;
import entity.Entity;
import player.Player;

public abstract class Bomb extends Entity {
    protected final BombType type;
    protected final Player owner;
    protected double fuseTime;
    protected final int blastRange;
    private boolean detonationRequested;

    protected Bomb(Position position, Player owner, BombType type, double fuseTime, int blastRange) {
        super(position);
        this.owner = owner;
        this.type = type;
        this.fuseTime = fuseTime;
        this.blastRange = blastRange;
    }

    public static Bomb create(BombType type, Position position, Player owner) {
        switch (type) {
            case PUMPED:
                return new PumpedBomb(position, owner);
            case REMOTE:
                return new RemoteBomb(position, owner);
            default:
                return new NormalBomb(position, owner);
        }
    }

    public void tick(double dt) {
        if (active && usesFuse()) {
            fuseTime = Math.max(0, fuseTime - dt);
        }
    }

    public boolean shouldExplode() {
        return active && (detonationRequested || (usesFuse() && fuseTime <= 0));
    }

    public void requestDetonation() {
        if (active) {
            detonationRequested = true;
        }
    }

    public Explosion explode() {
        if (!active) {
            throw new IllegalStateException("Bomb ini sudah meledak.");
        }
        deactivate();
        owner.onBombExploded();
        return new Explosion(position, blastRange, owner, this);
    }

    public boolean usesFuse() {
        return true;
    }

    public int getBossDamage() {
        return 1;
    }

    public boolean canDestroyReinforced() {
        return false;
    }

    public BombType getType() {
        return type;
    }

    public Player getOwner() {
        return owner;
    }

    public double getFuseTime() {
        return fuseTime;
    }

    public int getBlastRange() {
        return blastRange;
    }

    @Override
    public char getSymbol() {
        return 'o';
    }
}
