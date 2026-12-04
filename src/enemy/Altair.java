package enemy;

import common.Position;
import java.util.List;

public class Altair extends Boss {
    public static final int MAX_HEALTH = 4;
    public static final int SCORE = 250;

    private final AttackPattern vegaBeam = new VegaBeam();
    private final AttackPattern xBeam = new XBeam();

    public Altair(Position position) {
        super(position, MAX_HEALTH, SCORE);
    }

    @Override
    protected List<AttackPattern> availableAttacks() {
        if (currentPhase == 2) {
            return List.of(xBeam);
        }
        return List.of(vegaBeam, xBeam);
    }

    @Override
    public Boss getSuccessor() {
        return null;
    }

    @Override
    public String getName() {
        return "Altair";
    }
}
