/**
 * Shared objects for every screen plus the navigation between screens.
 * Screens receive this instead of creating each other's dependencies.
 */
public final class GuiContext {
    private final GameController controller;
    private final Assets assets;
    private final ScreenManager screens;
    private final InputState input;
    private final Sfx sfx;
    private String titleMessage = "";

    public GuiContext(GameController controller, Assets assets, ScreenManager screens, InputState input, Sfx sfx) {
        this.controller = controller;
        this.assets = assets;
        this.screens = screens;
        this.input = input;
        this.sfx = sfx;
    }

    public GameController controller() { return controller; }
    public Assets assets() { return assets; }
    public InputState input() { return input; }
    public Sfx sfx() { return sfx; }

    public void toTitle() {
        controller.backToMenu();
        screens.switchTo(new TitleScreen(this));
    }

    public void toHowToPlay() { screens.switchTo(new HowToPlayScreen(this)); }

    public void toGame() { screens.switchTo(new GameScreen(this)); }

    public void toResult(GameSnapshot finalSnapshot) { screens.switchTo(new ResultScreen(this, finalSnapshot)); }

    /** Shown once on the title screen, e.g. when the map file is invalid. */
    public void setTitleMessage(String msg) { titleMessage = msg == null ? "" : msg; }

    public String takeTitleMessage() {
        String m = titleMessage;
        titleMessage = "";
        return m;
    }

    public void exit() {
        controller.shutdown();
        System.exit(0);
    }
}
