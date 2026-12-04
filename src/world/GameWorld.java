package world;

import block.Block;
import block.DestructibleBlock;
import block.IndestructibleBlock;
import block.ReinforcedBlock;
import bomb.Bomb;
import bomb.Explosion;
import common.BombType;
import common.BossState;
import common.Direction;
import common.GameState;
import common.Position;
import common.PowerUpType;
import enemy.Boss;
import enemy.Cerberus;
import enemy.ChaseEnemy;
import enemy.Enemy;
import enemy.PatrolEnemy;
import entity.Entity;
import exception.ActionException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import map.ExitTile;
import map.GameMap;
import map.LaserTrapTile;
import map.Tile;
import player.Player;
import powerup.AbstractPowerUp;

public class GameWorld {
    public static final int START_TIME = 300;
    public static final int SCORE_PER_LIFE = 100;
    public static final int SCORE_PER_SECOND = 10;
    private static final int PATROL_ENEMY_COUNT = 3;
    private static final int MAX_CHAIN = 64;
    private static final double MESSAGE_DURATION = 2.5;

    private final GameMap currentMap;
    private final Player player;
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Bomb> bombs = new ArrayList<>();
    private final List<Explosion> explosions = new ArrayList<>();
    private final List<Block> blocks = new ArrayList<>();
    private final List<AbstractPowerUp> powerUps = new ArrayList<>();
    private int score;
    private double timer;
    private GameState gameState;
    private String message = "";
    private double messageTimer;

    public GameWorld(GameMap map) {
        this.currentMap = map;
        this.player = new Player(map.getPlayerSpawn());
        this.score = 0;
        this.timer = START_TIME;
        this.gameState = GameState.MENU;
        initialize();
    }

    private void initialize() {
        for (int y = 0; y < currentMap.getHeight(); y++) {
            for (int x = 0; x < currentMap.getWidth(); x++) {
                Position p = new Position(x, y);
                char symbol = currentMap.getSymbolAt(p);
                if (symbol == '#') {
                    blocks.add(new IndestructibleBlock(p));
                } else if (symbol == 'D') {
                    PowerUpType hidden = p.equals(currentMap.getRemotePosition()) ? PowerUpType.REMOTE_DETONATOR : null;
                    blocks.add(new DestructibleBlock(p, hidden));
                } else if (symbol == 'R') {
                    blocks.add(new ReinforcedBlock(p));
                }
            }
        }
        List<Position> spawns = new ArrayList<>(currentMap.getEnemySpawns());
        spawns.sort(Comparator.comparingInt(p -> p.distanceTo(currentMap.getPlayerSpawn())));
        for (int i = 0; i < spawns.size(); i++) {
            Position spawn = spawns.get(i);
            enemies.add(i < PATROL_ENEMY_COUNT ? new PatrolEnemy(spawn) : new ChaseEnemy(spawn));
        }
        enemies.add(new Cerberus(currentMap.getBossSpawn()));
        gameState = GameState.PLAYING;
    }

    public boolean movePlayer(Direction d) {
        if (gameState != GameState.PLAYING || !player.canMove()) {
            return false;
        }
        Position target = player.getPosition().translate(d);
        Bomb bomb = getBombAt(target);
        if (bomb != null && !bomb.isSliding() && canBombEnter(target.translate(d))) {
            bomb.kick(d);
            showMessage("Bomb ditendang!");
            return false;
        }
        if (!canPlayerEnter(target)) {
            return false;
        }
        player.move(d);
        onPlayerEntered(target);
        return true;
    }

    private void onPlayerEntered(Position p) {
        AbstractPowerUp powerUp = getPowerUpAt(p);
        if (powerUp != null) {
            boolean applied = player.collect(powerUp);
            powerUp.deactivate();
            powerUps.remove(powerUp);
            String name = powerUp.getType().getDisplayName();
            showMessage(applied ? name + " diambil!" : name + " diambil, tapi sudah maksimum.");
        }
        currentMap.getTile(p).onPlayerEnter(this);
    }

