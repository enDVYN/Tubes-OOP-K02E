import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Runs the game (F09.3) with three loops on a ScheduledExecutorService:
 * player-loop (input timers + snapshot), enemy-loop and bomb-map-loop.
 * Every loop and every input touches GameWorld only while holding {@code lock},
 * so the threads never see half-updated state. Events are sent to listeners
 * after the lock is released.
 */
public class GameController {
    public static final String DEFAULT_MAP = "config/map_e.txt";
    public static final String DEFAULT_PATROL = "config/map_e_patrol.txt";
    private static final long PLAYER_PERIOD_MS = 16;
    private static final long LOOP_PERIOD_MS = 50;
    private static final double MAX_DT = 0.25;

    private final ReentrantLock lock = new ReentrantLock();
    private final MapLoader mapLoader = new MapLoader();
    private final List<GameEventListener> listeners = new CopyOnWriteArrayList<>();
    private GameWorld world;
    private GameState state = GameState.MENU;
    private volatile boolean running;
    private ScheduledExecutorService loopExecutor;
    private volatile GameSnapshot snapshot = GameSnapshot.empty(GameState.MENU);
    private String mapFile = DEFAULT_MAP;
    private long seed = System.nanoTime();
    private long lastPlayer;
    private long lastEnemy;
    private long lastMap;

    // ------------------------------------------------------------------ lifecycle

    public void startGame() throws InvalidMapException {
        startGame(mapFile);
    }

    public void startGame(String mapFile) throws InvalidMapException {
        GameMap map = mapLoader.load(mapFile);
        Map<Position, MapLoader.PatrolSpec> patrol = mapLoader.loadPatrolRoutes(DEFAULT_PATROL);
        lock.lock();
        try {
            this.mapFile = mapFile;
            world = new GameWorld(map, patrol, seed++);
            state = GameState.PLAYING;
        } finally {
            lock.unlock();
        }
        startLoops();
        publish(List.of(GameEvent.of(GameEvent.Type.STATE_CHANGED, null, GameState.PLAYING.name(), 0)));
    }

    /** Only for tests: start from an already loaded map with a fixed random seed. */
    public void startGame(GameMap map, long fixedSeed) {
        lock.lock();
        try {
            world = new GameWorld(map, mapLoader.loadPatrolRoutes(DEFAULT_PATROL), fixedSeed);
            state = GameState.PLAYING;
        } finally {
            lock.unlock();
        }
        startLoops();
        publish(List.of());
    }

    public void restartGame() throws InvalidMapException {
        startGame(mapFile);
    }

    public void pauseGame() { changeState(GameState.PLAYING, GameState.PAUSED); }

    public void resumeGame() { changeState(GameState.PAUSED, GameState.PLAYING); }

    public void togglePause() {
        if (getState() == GameState.PLAYING) pauseGame();
        else resumeGame();
    }

    public void backToMenu() {
        lock.lock();
        try {
            world = null;
            state = GameState.MENU;
        } finally {
            lock.unlock();
        }
        publish(List.of(GameEvent.of(GameEvent.Type.STATE_CHANGED, null, GameState.MENU.name(), 0)));
    }

    // Short names used by the GUI.
    public void pause() { pauseGame(); }
    public void resume() { resumeGame(); }
    public void restart() throws InvalidMapException { restartGame(); }

