import java.util.List;

/** Second boss: 4 health, 250 points. Phase 2 only uses X-Beam. */
public class Altair extends Boss {
    private final VegaBeam vegaBeam = new VegaBeam();
    private final XBeam xBeam = new XBeam();
    private final List<AttackPattern> phaseOne = List.of(vegaBeam, xBeam);
    private final List<AttackPattern> phaseTwo = List.of(xBeam);

    public Altair(Position position) {
        super(position, 4, 0.0, 250, Direction.DOWN);
    }

    @Override
    public String getName() { return "Altair"; }

    @Override
    protected List<AttackPattern> availableAttacks() {
        return currentPhase == 2 ? phaseTwo : phaseOne;
    }

    @Override
    public Boss getSuccessor() { return null; }
}