    public void placeBomb() throws ActionException {
        if (getBombAt(player.getPosition()) != null) {
            throw new ActionException("Sudah ada bomb di tile ini.");
        }
        bombs.add(player.placeBomb());
    }

    public void selectBomb(BombType type) throws ActionException {
        player.selectBomb(type);
        showMessage("Bomb dipilih: " + type.getDisplayName());
    }

    public void detonateRemoteBombs() throws ActionException {
        player.detonate();
        int count = 0;
        for (Bomb bomb : bombs) {
            if (bomb.isActive() && bomb.getOwner() == player && bomb.getType() == BombType.REMOTE) {
                bomb.requestDetonation();
                count++;
            }
        }
        if (count == 0) {
            throw new ActionException("Tidak ada Remote Bomb aktif.");
        }
    }

    public void updatePlayer(double dt) {
        player.update(dt);
        if (messageTimer > 0) {
            messageTimer -= dt;
            if (messageTimer <= 0) {
                message = "";
            }
        }
    }

    public void updateEnemies(double dt) {
        for (Enemy enemy : new ArrayList<>(enemies)) {
            if (enemy.isActive() && !(enemy instanceof Boss && isBossWaiting((Boss) enemy))) {
                enemy.update(this, dt);
            }
        }
        resolveBossAttacks();
        checkEnemyContact();
        enemies.removeIf(e -> !e.isActive());
    }

    public void updateBombsAndMap(double dt) {
        slideBombs(dt);

        for (Bomb bomb : bombs) {
            bomb.tick(dt);
        }
        processDetonations();
        for (Explosion explosion : explosions) {
            explosion.tick(dt);
        }
        explosions.removeIf(e -> !e.isActive());
        applyExplosionDamage();
        bombs.removeIf(b -> !b.isActive());
        blocks.removeIf(b -> !b.isActive());
        currentMap.getSecurity().update(this, dt);
        checkLaserTrap();
        tickTimer(dt);
    }

    private void slideBombs(double dt) {
        for (Bomb bomb : bombs) {
            if (!bomb.isActive() || !bomb.advanceSlide(dt)) {
                continue;
            }
            Position next = bomb.getPosition().translate(bomb.getSlideDirection());
            if (canBombEnter(next)) {
                bomb.slideTo(next);
            } else {
                bomb.stopSliding();
            }
        }
    }

    public boolean canBombEnter(Position p) {
        if (!currentMap.isInside(p) || !currentMap.getTile(p).isWalkable()) {
            return false;
        }
        if (getBlockAt(p) != null || getBombAt(p) != null || getEnemyAt(p) != null) {
            return false;
        }
        return !p.equals(player.getPosition());
    }

    private void processDetonations() {
        boolean exploded = true;
        int round = 0;
        while (exploded && round < MAX_CHAIN) {
            exploded = false;
            for (Bomb bomb : new ArrayList<>(bombs)) {
                if (bomb.shouldExplode()) {
                    explodeBomb(bomb);
                    exploded = true;
                }
            }
            round++;
        }
    }

    private void explodeBomb(Bomb bomb) {
        Explosion explosion = bomb.explode();
        Position center = bomb.getPosition();
        explosion.addTile(center);
        for (Direction d : Direction.values()) {
            spreadExplosion(explosion, bomb, center, d);
        }
        explosions.add(explosion);
        for (Bomb other : bombs) {
            if (other.isActive() && explosion.covers(other.getPosition())) {
                other.requestDetonation();
            }
        }
    }

    private void spreadExplosion(Explosion explosion, Bomb bomb, Position center, Direction d) {
        Position p = center;
        for (int i = 0; i < bomb.getBlastRange(); i++) {
            p = p.translate(d);
            if (!currentMap.isInside(p) || currentMap.getTile(p).blocksExplosion()) {
                return;
            }
            Block block = getBlockAt(p);
            if (block != null) {
                if (block.isDestroyedBy(bomb)) {
                    destroyBlock(block);
                }
                return;
            }
            explosion.addTile(p);
        }
    }

