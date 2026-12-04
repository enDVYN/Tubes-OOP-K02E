package map;

import world.GameWorld;

public class SecuritySystem {
    public static final double DURATION = 6.0;
    public static final double WARNING_AT = 5.0;

    private double remaining;

    public void onSwitchActivated(GameMap map) {
        remaining = DURATION;
        for (GateTile gate : map.getTilesOfType(GateTile.class)) {
            gate.open();
        }
        for (LaserTrapTile laser : map.getTilesOfType(LaserTrapTile.class)) {
            laser.deactivate();
        }
    }

    public void update(GameWorld world, double dt) {
        GameMap map = world.getCurrentMap();
        if (remaining > 0) {
            remaining -= dt;
            if (remaining <= 0) {
                remaining = 0;
                for (LaserTrapTile laser : map.getTilesOfType(LaserTrapTile.class)) {
                    laser.activate();
                }
                for (GateTile gate : map.getTilesOfType(GateTile.class)) {
                    gate.requestClose();
                }
            } else if (DURATION - remaining >= WARNING_AT) {
                for (LaserTrapTile laser : map.getTilesOfType(LaserTrapTile.class)) {
                    laser.setWarning(true);
                }
            }
        }
        for (GateTile gate : map.getTilesOfType(GateTile.class)) {
            if (gate.isClosePending()) {
                gate.tryClose(world.isOccupied(gate.getPosition()));
            }
        }
    }

    public boolean isActive() {
        return remaining > 0;
    }

    public boolean isWarning() {
        return remaining > 0 && DURATION - remaining >= WARNING_AT;
    }

    public double getRemaining() {
        return remaining;
    }
}
