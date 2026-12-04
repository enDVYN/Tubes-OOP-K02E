package controller;

import common.BombType;
import common.Direction;
import common.GameState;
import exception.ActionException;
import exception.InvalidMapException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import map.MapLoader;
import view.GameView;
import world.GameWorld;

public class GameController {
    private static final long PLAYER_PERIOD_MS = 20;
    private static final long ENEMY_PERIOD_MS = 50;
    private static final long BOMB_MAP_PERIOD_MS = 20;
    private static final long RENDER_PERIOD_MS = 100;

    private interface Action {
        void run() throws ActionException;
    }

    private final GameView view;
    private final MapLoader mapLoader = new MapLoader();
    private final BlockingQueue<Character> inputQueue = new LinkedBlockingQueue<>();
    private volatile GameWorld world;
    private volatile boolean running;
    private volatile String loopError;
    private volatile Direction pendingMove;
    private ScheduledExecutorService loopExecutor;
    private String mapFile;
    private long lastPlayerTick;
    private long lastEnemyTick;
    private long lastBombMapTick;

    public GameController(GameView view) {
        this.view = view;
    }

    public void startGame(String mapFile) throws InvalidMapException {
        GameWorld fresh = new GameWorld(mapLoader.load(mapFile));
        stopGame();
        this.mapFile = mapFile;
        world = fresh;
        inputQueue.clear();
        pendingMove = null;
        loopError = null;
        running = true;
        startLoops();
    }

