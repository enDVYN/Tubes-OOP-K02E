/** Easing curves for tweens. Input and output are 0..1. */
public final class Easing {
    private Easing() { }

    public static double clamp(double t) { return Math.max(0, Math.min(1, t)); }

    public static double outQuad(double t) {
        t = clamp(t);
        return 1 - (1 - t) * (1 - t);
    }

    public static double inOutSine(double t) {
        t = clamp(t);
        return -(Math.cos(Math.PI * t) - 1) / 2;
    }

    public static double outBack(double t) {
        t = clamp(t);
        double c1 = 1.70158;
        double c3 = c1 + 1;
        return 1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2);
    }

    public static double outCubic(double t) {
        t = clamp(t);
        return 1 - Math.pow(1 - t, 3);
    }

    public static double lerp(double a, double b, double t) { return a + (b - a) * t; }
}
