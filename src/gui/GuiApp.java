import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** Builds the window and starts the GUI on the Swing Event Dispatch Thread. */
public final class GuiApp {
    private GuiApp() { }

    public static void launch(GameController controller) {
        SwingUtilities.invokeLater(() -> {
            Assets assets = new Assets();
            ScreenManager screens = new ScreenManager();
            InputState input = new InputState();
            Sfx sfx = new Sfx();
            GuiContext ctx = new GuiContext(controller, assets, screens, input, sfx);
            GameCanvas canvas = new GameCanvas(screens, input, sfx);

            JFrame frame = new JFrame("Nangor Blast - Black Fortress");
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.add(canvas);
            frame.pack();
            frame.setMinimumSize(new Dimension(640, 400));
            frame.setLocationRelativeTo(null);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    canvas.stop();
                    controller.shutdown();
                    frame.dispose();
                    System.exit(0);
                }
            });
            screens.set(new TitleScreen(ctx));
            frame.setVisible(true);
            canvas.requestFocusInWindow();
            canvas.start();
        });
    }
}