    /** Stops the loops and waits a moment for them to finish. Safe to call twice. */
    public void shutdown() {
        running = false;
        ScheduledExecutorService ex = loopExecutor;
        if (ex == null) return;
        ex.shutdownNow();
        try {
            ex.awaitTermination(500, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ------------------------------------------------------------------ input

    /** Keyboard mapping shared by CLI and GUI: WASD, space = bomb, 1/2/3 = bomb type, e = detonate, p = pause. */
    public void handleInput(char key) {
        switch (Character.toLowerCase(key)) {
            case 'w' -> move(Direction.UP);
            case 'a' -> move(Direction.LEFT);
            case 's' -> move(Direction.DOWN);
            case 'd' -> move(Direction.RIGHT);
            case ' ' -> placeBomb();
            case '1' -> selectBomb(BombType.NORMAL);
            case '2' -> selectBomb(BombType.PUMPED);
            case '3' -> selectBomb(BombType.REMOTE);
            case 'e' -> detonate();
            case 'p' -> togglePause();
            default -> { }
        }
    }

    public boolean move(Direction d) { return act(w -> w.movePlayer(d)); }
    public boolean placeBomb() { return act(GameWorld::placeBomb); }
    public boolean selectBomb(BombType t) { return act(w -> w.selectBomb(t)); }
    public boolean detonate() { return act(GameWorld::detonate); }

    private interface WorldAction {
        boolean run(GameWorld w);
    }

    private boolean act(WorldAction action) {
        boolean result = false;
        List<GameEvent> events = List.of();
        lock.lock();
        try {
            if (world != null && state == GameState.PLAYING) {
                result = action.run(world);
                events = collectEvents();
            }
        } finally {
            lock.unlock();
        }
        publish(events);
        return result;
    }

    // ------------------------------------------------------------------ queries / observers

    public GameSnapshot getSnapshot() { return snapshot; }

    public GameState getState() {
        lock.lock();
        try {
            return state;
        } finally {
            lock.unlock();
        }
    }

    /** Direct access for tests and the CLI; callers must not keep it across loop ticks. */
    public GameWorld getWorld() { return world; }

    public void addListener(GameEventListener l) { listeners.add(l); }

    public void removeListener(GameEventListener l) { listeners.remove(l); }

    // ------------------------------------------------------------------ loops

    private synchronized void startLoops() {
        if (running) return;
        running = true;
        long now = System.nanoTime();
        lastPlayer = now;
        lastEnemy = now;
        lastMap = now;
        loopExecutor = Executors.newScheduledThreadPool(3, namedThreads());
        loopExecutor.scheduleAtFixedRate(this::playerLoop, 0, PLAYER_PERIOD_MS, TimeUnit.MILLISECONDS);
        loopExecutor.scheduleAtFixedRate(this::enemyLoop, 0, LOOP_PERIOD_MS, TimeUnit.MILLISECONDS);
        loopExecutor.scheduleAtFixedRate(this::bombMapLoop, 0, LOOP_PERIOD_MS, TimeUnit.MILLISECONDS);
    }

    private static ThreadFactory namedThreads() {
        String[] names = {"player-loop", "enemy-loop", "bomb-map-loop"};
        AtomicInteger n = new AtomicInteger();
        return r -> {
            int i = n.getAndIncrement();
            Thread t = new Thread(r, i < names.length ? names[i] : "game-loop-" + i);
            t.setDaemon(true);
            return t;
        };
    }

    private void playerLoop() {
        long now = System.nanoTime();
        double dt = Math.min(MAX_DT, (now - lastPlayer) / 1e9);
        lastPlayer = now;
        runLoop(w -> w.updatePlayer(dt), true);
    }

    private void enemyLoop() {
        long now = System.nanoTime();
        double dt = Math.min(MAX_DT, (now - lastEnemy) / 1e9);
        lastEnemy = now;
        runLoop(w -> w.updateEnemies(dt), false);
    }

    private void bombMapLoop() {
        long now = System.nanoTime();
        double dt = Math.min(MAX_DT, (now - lastMap) / 1e9);
        lastMap = now;
        runLoop(w -> w.updateBombsAndMap(dt), false);
    }

    private interface Step {
        void run(GameWorld w);
    }

    /** One loop tick. Exceptions are caught so the scheduler never stops silently. */
    private void runLoop(Step step, boolean buildSnapshot) {
        List<GameEvent> events = List.of();
        try {
            lock.lock();
            try {
                if (world != null && state == GameState.PLAYING) step.run(world);
                if (world != null) events = collectEvents();
                if (buildSnapshot) snapshot = buildSnapshot();
            } finally {
                lock.unlock();
            }
            dispatch(events);
        } catch (RuntimeException ex) {
            System.err.println("[GameController] loop error: " + ex);
            ex.printStackTrace();
        }
    }

    /** World events since the last call, plus STATE_CHANGED when the game just ended (lock held). */
    private List<GameEvent> collectEvents() {
        List<GameEvent> events = new ArrayList<>(world.drainEvents());
        GameEvent over = checkGameOver();
        if (over != null) events.add(over);
        return events;
    }

    /** Copies WIN/LOSE from the world into the controller state. */
    private GameEvent checkGameOver() {
        if (world.getGameState().isOver() && state == GameState.PLAYING) {
            state = world.getGameState();
            return GameEvent.of(GameEvent.Type.STATE_CHANGED, null, state.name(), 0);
        }
        return null;
    }

    private void changeState(GameState from, GameState to) {
        boolean changed = false;
        lock.lock();
        try {
            if (world != null && state == from) {
                state = to;
                world.setGameState(to);
                changed = true;
            }
        } finally {
            lock.unlock();
        }
        if (changed) publish(List.of(GameEvent.of(GameEvent.Type.STATE_CHANGED, null, to.name(), 0)));
    }

    private GameSnapshot buildSnapshot() {
        if (world == null) return GameSnapshot.empty(state);
        GameSnapshot s = world.snapshot();
        if (s.gameState() == state) return s;
        return new GameSnapshot(s.width(), s.height(), s.tiles(), s.player(), s.enemies(), s.boss(), s.bombs(),
                s.explosions(), s.blocks(), s.powerUps(), s.score(), s.timer(), state, s.securityRunning(),
                s.securityRemaining(), s.securityWarning(), s.normalEnemiesLeft(), s.bossesDefeated(),
                s.enemiesKilled(), s.powerUpsCollected(), s.elapsed(), s.message());
    }

    private void publish(List<GameEvent> events) {
        lock.lock();
        try {
            snapshot = buildSnapshot();
        } finally {
            lock.unlock();
        }
        dispatch(events);
    }

    private void dispatch(List<GameEvent> events) {
        for (GameEvent e : events) {
            for (GameEventListener l : listeners) {
                try {
                    l.onEvent(e);
                } catch (RuntimeException ex) {
                    System.err.println("[GameController] listener error: " + ex);
                }
            }
        }
    }
}