    public void stopGame() {
        running = false;
        if (loopExecutor != null) {
            loopExecutor.shutdownNow();
            try {
                loopExecutor.awaitTermination(1, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            loopExecutor = null;
        }
        GameWorld w = world;
        if (w != null) {
            synchronized (w) {
                w.setGameState(GameState.MENU);
            }
        }
    }

    private void startLoops() {
        AtomicInteger counter = new AtomicInteger();
        loopExecutor = Executors.newScheduledThreadPool(4, task -> {
            Thread thread = new Thread(task, "game-loop-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        });
        long now = System.nanoTime();
        lastPlayerTick = now;
        lastEnemyTick = now;
        lastBombMapTick = now;
        loopExecutor.scheduleAtFixedRate(() -> safely(this::playerLoop), 0, PLAYER_PERIOD_MS, TimeUnit.MILLISECONDS);
        loopExecutor.scheduleAtFixedRate(() -> safely(this::enemyLoop), 0, ENEMY_PERIOD_MS, TimeUnit.MILLISECONDS);
        loopExecutor.scheduleAtFixedRate(() -> safely(this::bombMapLoop), 0, BOMB_MAP_PERIOD_MS, TimeUnit.MILLISECONDS);
        if (view != null) {
            loopExecutor.scheduleAtFixedRate(() -> safely(this::renderLoop), 0, RENDER_PERIOD_MS, TimeUnit.MILLISECONDS);
        }
    }

    private void safely(Runnable loop) {
        try {
            loop.run();
        } catch (RuntimeException e) {
            loopError = e.toString();
        }
    }

    public void handleInput(char key) {
        GameWorld w = world;
        if (w == null) {
            return;
        }
        char k = Character.toLowerCase(key);
        GameState state;
        synchronized (w) {
            state = w.getGameState();
        }
        if (state == GameState.PLAYING) {
            if (k == 'p') {
                pauseGame();
            }
            else if (k != '\n' && k != '\r') {
                inputQueue.offer(k);
            }
        }
        
        else if (state == GameState.PAUSED) {
            if (k == 'p' || k == 'c') {
                resumeGame();
            }
            else if (k == 't') {
                restartGame();
            }
            else if (k == 'm') {
                running = false;
            }
        }
        
        else if (state == GameState.WIN || state == GameState.LOSE) {
            if (k == 't') {
                restartGame();
            }
            else if (k == '\n' || k == '\r' || k == 'm') {
                running = false;
            }
        }
    }

    public void cancelMove() {
        GameWorld w = world;

        if (w == null) {
            return;
        }

        synchronized (w) {
            inputQueue.removeIf(k -> k == 'w' || k == 'a' || k == 's' || k == 'd');
            pendingMove = null;
        }
    }

    public void pauseGame() {
        GameWorld w = world;
        synchronized (w) {
            if (w.getGameState() == GameState.PLAYING) {
                w.setGameState(GameState.PAUSED);
                pendingMove = null;
                inputQueue.clear();
            }
        }
    }

    public void resumeGame() {
        GameWorld w = world;
        synchronized (w) {
            if (w.getGameState() == GameState.PAUSED) {
                w.setGameState(GameState.PLAYING);
            }
        }
    }

    public void restartGame() {
        try {
            GameWorld fresh = new GameWorld(mapLoader.load(mapFile));
            GameWorld old = world;
            synchronized (old) {
                inputQueue.clear();
                pendingMove = null;
                world = fresh;
            }
        }
        catch (InvalidMapException e) {
            loopError = e.getMessage();
        }
    }

    public boolean isRunning() {
        return running;
    }

    public GameWorld getWorld() {
        return world;
    }

    public String getLoopError() {
        return loopError;
    }

    private double secondsSince(long previous, long now) {
        return (now - previous) / 1_000_000_000.0;
    }

    private void playerLoop() {
        long now = System.nanoTime();
        double dt = secondsSince(lastPlayerTick, now);
        lastPlayerTick = now;
        GameWorld w = world;
        synchronized (w) {
            if (w.getGameState() != GameState.PLAYING) {
                return;
            }

            Character key;
            while ((key = inputQueue.poll()) != null) {
                applyKey(w, key);
            }
            w.updatePlayer(dt);
            Direction move = pendingMove;
            if (move != null && w.getPlayer().canMove()) {
                w.movePlayer(move);
                pendingMove = null;
            }
            checkGameOver(w);
        }
    }

    private void enemyLoop() {
        long now = System.nanoTime();
        double dt = secondsSince(lastEnemyTick, now);
        lastEnemyTick = now;
        GameWorld w = world;
        synchronized (w) {
            if (w.getGameState() != GameState.PLAYING) {
                return;
            }
            w.updateEnemies(dt);
            checkGameOver(w);
        }
    }

    private void bombMapLoop() {
        long now = System.nanoTime();
        double dt = secondsSince(lastBombMapTick, now);
        lastBombMapTick = now;
        GameWorld w = world;
        synchronized (w) {
            if (w.getGameState() != GameState.PLAYING) {
                return;
            }
            w.updateBombsAndMap(dt);
            checkGameOver(w);
        }
    }

    private void renderLoop() {
        GameWorld w = world;
        synchronized (w) {
            view.render(w, loopError);
        }
    }

    private void applyKey(GameWorld w, char key) {
        switch (key) {
            case 'w':
                pendingMove = Direction.UP;
                break;
            case 'a':
                pendingMove = Direction.LEFT;
                break;
            case 's':
                pendingMove = Direction.DOWN;
                break;
            case 'd':
                pendingMove = Direction.RIGHT;
                break;
            case ' ':
            case 'b':
                perform(w, w::placeBomb);
                break;
            case '1':
            case 'n':
                perform(w, () -> w.selectBomb(BombType.NORMAL));
                break;
            case '2':
            case 'e':
                perform(w, () -> w.selectBomb(BombType.PUMPED));
                break;
            case '3':
            case 'r':
                perform(w, () -> w.selectBomb(BombType.REMOTE));
                break;
            case 'q':
                perform(w, w::detonateRemoteBombs);
                break;
            default:
                break;
        }
    }

    private void perform(GameWorld w, Action action) {
        try {
            action.run();
        } catch (ActionException e) {
            w.showMessage(e.getMessage());
        }
    }

    private void checkGameOver(GameWorld w) {
        if (w.getGameState() != GameState.PLAYING) {
            return;
        }
        if (w.getPlayer().getLives() <= 0 || w.getTimer() <= 0) {
            w.setGameState(GameState.LOSE);
        } else if (w.remainingEnemies() == 0 && w.isPlayerOnExit()) {
            w.applyWinBonus();
            w.setGameState(GameState.WIN);
        }
    }
}
