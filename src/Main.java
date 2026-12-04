import controller.GameController;
import controller.Menu;
import controller.TerminalMode;
import gui.GameWindow;
import java.awt.GraphicsEnvironment;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import view.ConsoleView;

public class Main {
    private static final String DEFAULT_MAP = "config/black_fortress.map";
    private static final String ASSET_DIR = "design";

    public static void main(String[] args) {
        boolean gui = false;
        String mapFile = DEFAULT_MAP;
        for (String arg : args) {
            if (arg.equals("--gui")) {
                gui = true;
            } else {
                mapFile = arg;
            }
        }

        if (gui && !GraphicsEnvironment.isHeadless()) {
            GameWindow.launch(mapFile, ASSET_DIR);
            return;
        }

        if (gui) {
            System.out.println("Layar grafis tidak tersedia, menjalankan versi CLI.");
        }
        
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        TerminalMode terminal = new TerminalMode();
        GameController controller = new GameController(new ConsoleView(terminal));
        new Menu(in, controller, terminal, mapFile).run();
    }
}