    private void destroyBlock(Block block) {
        block.destroy();
        if (block instanceof DestructibleBlock) {
            AbstractPowerUp dropped = ((DestructibleBlock) block).dropPowerUp();
            if (dropped != null) {
                powerUps.add(dropped);
            }
        }
    }

    private void applyExplosionDamage() {
        for (Explosion explosion : explosions) {
            if (explosion.covers(player.getPosition()) && !explosion.hasHit(player) && damagePlayer(explosion)) {
                explosion.markHit(player);
            }
            for (Enemy enemy : new ArrayList<>(enemies)) {
                if (!enemy.isActive() || explosion.hasHit(enemy) || !explosion.covers(enemy.getPosition())) {
                    continue;
                }
                int damage = enemy.isBoss() ? explosion.getBossDamage() : 1;
                if (enemy.takeDamage(damage, explosion)) {
                    explosion.markHit(enemy);
                    if (!enemy.isActive()) {
                        onEnemyDefeated(enemy);
                    }
                }
            }
            for (Bomb bomb : bombs) {
                if (bomb.isActive() && explosion.covers(bomb.getPosition())) {
                    bomb.requestDetonation();
                }
            }
        }
    }

    private void onEnemyDefeated(Enemy enemy) {
        addScore(enemy.getScoreValue());
        showMessage(enemy.getName() + " dikalahkan! +" + enemy.getScoreValue());
        if (enemy instanceof Boss) {
            Boss next = ((Boss) enemy).getSuccessor();
            if (next != null) {
                next.moveTo(findFreeArenaPosition(enemy.getPosition()));
                enemies.add(next);
                showMessage(enemy.getName() + " kalah! " + next.getName() + " muncul!");
            }
        }
    }

    private void resolveBossAttacks() {
        for (Enemy enemy : enemies) {
            if (!(enemy instanceof Boss) || !enemy.isActive()) {
                continue;
            }
            Boss boss = (Boss) enemy;
            if (boss.isAttackActive() && !boss.hasHitPlayer()
                    && boss.getTargetTiles().contains(player.getPosition()) && damagePlayer(boss)) {
                boss.markPlayerHit();
            }
        }
    }

    public boolean isBossWaiting(Boss boss) {
        return boss.getState() == BossState.IDLE && !currentMap.isInArena(player.getPosition());
    }

    private void checkEnemyContact() {
        Enemy enemy = getEnemyAt(player.getPosition());
        if (enemy != null) {
            damagePlayer(enemy);
        }
    }

    private void checkLaserTrap() {
        Tile tile = currentMap.getTile(player.getPosition());
        if (tile instanceof LaserTrapTile) {
            LaserTrapTile trap = (LaserTrapTile) tile;
            if (trap.isHazardActive() && !trap.hasHitPlayer() && damagePlayer(trap)) {
                trap.markPlayerHit();
            }
        }
    }

    public boolean damagePlayer(Object source) {
        if (gameState != GameState.PLAYING || !player.takeDamage(1, source)) {
            return false;
        }
        if (player.getLives() > 0) {
            player.respawn(findRespawnPosition());
            showMessage("Terkena " + describe(source) + "! Nyawa tersisa " + player.getLives() + ".");
        }
        return true;
    }

    private String describe(Object source) {
        if (source instanceof Enemy) {
            return ((Enemy) source).getName();
        }
        if (source instanceof Explosion) {
            return "ledakan";
        }
        if (source instanceof LaserTrapTile) {
            return "Laser Trap";
        }
        return "serangan";
    }

