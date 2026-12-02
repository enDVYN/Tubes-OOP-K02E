import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The playing screen. Reads GameController.getSnapshot() every frame, slides entities
 * between tiles (Motion) and sends input to the controller. No game rules live here.
 */
public final class GameScreen implements Screen {
    private static final double ENEMY_SLIDE = 0.35;
    private static final double RESULT_DELAY = 1.6;

    private final GuiContext ctx;
    private final GameController controller;
    private final MapRenderer mapRenderer;
    private final EntityRenderer entityRenderer;
    private final HudRenderer hud;
    private final Map<Integer, Motion> motions = new HashMap<>();
    private GameSnapshot snap = GameSnapshot.empty(GameState.MENU);
    private double time;
    private double overTimer;
    private boolean started;

    public GameScreen(GuiContext ctx) {
        this.ctx = ctx;
        this.controller = ctx.controller();
        this.mapRenderer = new MapRenderer(ctx.assets());
        this.entityRenderer = new EntityRenderer(ctx.assets());
        this.hud = new HudRenderer(ctx.assets());
    }

    @Override
    public void enter() {
        ctx.input().clear();
        try {
            controller.startGame();
            started = true;
        } catch (InvalidMapException e) {
            ctx.setTitleMessage("Map is not valid: " + e.getMessage());
            ctx.toTitle();
        }
    }

    @Override
    public void update(double dt) {
        if (!started) return;
        time += dt;
        snap = controller.getSnapshot();
        if (snap.player() == null) return;
        mapRenderer.prepare(snap);

        if (snap.gameState() == GameState.PLAYING) {
            Direction d = ctx.input().currentDirection();
            if (d != null) controller.move(d);
        }
        updateMotions(dt);
        hud.update(snap, dt);

        if (snap.gameState().isOver()) {
            overTimer += dt;
            if (overTimer >= RESULT_DELAY) ctx.toResult(snap);
        }
    }

    private void updateMotions(double dt) {
        Set<Integer> alive = new HashSet<>();
        GameSnapshot.PlayerView p = snap.player();
        motion(p.id(), alive).follow(p.position(), 1.0 / p.speed());
        for (GameSnapshot.EnemyView e : snap.enemies()) motion(e.id(), alive).follow(e.position(), ENEMY_SLIDE);
        if (snap.boss() != null) motion(snap.boss().id(), alive).follow(snap.boss().position(), ENEMY_SLIDE);
        motions.keySet().retainAll(alive);
        for (Motion m : motions.values()) m.update(dt);
    }

    private Motion motion(int id, Set<Integer> alive) {
        alive.add(id);
        return motions.computeIfAbsent(id, k -> new Motion());
    }

    @Override
    public void render(Graphics2D g) {
        g.setColor(new Color(0x0B0D12));
        g.fillRect(0, 0, GameCanvas.W, GameCanvas.H);
        if (snap.player() == null) return;
        boolean allDown = snap.normalEnemiesLeft() == 0 && snap.boss() == null;
        mapRenderer.render(g, snap, time, allDown);
        entityRenderer.render(g, snap, motions, time);
        entityRenderer.renderBossAttack(g, snap, time);
        g.setColor(new Color(0x333A48));
        g.drawRect(Layout.BOARD_X - 1, Layout.BOARD_Y - 1, Layout.BOARD_W + 1, Layout.BOARD_H + 1);
        hud.render(g, snap, time);
        if (!snap.message().isEmpty()) {
            Text.draw(g, snap.message(), Layout.BOARD_X + Layout.BOARD_W / 2.0, Layout.BOARD_Y + Layout.BOARD_H - 16,
                    Fonts.silk(16), Color.WHITE, Text.OUTLINE, Text.Align.CENTER);
        }
        if (snap.gameState() == GameState.PAUSED) renderPaused(g);
    }

    private void renderPaused(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, 0, GameCanvas.W, GameCanvas.H);
        Text.draw(g, "PAUSED", 640, 340, Fonts.press(48), Color.WHITE, Text.SHADOW, Text.Align.CENTER);
        Text.draw(g, "P / ESC TO RESUME", 640, 390, Fonts.silk(16), new Color(0x38D6E8), Text.SHADOW, Text.Align.CENTER);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        GameState state = snap.gameState();
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_P || code == KeyEvent.VK_ESCAPE) {
            if (state == GameState.PLAYING || state == GameState.PAUSED) {
                ctx.input().clear();
                controller.togglePause();
            }
            return;
        }
        if (state != GameState.PLAYING) return;
        switch (code) {
            case KeyEvent.VK_SPACE -> controller.placeBomb();
            case KeyEvent.VK_1 -> controller.selectBomb(BombType.NORMAL);
            case KeyEvent.VK_2 -> controller.selectBomb(BombType.PUMPED);
            case KeyEvent.VK_3 -> controller.selectBomb(BombType.REMOTE);
            case KeyEvent.VK_E -> controller.detonate();
            default -> { }
        }
    }

    @Override
    public void focusLost() {
        if (snap.gameState() == GameState.PLAYING) controller.pauseGame();
    }
}
