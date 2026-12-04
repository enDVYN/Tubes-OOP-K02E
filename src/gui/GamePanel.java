package gui;

import common.GameState;
import controller.GameController;
import exception.InvalidMapException;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Timer;
import world.GameWorld;

public final class GamePanel extends JPanel implements KeyListener, ActionListener {
    public static final int WIDTH = 1280;
    public static final int HEIGHT = 720;

    private enum Screen {
        MENU,
        HOW_TO_PLAY,
        GAME,
        ERROR
    }

    private final GameController controller;
    private final String mapFile;
    private final GameScreen gameScreen;
    private final MenuScreen menuScreen;
    private final List<MenuButton> mainButtons = List.of(
            new MenuButton("start_game", 460, 400),
            new MenuButton("how_to_play", 460, 486),
            new MenuButton("exit", 460, 572));
    private final List<MenuButton> pauseButtons = List.of(
            new MenuButton("resume", 460, 280),
            new MenuButton("restart", 460, 366),
            new MenuButton("main_menu", 460, 452));
    private final List<MenuButton> resultButtons = List.of(
            new MenuButton("restart", 460, 390),
            new MenuButton("main_menu", 460, 476));
    private final MenuButton backButton = new MenuButton("back", 460, 640);
    private final MenuButton errorBackButton = new MenuButton("back", 460, 500);
    private final Deque<Character> heldDirections = new ArrayDeque<>();
    private final Timer timer = new Timer(16, this);
    private Screen screen = Screen.MENU;
    private List<MenuButton> lastButtons = List.of();
    private int selected;
    private String pressed;
    private String errorMessage = "";
    private double scale = 1;
    private double offsetX;
    private double offsetY;

    public GamePanel(Assets assets, String mapFile) {
        this.controller = new GameController(null);
        this.mapFile = mapFile;
        this.gameScreen = new GameScreen(assets);
        this.menuScreen = new MenuScreen(assets);
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        addKeyListener(this);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                hover(e);
            }

