package bomb;

import common.BombType;
import common.Position;
import entity.Entity;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import player.Player;

public class Explosion extends Entity {
    public static final double DURATION = 0.5;

    private final int blastRange;
    private double duration;
    private final Player owner;
    private final BombType bombType;
    private final int bossDamage;
    private final Set<Position> tiles = new LinkedHashSet<>();
    private final Set<Object> hitTargets = new HashSet<>();

    public Explosion(Position center, int blastRange, Player owner, Bomb source) {
        super(center);
        this.blastRange = blastRange;
        this.duration = DURATION;
        this.owner = owner;
        this.bombType = source.getType();
        this.bossDamage = source.getBossDamage();
    }

    public void addTile(Position p) {
        tiles.add(p);
    }

    public void tick(double dt) {
        duration -= dt;
        if (duration <= 0) {
            deactivate();
        }
    }

    public boolean covers(Position p) {
        return active && tiles.contains(p);
    }

    public boolean hasHit(Object target) {
        return hitTargets.contains(target);
    }

    public void markHit(Object target) {
        hitTargets.add(target);
    }

    public Set<Position> getTiles() {
        return Collections.unmodifiableSet(tiles);
    }

    public int getBlastRange() {
        return blastRange;
    }

    public double getDuration() {
        return duration;
    }

    public Player getOwner() {
        return owner;
    }

    public BombType getBombType() {
        return bombType;
    }

    public int getBossDamage() {
        return bossDamage;
    }

    @Override
    public char getSymbol() {
        return '*';
    }
}
