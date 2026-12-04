package map;

import common.Position;

public class LaserTrapTile extends Tile {
    private boolean laserActive;
    private boolean warning;
    private boolean playerHit;

    public LaserTrapTile(Position position) {
        super(position);
        this.laserActive = true;
    }

    @Override
    public boolean isHazardActive() {
        return laserActive;
    }

    public void activate() {
        laserActive = true;
        warning = false;
        playerHit = false;
    }

    public void deactivate() {
        laserActive = false;
        warning = false;
    }

    public void setWarning(boolean warning) {
        this.warning = warning;
    }

    public boolean isWarning() {
        return warning;
    }

    public boolean hasHitPlayer() {
        return playerHit;
    }

    public void markPlayerHit() {
        playerHit = true;
    }

    @Override
    public char getSymbol() {
        if (warning) {
            return '!';
        }
        return laserActive ? 'L' : 'l';
    }
}
