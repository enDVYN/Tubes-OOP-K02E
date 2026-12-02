import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The playing screen. Reads GameController.getSnapshot() every frame, slides entities
 * between tiles (Motion), shows effects for game events and sends input to the controller.
 * No game rules live here.
 */
public final class GameScreen implements Screen {
    private static final double ENEMY_SLIDE = 0.35;
    private static final double RESULT_DELAY = 1.8;
    private static final double INTRO_BANNER = 1.4;
    private static final double COUNT_STEP = 0.7;
    private static final String[] COUNT = {"3", "2", "1", "GO!"};

    private final GuiContext ctx;
    private final GameController controller;
    private final MapRenderer mapRenderer;
    private final EntityRenderer entityRenderer;
    private final HudRenderer hud;
    private final EffectsSystem effects;
    private final PauseOverlay pause;
    private final Map<Integer, Motion> motions = new HashMap<>();
    private GameSnapshot snap = GameSnapshot.empty(GameState.MENU);
    private double time;
    private double visualTime;
    private double overTimer;
    private boolean started;
    private boolean intro;
    private double introTime;
    private int lastCount = -1;

    public GameScreen(GuiContext ctx) {
        this.ctx = ctx;
        this.controller = ctx.controller();
        this.mapRenderer = new MapRenderer(ctx.assets());
        this.entityRenderer = new EntityRenderer(ctx.assets());
        this.hud = new HudRenderer(ctx.assets());
        this.effects = new EffectsSystem(ctx.assets(), ctx.sfx());
        this.pause = new PauseOverlay(ctx.assets(), controller::resumeGame, this::restartRound, ctx::toTitle);
    }

    @Override
    public void enter() {
        ctx.input().clear();
        controller.addListener(effects);
        try {
            controller.startGame();
            started = true;
            beginIntro();
        } catch (InvalidMapException e) {
            ctx.setTitleMessage("Map is not valid: " + e.getMessage());
            ctx.toTitle();
        }
    }

    @Override
    public void exit() {
        controller.removeListener(effects);
    }

    /** Pauses the model while the map banner and the 3-2-1 countdown play. */
    private void beginIntro() {
        controller.pauseGame();
        intro = true;
        introTime = 0;
        lastCount = -1;
    }

    private void restartRound() {
        try {
            controller.restartGame();
        } catch (InvalidMapException e) {
            ctx.setTitleMessage("Map is not valid: " + e.getMessage());
            ctx.toTitle();
            return;
        }
        motions.clear();
        mapRenderer.reset();
        effects.clear();
        overTimer = 0;
        ctx.input().clear();
        beginIntro();
    }

    // ------------------------------------------------------------------ update

    @Override
    public void update(double dt) {
        if (!started) return;
        time += dt;
        boolean frozen = !intro && controller.getSnapshot().gameState() == GameState.PAUSED;
        if (frozen) dt = 0; // pause also freezes particles, banners and tweens
        effects.update(dt);
        double vdt = dt * effects.timeScale();
        visualTime += vdt;
        snap = controller.getSnapshot();
        if (snap.player() == null) return;
        mapRenderer.prepare(snap);
        for (Position p : mapRenderer.takeGateChanges(snap, visualTime)) effects.dust(p);

        if (intro) updateIntro(dt);
        if (snap.gameState() == GameState.PLAYING) {
            Direction d = ctx.input().currentDirection();
            if (d != null) controller.move(d);
        }
        updateMotions(vdt);
        hud.update(snap, dt);

        if (snap.gameState().isOver()) {
            overTimer += dt;
            if (overTimer >= RESULT_DELAY) ctx.toResult(snap);
        }
    }

