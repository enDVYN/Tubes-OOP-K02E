import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Draws every frame into a fixed 1280x720 image, then scales that image into the
 * window with black bars to keep 16:9. A Swing Timer (~60 FPS) drives update + repaint,
 * so all drawing happens on the EDT.
 */
public final class GameCanvas extends JPanel {
    private static final long serialVersionUID = 1L;
    public static final int W = 1280;
    public static final int H = 720;

    private final transient ScreenManager screens;
    private final transient InputState input;
    private final transient Sfx sfx;
    private final transient BufferedImage frame = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
    private final Timer timer;
    private long last;
    private double scale = 1;
    private int offX;
    private int offY;

    public GameCanvas(ScreenManager screens, InputState input, Sfx sfx) {
        this.screens = screens;
        this.input = input;
        this.sfx = sfx;
        setPreferredSize(new Dimension(W, H));
        setBackground(Color.BLACK);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        setDoubleBuffered(true);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_F12) {
                    saveScreenshot();
                    return;
                }
                if (e.getKeyCode() == KeyEvent.VK_M) {
                    sfx.toggleMute();
                    return;
                }
                input.keyPressed(e.getKeyCode());
                screens.keyPressed(e);
            }

            @Override
            public void keyReleased(KeyEvent e) {
                input.keyReleased(e.getKeyCode());
                screens.keyReleased(e);
            }
        });
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) { screens.mouseMoved(lx(e), ly(e)); }

            @Override
            public void mouseDragged(MouseEvent e) { screens.mouseMoved(lx(e), ly(e)); }

            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                screens.mousePressed(lx(e), ly(e));
            }

            @Override
            public void mouseReleased(MouseEvent e) { screens.mouseReleased(lx(e), ly(e)); }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                input.clear();
                screens.focusLost();
            }
        });
        timer = new Timer(15, e -> tick());
        timer.setCoalesce(true);
    }

    public void start() {
        last = System.nanoTime();
        timer.start();
    }

    public void stop() { timer.stop(); }

    public BufferedImage getFrame() { return frame; }

    /** F12: saves the current 1280x720 frame to design/screenshots/ (for the booklet). */
    private void saveScreenshot() {
        try {
            File dir = new File("design/screenshots");
            dir.mkdirs();
            String name = "shot_" + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS").format(new Date()) + ".png";
            ImageIO.write(frame, "png", new File(dir, name));
            System.out.println("[GameCanvas] saved design/screenshots/" + name);
        } catch (IOException ex) {
            System.err.println("[GameCanvas] screenshot failed: " + ex.getMessage());
        }
    }

    private void tick() {
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - last) / 1e9);
        last = now;
        screens.update(dt);
        repaint();
        Toolkit.getDefaultToolkit().sync();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D fg = frame.createGraphics();
        fg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        fg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        fg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        fg.setColor(Color.BLACK);
        fg.fillRect(0, 0, W, H);
        screens.render(fg);
        fg.dispose();

        scale = Math.min(getWidth() / (double) W, getHeight() / (double) H);
        int w = (int) Math.round(W * scale);
        int h = (int) Math.round(H * scale);
        offX = (getWidth() - w) / 2;
        offY = (getHeight() - h) / 2;
        Graphics2D g = (Graphics2D) g0;
        boolean whole = Math.abs(scale - Math.round(scale)) < 1e-6;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, whole
                ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(frame, offX, offY, w, h, null);
    }

    private int lx(MouseEvent e) { return (int) ((e.getX() - offX) / scale); }

    private int ly(MouseEvent e) { return (int) ((e.getY() - offY) / scale); }
}
