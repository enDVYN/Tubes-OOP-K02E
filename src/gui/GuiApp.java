import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * TEMPORARY debug window for Phase B: draws the snapshot as coloured squares so the core
 * can be checked by eye. Replaced by the real GUI in Phase C.
 */
public final class GuiApp {
    private GuiApp() { }

    public static void launch(GameController controller) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Nangor Blast - core debug view");
            DebugPanel panel = new DebugPanel(controller);
            frame.add(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    controller.shutdown();
                    frame.dispose();
                    System.exit(0);
                }
            });
            frame.setVisible(true);
            panel.requestFocusInWindow();
            try {
                controller.startGame();
            } catch (InvalidMapException ex) {
                System.err.println(ex.getMessage());
            }
        });
    }

    private static final class DebugPanel extends JPanel {
        private static final int T = 48;
        private final transient GameController controller;

        DebugPanel(GameController controller) {
            this.controller = controller;
            setPreferredSize(new Dimension(14 * T, 10 * T + 60));
            setBackground(new Color(20, 22, 28));
            setFocusable(true);
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_UP -> controller.handleInput('w');
                        case KeyEvent.VK_DOWN -> controller.handleInput('s');
                        case KeyEvent.VK_LEFT -> controller.handleInput('a');
                        case KeyEvent.VK_RIGHT -> controller.handleInput('d');
                        case KeyEvent.VK_ESCAPE -> controller.handleInput('p');
                        default -> controller.handleInput(e.getKeyChar());
                    }
                }
            });
            new Timer(16, e -> repaint()).start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            GameSnapshot s = controller.getSnapshot();
            if (s.player() == null) return;
            for (int y = 0; y < s.height(); y++) {
                for (int x = 0; x < s.width(); x++) {
                    GameSnapshot.TileView t = s.tileAt(x, y);
                    g.setColor(switch (t.kind()) {
                        case FLOOR -> new Color(45, 48, 58);
                        case EXIT -> new Color(40, 160, 80);
                        case SWITCH -> new Color(40, 150, 170);
                        case GATE -> t.gateOpen() ? new Color(90, 90, 90) : new Color(160, 160, 160);
                        case LASER -> t.laser() == LaserState.ACTIVE ? Color.RED
                                : t.laser() == LaserState.WARNING ? Color.ORANGE : new Color(80, 40, 40);
                    });
                    g.fillRect(x * T, y * T, T - 1, T - 1);
                }
            }
            for (GameSnapshot.BlockView b : s.blocks()) {
                g.setColor(b.kind() == '#' ? new Color(70, 75, 90) : new Color(150, 95, 45));
                g.fillRect(b.position().getX() * T, b.position().getY() * T, T - 1, T - 1);
            }
            g.setColor(Color.MAGENTA);
            for (GameSnapshot.PowerUpView p : s.powerUps()) g.fillOval(p.position().getX() * T + 14, p.position().getY() * T + 14, 20, 20);
            g.setColor(Color.BLACK);
            for (GameSnapshot.BombView b : s.bombs()) g.fillOval(b.position().getX() * T + 8, b.position().getY() * T + 8, 32, 32);
            if (s.boss() != null) {
                g.setColor(new Color(255, 0, 0, 90));
                for (Position p : s.boss().targetTiles()) g.fillRect(p.getX() * T, p.getY() * T, T, T);
                g.setColor(s.boss().vulnerable() ? Color.YELLOW : new Color(170, 30, 170));
                g.fillRect(s.boss().position().getX() * T + 4, s.boss().position().getY() * T + 4, T - 8, T - 8);
            }
            g.setColor(Color.ORANGE);
            for (GameSnapshot.ExplosionView e : s.explosions()) {
                for (Position p : e.tiles()) g.fillRect(p.getX() * T + 6, p.getY() * T + 6, T - 12, T - 12);
            }
            for (GameSnapshot.EnemyView e : s.enemies()) {
                g.setColor(e.chasing() ? Color.RED : new Color(200, 60, 60));
                g.fillOval(e.position().getX() * T + 6, e.position().getY() * T + 6, T - 12, T - 12);
            }
            GameSnapshot.PlayerView p = s.player();
            g.setColor(p.invulnerable() ? Color.WHITE : Color.CYAN);
            g.fillOval(p.position().getX() * T + 8, p.position().getY() * T + 8, T - 16, T - 16);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 14));
            g.drawString("Lives " + p.lives() + "  Score " + s.score() + "  Time " + (int) s.timer() + "  "
                    + p.selectedBomb() + "  " + s.gameState() + "  " + s.message(), 8, 10 * T + 24);
            g.drawString("Debug view - real GUI comes in Phase C", 8, 10 * T + 46);
        }
    }
}
