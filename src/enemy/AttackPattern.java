import java.util.Set;

/** One boss attack. Bosses pick a pattern at random and ask it which tiles to hit. */
public interface AttackPattern {
    String getName();

    boolean makesVulnerable();

    double getDuration(int phase);

    /** Called once when the warning starts; the result stays fixed until the attack ends. */
    Set<Position> getTargetTiles(GameWorld world, Boss boss);
}
