/**
 * Black Fortress mechanism (F07.3.5): stepping on a Switch opens every gate and turns
 * the lasers off for 6 s. From second 5 the lasers warn; at 6 s they turn back on and
 * the gates start closing. Stepping on a Switch again restarts the 6 s.
 * Time only advances through update(dt), so pausing the game also pauses this timer.
 */
public class SecuritySystem {
    public static final double DURATION = 6.0;
    public static final double WARNING_AT = 5.0;

    private double remaining;
    private int laserPeriod = 1;

    public boolean isRunning() { return remaining > 0; }
    public double getRemaining() { return remaining; }
    public int getLaserPeriod() { return laserPeriod; }

    public boolean isWarning() {
        return remaining > 0 && DURATION - remaining >= WARNING_AT;
    }

    public void onSwitchActivated(GameMap map) {
        remaining = DURATION;
        for (GateTile g : map.getGates()) g.open();
        for (LaserTrapTile l : map.getLasers()) l.deactivate();
    }

    /** @return true on the tick the lasers switch back on. */
    public boolean update(GameMap map, double dt) {
        if (remaining <= 0) return false;
        remaining -= dt;
        if (remaining <= 0) {
            remaining = 0;
            laserPeriod++;
            for (LaserTrapTile l : map.getLasers()) l.activate();
            for (GateTile g : map.getGates()) g.requestClose();
            return true;
        }
        if (isWarning()) {
            for (LaserTrapTile l : map.getLasers()) l.warn();
        }
        return false;
    }
}
