import java.awt.GraphicsEnvironment;

/** Entry point. `java -cp bin Main` opens the GUI; `java -cp bin Main --cli` plays in the terminal. */
public class Main {
    public static void main(String[] args) {
        boolean cli = args.length > 0 && args[0].equalsIgnoreCase("--cli");
        if (!cli && GraphicsEnvironment.isHeadless()) {
            System.out.println("No display found, starting the CLI version.");
            cli = true;
        }
        GameController controller = new GameController();
        if (cli) {
            new CliMenu(controller).run();
            System.exit(0);
        } else {
            GuiApp.launch(controller);
        }
    }
}
