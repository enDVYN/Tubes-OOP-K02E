package enemy;

import common.Position;
import java.util.List;

public class Cerberus extends Boss {
    public static final int MAX_HEALTH = 4;
    public static final int SCORE = 250;

    private final List<AttackPattern> attacks = List.of(new MissileBarrage(), new LaserSweep());

    public Cerberus(Position position) {
        super(position, MAX_HEALTH, SCORE);
    }

    @Override
    protected List<AttackPattern> availableAttacks() {
        return attacks;
    }

    @Override
    public Boss getSuccessor() {
        return new Altair(position);
    }

    @Override
    public String getName() {
        return "Cerberus";
    }
}
