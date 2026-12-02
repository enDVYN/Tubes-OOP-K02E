/**
 * Smooth position of one entity, in tile units. When the model moves an entity one
 * tile, the drawing slides there over {@code duration} seconds instead of jumping.
 */
public final class Motion {
    private double x;
    private double y;
    private double fromX;
    private double fromY;
    private double toX;
    private double toY;
    private double t = 1;
    private double duration = 0.15;
    private boolean started;
    private double walkTime;

    public void follow(Position p, double stepDuration) {
        if (!started) {
            x = fromX = toX = p.getX();
            y = fromY = toY = p.getY();
            started = true;
            return;
        }
        if (p.getX() == toX && p.getY() == toY) return;
        double dist = Math.abs(p.getX() - x) + Math.abs(p.getY() - y);
        if (dist > 1.6) {          // respawn or teleport: no slide
            x = fromX = toX = p.getX();
            y = fromY = toY = p.getY();
            t = 1;
            return;
        }
        fromX = x;
        fromY = y;
        toX = p.getX();
        toY = p.getY();
        duration = Math.max(0.05, stepDuration);
        t = 0;
    }

    public void update(double dt) {
        if (t < 1) {
            t = Math.min(1, t + dt / duration);
            double e = Easing.inOutSine(t);
            x = Easing.lerp(fromX, toX, e);
            y = Easing.lerp(fromY, toY, e);
            walkTime += dt;
        }
    }

    public double x() { return x; }
    public double y() { return y; }
    public boolean isMoving() { return t < 1; }

    /** Small hop while walking (pixels, negative = up). */
    public double bob() { return isMoving() ? -Math.abs(Math.sin(t * Math.PI)) * 5 : 0; }

    /** Horizontal squash/stretch factor while walking. */
    public double squash() { return isMoving() ? 1 + 0.06 * Math.sin(t * Math.PI) : 1; }

    public double walkTime() { return walkTime; }
}