    private Position findRespawnPosition() {
        Position spawn = player.getSpawn();
        Deque<Position> queue = new ArrayDeque<>();
        Set<Position> visited = new HashSet<>();
        queue.add(spawn);
        visited.add(spawn);
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            if (canPlayerEnter(current) && !isCoveredByExplosion(current)) {
                return current;
            }
            for (Direction d : Direction.values()) {
                Position next = current.translate(d);
                if (currentMap.isInside(next) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return spawn;
    }

    private Position findFreeArenaPosition(Position preferred) {
        if (canEnemyEnter(preferred) && !preferred.equals(player.getPosition())) {
            return preferred;
        }
        for (int y = 0; y < currentMap.getHeight(); y++) {
            for (int x = 0; x < currentMap.getWidth(); x++) {
                Position p = new Position(x, y);
                if (currentMap.isInArena(p) && canEnemyEnter(p) && !p.equals(player.getPosition())) {
                    return p;
                }
            }
        }
        return currentMap.getBossSpawn();
    }

    public boolean canPlayerEnter(Position p) {
        if (!currentMap.isInside(p) || !currentMap.getTile(p).isWalkable()) {
            return false;
        }
        return getBlockAt(p) == null && getBombAt(p) == null && getEnemyAt(p) == null;
    }

    public boolean canEnemyEnter(Position p) {
        if (!currentMap.isInside(p) || !currentMap.getTile(p).isWalkable()) {
            return false;
        }
        if (getBlockAt(p) != null || getBombAt(p) != null || getEnemyAt(p) != null) {
            return false;
        }
        return !(p.equals(player.getPosition()) && player.isInvulnerable());
    }

    public boolean isOccupied(Position p) {
        return p.equals(player.getPosition()) || getEnemyAt(p) != null || getBombAt(p) != null;
    }

    public boolean isCoveredByExplosion(Position p) {
        for (Explosion explosion : explosions) {
            if (explosion.covers(p)) {
                return true;
            }
        }
        return false;
    }

    private <T extends Entity> T findActiveAt(List<T> list, Position p) {
        for (T entity : list) {
            if (entity.isActive() && entity.getPosition().equals(p)) {
                return entity;
            }
        }
        return null;
    }

    public Block getBlockAt(Position p) {
        return findActiveAt(blocks, p);
    }

    public Bomb getBombAt(Position p) {
        return findActiveAt(bombs, p);
    }

    public Enemy getEnemyAt(Position p) {
        return findActiveAt(enemies, p);
    }

    public AbstractPowerUp getPowerUpAt(Position p) {
        return findActiveAt(powerUps, p);
    }

    public void addScore(int points) {
        score += points;
    }

    public void tickTimer(double dt) {
        timer = Math.max(0, timer - dt);
    }

    public int remainingEnemies() {
        int count = 0;
        for (Enemy enemy : enemies) {
            if (enemy.isActive()) {
                count++;
            }
        }
        return count;
    }

    public Boss getActiveBoss() {
        for (Enemy enemy : enemies) {
            if (enemy instanceof Boss && enemy.isActive()) {
                return (Boss) enemy;
            }
        }
        return null;
    }

    public boolean isPlayerOnExit() {
        return currentMap.getTile(player.getPosition()) instanceof ExitTile;
    }

    public int applyWinBonus() {
        int bonus = player.getLives() * SCORE_PER_LIFE + (int) timer * SCORE_PER_SECOND;
        score += bonus;
        return bonus;
    }

    public void showMessage(String text) {
        message = text;
        messageTimer = MESSAGE_DURATION;
    }

    public String getMessage() {
        return message;
    }

    public GameMap getCurrentMap() {
        return currentMap;
    }

    public Player getPlayer() {
        return player;
    }

    public List<Enemy> getEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    public List<Bomb> getBombs() {
        return Collections.unmodifiableList(bombs);
    }

    public List<Explosion> getExplosions() {
        return Collections.unmodifiableList(explosions);
    }

    public List<Block> getBlocks() {
        return Collections.unmodifiableList(blocks);
    }

    public List<AbstractPowerUp> getPowerUps() {
        return Collections.unmodifiableList(powerUps);
    }

    public int getScore() {
        return score;
    }

    public double getTimer() {
        return timer;
    }

    public GameState getGameState() {
        return gameState;
    }

    public void setGameState(GameState gameState) {
        this.gameState = gameState;
    }
}