            @Override
            public void mousePressed(MouseEvent e) {
                MenuButton button = buttonAt(e);
                pressed = button == null ? null : button.getId();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                MenuButton button = buttonAt(e);
                String id = pressed;
                pressed = null;
                if (button != null && button.getId().equals(id)) {
                    activate(id);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                heldDirections.clear();
                controller.cancelMove();
            }
        });
        timer.start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (screen == Screen.GAME) {
            if (!controller.isRunning()) {
                controller.stopGame();
                showMenu();
            } else if (currentState() == GameState.PLAYING && !heldDirections.isEmpty()) {
                controller.handleInput(heldDirections.peekLast());
            }
        }
        repaint();
    }

    private GameState currentState() {
        GameWorld world = controller.getWorld();
        if (world == null) {
            return GameState.MENU;
        }
        synchronized (world) {
            return world.getGameState();
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        scale = Math.min(getWidth() / (double) WIDTH, getHeight() / (double) HEIGHT);
        offsetX = (getWidth() - WIDTH * scale) / 2;
        offsetY = (getHeight() - HEIGHT * scale) / 2;
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, getWidth(), getHeight());
        g.translate(offsetX, offsetY);
        g.scale(scale, scale);
        g.clipRect(0, 0, WIDTH, HEIGHT);
        renderFrame(g, System.nanoTime());
        g.dispose();
    }

    void renderFrame(Graphics2D g, long now) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        List<MenuButton> buttons = activeButtons();
        if (buttons != lastButtons) {
            lastButtons = buttons;
            selected = 0;
        }
        switch (screen) {
            case HOW_TO_PLAY:
                menuScreen.drawHowToPlay(g, backButton, pressed, now);
                break;
            case ERROR:
                menuScreen.drawError(g, errorMessage, errorBackButton, pressed, now);
                break;
            case GAME:
                drawGame(g, now);
                break;
            default:
                menuScreen.drawMainMenu(g, mainButtons, selected, pressed, now);
                break;
        }
    }

    private void drawGame(Graphics2D g, long now) {
        GameWorld world = controller.getWorld();
        if (world == null) {
            return;
        }
        GameState state;
        int score;
        String reason;
        synchronized (world) {
            gameScreen.draw(g, world, now);
            state = world.getGameState();
            score = world.getScore();
            if (state == GameState.WIN) {
                reason = "Bonus nyawa dan sisa waktu ditambahkan!";
            } else if (world.getPlayer().getLives() <= 0) {
                reason = "Nyawa habis";
            } else {
                reason = "Waktu habis";
            }
        }
        if (state == GameState.PAUSED) {
            menuScreen.drawPause(g, pauseButtons, selected, pressed, now);
        } else if (state == GameState.WIN || state == GameState.LOSE) {
            menuScreen.drawResult(g, state == GameState.WIN, score, reason, resultButtons, selected, pressed, now);
        }
    }

    private List<MenuButton> activeButtons() {
        switch (screen) {
            case MENU:
                return mainButtons;
            case HOW_TO_PLAY:
                return List.of(backButton);
            case ERROR:
                return List.of(errorBackButton);
            default:
                GameState state = currentState();
                if (state == GameState.PAUSED) {
                    return pauseButtons;
                }
                if (state == GameState.WIN || state == GameState.LOSE) {
                    return resultButtons;
                }
                return List.of();
        }
    }

    private void activate(String id) {
        switch (id) {
            case "start_game":
                startGame();
                break;
            case "how_to_play":
                screen = Screen.HOW_TO_PLAY;
                break;
            case "exit":
                System.exit(0);
                break;
            case "resume":
                controller.resumeGame();
                break;
            case "restart":
                controller.restartGame();
                gameScreen.reset(System.nanoTime());
                heldDirections.clear();
                break;
            case "main_menu":
                controller.stopGame();
                showMenu();
                break;
            default:
                showMenu();
                break;
        }
    }

    private void startGame() {
        try {
            controller.startGame(mapFile);
            gameScreen.reset(System.nanoTime());
            heldDirections.clear();
            screen = Screen.GAME;
        } catch (InvalidMapException e) {
            errorMessage = e.getMessage();
            screen = Screen.ERROR;
        }
    }

    private void showMenu() {
        heldDirections.clear();
        screen = Screen.MENU;
    }

    private void hover(MouseEvent e) {
        List<MenuButton> buttons = activeButtons();
        double x = (e.getX() - offsetX) / scale;
        double y = (e.getY() - offsetY) / scale;
        for (int i = 0; i < buttons.size(); i++) {
            if (buttons.get(i).contains(x, y)) {
                selected = i;
            }
        }
    }

    private MenuButton buttonAt(MouseEvent e) {
        double x = (e.getX() - offsetX) / scale;
        double y = (e.getY() - offsetY) / scale;
        for (MenuButton button : activeButtons()) {
            if (button.contains(x, y)) {
                return button;
            }
        }
        return null;
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (screen == Screen.GAME && currentState() == GameState.PLAYING) {
            handleGameKey(code);
            return;
        }
        List<MenuButton> buttons = activeButtons();
        if ((code == KeyEvent.VK_ESCAPE || code == KeyEvent.VK_P) && screen == Screen.GAME) {
            controller.resumeGame();
            return;
        }
        if (code == KeyEvent.VK_ESCAPE && screen != Screen.GAME && screen != Screen.MENU) {
            showMenu();
            return;
        }
        if (buttons.isEmpty()) {
            return;
        }
        if (code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
            selected = (selected - 1 + buttons.size()) % buttons.size();
        } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
            selected = (selected + 1) % buttons.size();
        } else if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
            activate(buttons.get(Math.min(selected, buttons.size() - 1)).getId());
        }
    }

    private void handleGameKey(int code) {
        Character direction = directionFor(code);
        if (direction != null) {
            heldDirections.remove(direction);
            heldDirections.addLast(direction);
            controller.handleInput(direction);
            return;
        }
        switch (code) {
            case KeyEvent.VK_SPACE:
            case KeyEvent.VK_B:
                controller.handleInput(' ');
                break;
            case KeyEvent.VK_1:
            case KeyEvent.VK_NUMPAD1:
                controller.handleInput('1');
                break;
            case KeyEvent.VK_2:
            case KeyEvent.VK_NUMPAD2:
                controller.handleInput('2');
                break;
            case KeyEvent.VK_3:
            case KeyEvent.VK_NUMPAD3:
                controller.handleInput('3');
                break;
            case KeyEvent.VK_N:
                controller.handleInput('n');
                break;
            case KeyEvent.VK_E:
                controller.handleInput('e');
                break;
            case KeyEvent.VK_R:
                controller.handleInput('r');
                break;
            case KeyEvent.VK_Q:
                controller.handleInput('q');
                break;
            case KeyEvent.VK_P:
            case KeyEvent.VK_ESCAPE:
                heldDirections.clear();
                controller.pauseGame();
                break;
            default:
                break;
        }
    }

    private Character directionFor(int code) {
        switch (code) {
            case KeyEvent.VK_W:
            case KeyEvent.VK_UP:
                return 'w';
            case KeyEvent.VK_A:
            case KeyEvent.VK_LEFT:
                return 'a';
            case KeyEvent.VK_S:
            case KeyEvent.VK_DOWN:
                return 's';
            case KeyEvent.VK_D:
            case KeyEvent.VK_RIGHT:
                return 'd';
            default:
                return null;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        Character direction = directionFor(e.getKeyCode());
        if (direction != null) {
            heldDirections.remove(direction);
            if (heldDirections.isEmpty()) {
                controller.cancelMove();
            }
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }
}