    private void updateIntro(double dt) {
        introTime += dt;
        double c = introTime - INTRO_BANNER;
        if (c >= 0) {
            int step = (int) (c / COUNT_STEP);
            if (step != lastCount && step < COUNT.length) {
                lastCount = step;
                ctx.sfx().play(step == COUNT.length - 1 ? Sfx.Sound.GO : Sfx.Sound.COUNT);
                if (step == COUNT.length - 1) controller.resumeGame();
            }
            if (c >= COUNT_STEP * COUNT.length) intro = false;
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

    // ------------------------------------------------------------------ render

    @Override
    public void render(Graphics2D g) {
        g.setColor(new Color(0x0B0D12));
        g.fillRect(0, 0, GameCanvas.W, GameCanvas.H);
        if (snap.player() == null) return;
        boolean allDown = snap.normalEnemiesLeft() == 0 && snap.boss() == null;

        AffineTransform old = g.getTransform();
        g.translate(effects.shakeX(), effects.shakeY());
        g.setClip(Layout.BOARD_X - 20, Layout.BOARD_Y - 4, Layout.BOARD_W + 40, Layout.BOARD_H + 8);
        mapRenderer.render(g, snap, visualTime, allDown);
        entityRenderer.render(g, snap, motions, visualTime, effects);
        entityRenderer.renderBossAttack(g, snap, visualTime);
        effects.renderWorld(g);
        g.setClip(null);
        g.setTransform(old);
        g.setColor(new Color(0x333A48));
        g.drawRect(Layout.BOARD_X - 1, Layout.BOARD_Y - 1, Layout.BOARD_W + 1, Layout.BOARD_H + 1);

        hud.render(g, snap, time);
        if (!snap.message().isEmpty() && !intro) {
            Text.draw(g, snap.message(), Layout.BOARD_X + Layout.BOARD_W / 2.0, Layout.BOARD_Y + Layout.BOARD_H - 16,
                    Fonts.silk(16), Color.WHITE, Text.OUTLINE, Text.Align.CENTER);
        }
        effects.renderOverlay(g);
        if (ctx.sfx().isMuted()) {
            Text.draw(g, "MUTED (M)", Layout.BOARD_X + 8, Layout.BOARD_Y + 20, Fonts.silk(16), new Color(0x8B93A5),
                    Text.OUTLINE, Text.Align.LEFT);
        }
        if (snap.gameState() == GameState.LOSE) {
            g.setColor(new Color(120, 0, 0, (int) (Math.min(1, overTimer / RESULT_DELAY) * 140)));
            g.fillRect(0, 0, GameCanvas.W, GameCanvas.H);
        }
        if (intro) renderIntro(g);
        else if (snap.gameState() == GameState.PAUSED) pause.render(g, time);
    }

    private void renderIntro(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, (int) (120 * (1 - Easing.clamp((introTime - INTRO_BANNER - 2.1) / 0.7)))));
        g.fillRect(Layout.BOARD_X, Layout.BOARD_Y, Layout.BOARD_W, Layout.BOARD_H);
        if (introTime < INTRO_BANNER + 0.3) {
            double in = Easing.outBack(Math.min(1, introTime / 0.45));
            double out = Easing.clamp((introTime - INTRO_BANNER) / 0.3);
            int x = (int) ((1 - in) * -1280 + out * 1280);
            BufferedImage banner = ctx.assets().image("ui/banners/banner_map_e_intro.png");
            if (banner != null) {
                g.drawImage(banner, x, 245, null);
            } else {
                Text.draw(g, "MAP E - BLACK FORTRESS", 640 + x, 370, Fonts.press(32), new Color(0xFF8A1F), Text.SHADOW,
                        Text.Align.CENTER);
            }
            return;
        }
        double c = introTime - INTRO_BANNER;
        int step = Math.min(COUNT.length - 1, (int) (c / COUNT_STEP));
        double local = (c - step * COUNT_STEP) / COUNT_STEP;
        double scale = 1.6 - 0.6 * Easing.outBack(Math.min(1, local * 2.5));
        int alpha = (int) (255 * (1 - Easing.clamp((local - 0.6) / 0.4)));
        AffineTransform old = g.getTransform();
        g.translate(Layout.BOARD_X + Layout.BOARD_W / 2.0, Layout.BOARD_Y + Layout.BOARD_H / 2.0);
        g.scale(scale, scale);
        Color col = step == COUNT.length - 1 ? new Color(0x3DD16F) : new Color(0xFFD23F);
        Text.draw(g, COUNT[step], 0, 24, Fonts.press(48), Text.withAlpha(col, alpha), Text.OUTLINE | Text.SHADOW,
                Text.Align.CENTER);
        g.setTransform(old);
    }

    // ------------------------------------------------------------------ input

    @Override
    public void keyPressed(KeyEvent e) {
        if (intro) return;
        GameState state = snap.gameState();
        int code = e.getKeyCode();
        if (state == GameState.PAUSED) {
            if (code == KeyEvent.VK_P || code == KeyEvent.VK_ESCAPE) controller.resumeGame();
            else pause.keyPressed(e);
            return;
        }
        if (code == KeyEvent.VK_P || code == KeyEvent.VK_ESCAPE) {
            if (state == GameState.PLAYING) {
                ctx.input().clear();
                controller.pauseGame();
            }
            return;
        }
        if (state != GameState.PLAYING) return;
        switch (code) {
            case KeyEvent.VK_SPACE -> controller.placeBomb();
            case KeyEvent.VK_1 -> select(BombType.NORMAL);
            case KeyEvent.VK_2 -> select(BombType.PUMPED);
            case KeyEvent.VK_3 -> select(BombType.REMOTE);
            case KeyEvent.VK_E -> controller.detonate();
            default -> { }
        }
    }

    private void select(BombType t) {
        if (controller.selectBomb(t)) ctx.sfx().play(Sfx.Sound.SELECT);
    }

    @Override
    public void keyReleased(KeyEvent e) {
        if (!intro && snap.gameState() == GameState.PAUSED) pause.keyReleased(e);
    }

    @Override
    public void mouseMoved(int x, int y) {
        if (!intro && snap.gameState() == GameState.PAUSED) pause.mouseMoved(x, y);
    }

    @Override
    public void mousePressed(int x, int y) {
        if (!intro && snap.gameState() == GameState.PAUSED) pause.mousePressed(x, y);
    }

    @Override
    public void mouseReleased(int x, int y) {
        if (!intro && snap.gameState() == GameState.PAUSED) pause.mouseReleased(x, y);
    }

    @Override
    public void focusLost() {
        if (!intro && snap.gameState() == GameState.PLAYING) controller.pauseGame();
    }
}
