/** Fixed positions of the game screen (1280x720 logical pixels). */
public final class Layout {
    private Layout() { }

    public static final int TILE = 64;
    public static final int HUD_H = 72;
    public static final int PANEL_W = 192;
    public static final int BOARD_X = PANEL_W;
    public static final int BOARD_Y = HUD_H + 4;
    public static final int BOARD_W = 14 * TILE;
    public static final int BOARD_H = 10 * TILE;
    public static final int RIGHT_X = BOARD_X + BOARD_W;

    public static double px(double tileX) { return BOARD_X + tileX * TILE; }

    public static double py(double tileY) { return BOARD_Y + tileY * TILE; }
}
