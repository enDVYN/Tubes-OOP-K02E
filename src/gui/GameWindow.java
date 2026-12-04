package gui;

import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class GameWindow extends JFrame {
    private GameWindow(Assets assets, String mapFile) {
        super("Nangor Blast - Black Fortress");
        GamePanel panel = new GamePanel(assets, mapFile);
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        double ratio = Math.min(1.0, Math.min((screen.width - 40) / (double) GamePanel.WIDTH,
                (screen.height - 60) / (double) GamePanel.HEIGHT));
        panel.setPreferredSize(new Dimension((int) (GamePanel.WIDTH * ratio), (int) (GamePanel.HEIGHT * ratio)));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        BufferedImage icon = assets.get("bomb_normal");
        if (icon != null) {
            setIconImage(icon);
        }
        setContentPane(panel);
        setMinimumSize(new Dimension(640, 400));
        pack();
        setLocationRelativeTo(null);
        panel.requestFocusInWindow();
    }

    public static void launch(String mapFile, String assetDir) {
        SwingUtilities.invokeLater(() -> {
            try {
                Assets assets = new Assets(assetDir);
                GameWindow window = new GameWindow(assets, mapFile);
                window.setVisible(true);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null, "Aset GUI gagal dimuat: " + e.getMessage(),
                        "Nangor Blast", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
