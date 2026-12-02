import java.util.List;

/** First Black Fortress boss: 4 health, 250 points; Altair appears after it is defeated. */
public class Cerberus extends Boss {
    private final List<AttackPattern> attacks = List.of(new MissileBarrage(), new LaserSweep());

    public Cerberus(Position position) {
        super(position, 4, 0.0, 250, Direction.DOWN);
    }

    @Override
    public String getName() { return "Cerberus"; }

    @Override
    protected List<AttackPattern> availableAttacks() { return attacks; }

    @Override
    public Boss getSuccessor() { return new Altair(position); }
}
