import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The game model: every object on the map plus the rules that involve more than one of them.
 * Not thread-safe by itself; GameController calls it only while holding one shared lock.
 */
public class GameWorld {
    public static final double TIME_LIMIT = 300.0;
    public static final int MAX_CHAIN = 64;
    /** Assumption A5: the boss starts an attack only while the player is inside this area. */
    public static final int ARENA_X1 = 7, ARENA_Y1 = 5, ARENA_X2 = 12, ARENA_Y2 = 8;
    /** Assumption A8: this Destructible Block always hides the Remote Detonator. */
    public static final Position GUARANTEED_REMOTE = new Position(8, 5);

    private final GameMap currentMap;
    private final Player player;
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Bomb> bombs = new ArrayList<>();
    private final List<Explosion> explosions = new ArrayList<>();
    private final List<Block> blocks = new ArrayList<>();
    private final List<AbstractPowerUp> powerUps = new ArrayList<>();
    private final Random random;
    private final List<GameEvent> pendingEvents = new ArrayList<>();
    private final Set<Position> laserHits = new HashSet<>();

    private int score;
    private double timer = TIME_LIMIT;
    private double elapsed;
    private GameState gameState = GameState.PLAYING;
    private int laserPeriodSeen = 1;
    private boolean bossHitThisAttack;
    private int bossesDefeated;
    private int enemiesKilled;
    private int powerUpsCollected;
    private String message = "";
    private double messageTimer;

    public GameWorld(GameMap map, Map<Position, MapLoader.PatrolSpec> patrol, long seed) {
        this.currentMap = map;
        this.random = new Random(seed);
        this.player = new Player(map.getPlayerSpawn());

        Position remoteSpot = map.getInitialBlocks().get(GUARANTEED_REMOTE) != null
                && map.getInitialBlocks().get(GUARANTEED_REMOTE) == 'D' ? GUARANTEED_REMOTE : firstDestructible(map);
        for (Map.Entry<Position, Character> e : map.getInitialBlocks().entrySet()) {
            Position p = e.getKey();
            switch (e.getValue()) {
                case '#' -> blocks.add(new IndestructibleBlock(p));
                case 'R' -> blocks.add(new ReinforcedBlock(p));
                default -> {
                    PowerUpType hidden = p.equals(remoteSpot)
                            ? PowerUpType.REMOTE_DETONATOR
                            : DestructibleBlock.rollHiddenPowerUp(random);
                    blocks.add(new DestructibleBlock(p, hidden));
                }
            }
        }
        for (Map.Entry<Position, PowerUpType> e : map.getInitialPowerUps().entrySet()) {
            powerUps.add(AbstractPowerUp.create(e.getValue(), e.getKey()));
        }
        for (Position spawn : map.getEnemySpawns()) {
            MapLoader.PatrolSpec spec = patrol.getOrDefault(spawn, new MapLoader.PatrolSpec(false, List.of(spawn)));
            enemies.add(spec.chase() ? new ChaseEnemy(spawn, spec.route()) : new PatrolEnemy(spawn, spec.route()));
        }
        enemies.add(new Cerberus(map.getBossSpawn()));
    }

    private static Position firstDestructible(GameMap map) {
        for (Map.Entry<Position, Character> e : map.getInitialBlocks().entrySet()) {
            if (e.getValue() == 'D') return e.getKey();
        }
        return null;
    }

    // ------------------------------------------------------------------ queries

    public GameMap getCurrentMap() { return currentMap; }
    public Player getPlayer() { return player; }
    public GameState getGameState() { return gameState; }
    public int getScore() { return score; }
    public double getTimer() { return timer; }
    public List<Enemy> getEnemies() { return Collections.unmodifiableList(enemies); }
    public List<Bomb> getBombs() { return Collections.unmodifiableList(bombs); }
    public List<Explosion> getExplosions() { return Collections.unmodifiableList(explosions); }
    public List<Block> getBlocks() { return Collections.unmodifiableList(blocks); }
    public List<AbstractPowerUp> getPowerUps() { return Collections.unmodifiableList(powerUps); }

    public Block getBlockAt(Position p) {
        for (Block b : blocks) {
            if (b.isActive() && b.getPosition().equals(p)) return b;
        }
        return null;
    }

    public Bomb getBombAt(Position p) {
        for (Bomb b : bombs) {
            if (b.isActive() && b.getPosition().equals(p)) return b;
        }
        return null;
    }

    public Enemy getEnemyAt(Position p) {
        for (Enemy e : enemies) {
            if (e.isActive() && e.getPosition().equals(p)) return e;
        }
        return null;
    }

    public Boss getBoss() {
        for (Enemy e : enemies) {
            if (e.isActive() && e instanceof Boss b) return b;
        }
        return null;
    }

    public boolean canPlayerEnter(Position p) {
        Tile t = currentMap.getTile(p);
        return t != null && t.isWalkable() && getBlockAt(p) == null && getBombAt(p) == null && getEnemyAt(p) == null;
    }

    /** Enemies may step onto the player (contact) but not onto blocks, bombs or other enemies. */
    public boolean canEnemyEnter(Position p, Enemy self) {
        Tile t = currentMap.getTile(p);
        if (t == null || !t.isWalkable() || getBlockAt(p) != null || getBombAt(p) != null) return false;
        Enemy other = getEnemyAt(p);
        return other == null || other == self;
    }

    /** Something stands on the tile (used before a gate closes). */
    public boolean isOccupied(Position p) {
        return player.getPosition().equals(p) || getEnemyAt(p) != null || getBombAt(p) != null;
    }

    public boolean isInArena(Position p) {
        return p.getX() >= ARENA_X1 && p.getX() <= ARENA_X2 && p.getY() >= ARENA_Y1 && p.getY() <= ARENA_Y2;
    }

    public int remainingEnemies() {
        int n = 0;
        for (Enemy e : enemies) if (e.isActive()) n++;
        return n;
    }

    public int remainingNormalEnemies() {
        int n = 0;
        for (Enemy e : enemies) if (e.isActive() && !e.isBoss()) n++;
        return n;
    }

    public void addScore(int points) { score += points; }

    public void setGameState(GameState state) { gameState = state; }

    // ------------------------------------------------------------------ player actions

    public boolean movePlayer(Direction d) {
        if (gameState != GameState.PLAYING || !player.isAlive() || !player.canMoveNow()) return false;
        player.face(d);
        Position target = player.getPosition().translate(d);
        Enemy blocker = getEnemyAt(target);
        if (blocker != null && blocker.isBoss()) {
            damagePlayer("contact with " + blocker.getName());
            return false;
        }
        if (!canPlayerEnter(target)) return false;
        Position from = player.getPosition();
        player.move(d);
        emit(GameEvent.moved(from, target));
        onPlayerEntered(target);
        return true;
    }

    private void onPlayerEntered(Position p) {
        for (AbstractPowerUp pu : new ArrayList<>(powerUps)) {
            if (pu.isActive() && pu.getPosition().equals(p)) {
                player.collect(pu);
                pu.deactivate();
                powerUps.remove(pu);
                powerUpsCollected++;
                emit(GameEvent.of(GameEvent.Type.POWERUP_COLLECTED, p, pu.getType().getDisplayName(), 0));
            }
        }
        currentMap.getTile(p).onPlayerEnter(this);
        checkLaserHazard();
        checkWin();
    }

    public boolean placeBomb() {
        if (gameState != GameState.PLAYING || !player.isAlive()) return false;
        if (getBombAt(player.getPosition()) != null) {
            setMessage("There is already a bomb here");
            return false;
        }
        try {
            Bomb b = player.placeBomb();
            bombs.add(b);
            emit(GameEvent.of(GameEvent.Type.BOMB_PLACED, b.getPosition(), b.getType().name(), 0));
            return true;
        } catch (ActionException e) {
            setMessage(e.getMessage());
            return false;
        }
    }

    public boolean selectBomb(BombType type) {
        if (gameState != GameState.PLAYING) return false;
        try {
            player.selectBomb(type);
            setMessage(type.getDisplayName() + " selected");
            return true;
        } catch (ActionException e) {
            setMessage(e.getMessage());
            return false;
        }
    }

    public boolean detonate() {
        if (gameState != GameState.PLAYING) return false;
        if (!player.hasRemoteBombs()) {
            setMessage("No Remote Bomb to detonate");
            return false;
        }
        player.detonate();
        return true;
    }

    /** Called by SwitchTile when the player steps on it. */
    public void activateSwitch(Position switchPos) {
        boolean wasRunning = currentMap.getSecurity().isRunning();
        currentMap.getSecurity().onSwitchActivated(currentMap);
        emit(GameEvent.of(GameEvent.Type.SWITCH_ACTIVATED, switchPos, wasRunning ? "reset" : "start", 0));
        emit(GameEvent.of(GameEvent.Type.GATES_OPENED, switchPos));
        emit(GameEvent.of(GameEvent.Type.LASER_OFF, switchPos));
    }

    // ------------------------------------------------------------------ loops (called by GameController)

    public void updatePlayer(double dt) {
        if (gameState != GameState.PLAYING) return;
        player.tick(dt);
        elapsed += dt;
        if (messageTimer > 0) {
            messageTimer -= dt;
            if (messageTimer <= 0) message = "";
        }
    }

    public void updateEnemies(double dt) {
        if (gameState != GameState.PLAYING) return;
        for (Enemy e : new ArrayList<>(enemies)) {
            if (!e.isActive()) continue;
            if (e instanceof Boss b) updateBoss(b, dt);
            else e.update(this, dt);
            if (gameState != GameState.PLAYING) return;
        }
        Enemy touching = getEnemyAt(player.getPosition());
        if (touching != null && !touching.isBoss()) damagePlayer("contact with " + touching.getName());
    }

    private void updateBoss(Boss boss, double dt) {
        BossState before = boss.getState();
        boolean wasVulnerable = boss.isVulnerable();
        if (before == BossState.READY && !(player.isAlive() && isInArena(player.getPosition()))) return;
        try {
            boss.update(this, dt);
        } catch (IllegalStateException ex) {
            // e.g. not enough empty tiles for Missile Barrage: skip this tick and try again later
            System.err.println("[GameWorld] boss attack skipped: " + ex.getMessage());
            return;
        }
        BossState after = boss.getState();
        String attack = boss.getAttackPattern() == null ? "" : boss.getAttackPattern().getName();
        if (after == BossState.WARNING && before != BossState.WARNING) {
            bossHitThisAttack = false;
            emit(GameEvent.withTiles(GameEvent.Type.BOSS_WARNING, boss.getPosition(), attack, boss.getTargetTiles()));
        }
        if (after == BossState.ATTACKING && before != BossState.ATTACKING) {
            emit(GameEvent.withTiles(GameEvent.Type.BOSS_ATTACK, boss.getPosition(), attack, boss.getTargetTiles()));
        }
        // Spec F05.3.1 #6: a player inside the area while the attack is active loses one life.
        if (boss.isAttackActive()) hitPlayerByBoss(boss, attack);
        if (boss.consumeAttackResolution()) hitPlayerByBoss(boss, attack); // covers a very large dt
        if (boss.isVulnerable() && !wasVulnerable) {
            emit(GameEvent.of(GameEvent.Type.BOSS_VULNERABLE, boss.getPosition(), boss.getName(), 0));
        }
    }

    private void hitPlayerByBoss(Boss boss, String attack) {
        if (!bossHitThisAttack && boss.getTargetTiles().contains(player.getPosition())) {
            bossHitThisAttack = damagePlayer(boss.getName() + " " + attack);
        }
    }

    /** Moves an enemy; stepping onto the player is contact damage (F01.2.2 #1). */
    public void moveEnemy(Enemy enemy, Position next) {
        enemy.moveTo(next);
        if (player.isAlive() && next.equals(player.getPosition())) {
            damagePlayer("contact with " + enemy.getName());
        }
    }

    public void updateBombsAndMap(double dt) {
        if (gameState != GameState.PLAYING) return;
        List<Bomb> ready = new ArrayList<>();
        for (Bomb b : bombs) {
            b.tick(dt);
            if (b.shouldExplode()) ready.add(b);
        }
        for (Explosion e : explosions) {
            for (Bomb b : bombs) {
                if (e.covers(b.getPosition()) && !ready.contains(b)) ready.add(b);
            }
        }
        if (!ready.isEmpty()) explodeChain(ready);

        for (Explosion e : new ArrayList<>(explosions)) {
            applyExplosionDamage(e);
            e.tick(dt);
        }
        explosions.removeIf(e -> !e.isActive());

        updateSecurity(dt);
        checkLaserHazard();

        timer = Math.max(0, timer - dt);
        if (timer <= 0 && gameState == GameState.PLAYING) lose("Time is up");
        checkWin();
    }

    private void explodeChain(List<Bomb> seeds) {
        Deque<Bomb> queue = new ArrayDeque<>(seeds);
        Set<Bomb> done = new HashSet<>();
        while (!queue.isEmpty() && done.size() < MAX_CHAIN) {
            Bomb bomb = queue.poll();
            if (!bomb.isActive() || !done.add(bomb)) continue;
            Explosion ex = bomb.explode(this);
            bombs.remove(bomb);
            bomb.getOwner().onBombExploded(bomb);
            explosions.add(ex);
            emit(GameEvent.withTiles(GameEvent.Type.BOMB_EXPLODED, ex.getOrigin(), bomb.getType().name(), ex.getTiles()));
            for (Block block : ex.getDestroyedBlocks()) destroyBlock(block);
            for (Bomb other : new ArrayList<>(bombs)) {
                if (other.isActive() && ex.covers(other.getPosition()) && !done.contains(other)) queue.add(other);
            }
            applyExplosionDamage(ex);
        }
    }

    private void destroyBlock(Block block) {
        block.destroy();
        emit(GameEvent.of(GameEvent.Type.BLOCK_DESTROYED, block.getPosition(), String.valueOf(block.getSymbol()), 0));
        if (block instanceof DestructibleBlock d) {
            AbstractPowerUp drop = d.dropPowerUp();
            if (drop != null) {
                powerUps.add(drop);
                emit(GameEvent.of(GameEvent.Type.POWERUP_SPAWNED, drop.getPosition(), drop.getType().getDisplayName(), 0));
            }
        }
    }

    private void applyExplosionDamage(Explosion e) {
        if (player.isAlive() && !player.isInvulnerable() && e.covers(player.getPosition()) && e.markHit(player)) {
            damagePlayer("explosion");
        }
        for (Enemy enemy : new ArrayList<>(enemies)) {
            if (!enemy.isActive() || !e.covers(enemy.getPosition())) continue;
            if (enemy instanceof Boss boss) {
                if (boss.isVulnerable() && e.markHit(boss)) damageBoss(boss, e.getBossDamage(), e);
            } else if (e.markHit(enemy) && enemy.takeDamage(1, e)) {
                onEnemyKilled(enemy);
            }
        }
    }

    private void onEnemyKilled(Enemy enemy) {
        score += enemy.getScoreValue();
        enemiesKilled++;
        emit(GameEvent.of(GameEvent.Type.ENEMY_KILLED, enemy.getPosition(), enemy.getName(), enemy.getScoreValue()));
    }

    private void damageBoss(Boss boss, int amount, Object source) {
        int before = boss.getHealth();
        boolean defeated = boss.takeDamage(amount, source);
        if (boss.getHealth() == before) return;
        emit(GameEvent.of(GameEvent.Type.BOSS_HIT, boss.getPosition(), boss.getName(), before - boss.getHealth()));
        if (!defeated) return;
        score += boss.getScoreValue();
        bossesDefeated++;
        emit(GameEvent.of(GameEvent.Type.BOSS_DEFEATED, boss.getPosition(), boss.getName(), boss.getScoreValue()));
        Boss next = boss.getSuccessor();
        enemies.remove(boss);
        if (next != null) {
            if (next.getPosition().equals(player.getPosition())) {
                Position free = Pathfinder.nearest(currentMap, next.getPosition(), this::isFloorWithoutBlock,
                        p -> canPlayerEnter(p) && !p.equals(player.getPosition()));
                if (free != null) next.moveTo(free);
            }
            enemies.add(next);
            emit(GameEvent.of(GameEvent.Type.BOSS_SPAWNED, next.getPosition(), next.getName(), 0));
        }
    }

    private boolean isFloorWithoutBlock(Position p) {
        Tile t = currentMap.getTile(p);
        return t != null && t.isWalkable() && getBlockAt(p) == null;
    }

    /** Takes one life (F01.2.2). @return true if a life was actually lost. */
    public boolean damagePlayer(String source) {
        if (gameState != GameState.PLAYING || !player.isAlive() || player.isInvulnerable()) return false;
        boolean dead = player.takeDamage(1, source);
        emit(GameEvent.of(GameEvent.Type.PLAYER_HIT, player.getPosition(), source, player.getLives()));
        if (dead) {
            emit(GameEvent.of(GameEvent.Type.PLAYER_DIED, player.getPosition(), source, 0));
            lose("Out of lives");
            return true;
        }
        Position spawn = currentMap.getPlayerSpawn();
        Position at = Pathfinder.nearest(currentMap, spawn, this::isFloorWithoutBlock, this::isSafeRespawn);
        player.respawn(at != null ? at : spawn);
        setMessage("Hit by " + source + "! Lives left: " + player.getLives());
        return true;
    }

    private boolean isSafeRespawn(Position p) {
        if (!canPlayerEnter(p)) return false;
        for (Explosion e : explosions) if (e.covers(p)) return false;
        return true;
    }

    private void updateSecurity(double dt) {
        SecuritySystem sec = currentMap.getSecurity();
        boolean warningBefore = sec.isWarning();
        boolean lasersBack = sec.update(currentMap, dt);
        if (!warningBefore && sec.isWarning()) emit(GameEvent.of(GameEvent.Type.LASER_WARNING, null));
        if (lasersBack) emit(GameEvent.of(GameEvent.Type.LASER_ACTIVE, null));
        boolean closedAny = false;
        for (GateTile g : currentMap.getGates()) {
            if (g.isClosePending() && !isOccupied(g.getPosition())) {
                g.closeNow();
                closedAny = true;
            }
        }
        if (closedAny) emit(GameEvent.of(GameEvent.Type.GATES_CLOSED, null));
        if (sec.getLaserPeriod() != laserPeriodSeen) {
            laserPeriodSeen = sec.getLaserPeriod();
            laserHits.clear();
        }
    }

    /** An active laser hurts the player once per laser per active period (F07.3.5). */
    private void checkLaserHazard() {
        Position p = player.getPosition();
        Tile t = currentMap.getTile(p);
        if (t != null && t.isHazardActive() && !laserHits.contains(p) && damagePlayer("Laser Trap")) {
            laserHits.add(p);
        }
    }

    /** WIN when every enemy and boss is gone and the player stands on the exit (F09.4). */
    public void checkWin() {
        if (gameState != GameState.PLAYING || remainingEnemies() > 0) return;
        if (!player.getPosition().equals(currentMap.getExit())) return;
        int bonus = player.getLives() * 100 + (int) Math.floor(timer) * 10;
        score += bonus;
        gameState = GameState.WIN;
        emit(GameEvent.of(GameEvent.Type.GAME_WON, player.getPosition(), "Bonus", bonus));
    }

    private void lose(String reason) {
        gameState = GameState.LOSE;
        emit(GameEvent.of(GameEvent.Type.GAME_LOST, player.getPosition(), reason, 0));
    }

    public void tickTimer(double dt) {
        timer = Math.max(0, timer - dt);
    }

    // ------------------------------------------------------------------ events and snapshot

    private void setMessage(String text) {
        message = text;
        messageTimer = 2.5;
        emit(GameEvent.of(GameEvent.Type.MESSAGE, null, text, 0));
    }

    public String getMessage() { return message; }

    private void emit(GameEvent e) {
        pendingEvents.add(e);
    }

    /** Returns and clears the events produced since the last call. */
    public List<GameEvent> drainEvents() {
        if (pendingEvents.isEmpty()) return List.of();
        List<GameEvent> out = new ArrayList<>(pendingEvents);
        pendingEvents.clear();
        return out;
    }

    public GameSnapshot snapshot() {
        List<GameSnapshot.TileView> tiles = new ArrayList<>(currentMap.getWidth() * currentMap.getHeight());
        for (int y = 0; y < currentMap.getHeight(); y++) {
            for (int x = 0; x < currentMap.getWidth(); x++) {
                Tile t = currentMap.getTile(new Position(x, y));
                if (t instanceof GateTile g) {
                    tiles.add(new GameSnapshot.TileView(GameSnapshot.TileKind.GATE, g.isOpen(), g.isClosePending(), null));
                } else if (t instanceof LaserTrapTile l) {
                    tiles.add(new GameSnapshot.TileView(GameSnapshot.TileKind.LASER, false, false, l.getState()));
                } else if (t instanceof SwitchTile) {
                    tiles.add(new GameSnapshot.TileView(GameSnapshot.TileKind.SWITCH, false, false, null));
                } else if (t instanceof ExitTile) {
                    tiles.add(new GameSnapshot.TileView(GameSnapshot.TileKind.EXIT, false, false, null));
                } else {
                    tiles.add(new GameSnapshot.TileView(GameSnapshot.TileKind.FLOOR, false, false, null));
                }
            }
        }
        GameSnapshot.PlayerView pv = new GameSnapshot.PlayerView(player.getId(), player.getPosition(),
                player.getDirection(), player.getLives(), player.getBombCapacity(), player.getActiveBombs(),
                player.getBlastRange(), player.getSpeed(), player.getSpeedLevel(), player.isInvulnerable(),
                player.getInvulnerableTimer(), player.getSelectedBomb(), player.isRemoteUnlocked(), player.isAlive());

        List<GameSnapshot.EnemyView> ev = new ArrayList<>();
        GameSnapshot.BossView bv = null;
        for (Enemy e : enemies) {
            if (!e.isActive()) continue;
            if (e instanceof Boss b) {
                boolean showTargets = b.getState() == BossState.WARNING || b.getState() == BossState.ATTACKING;
                String attack = b.getAttackPattern() == null ? "" : b.getAttackPattern().getName();
                bv = new GameSnapshot.BossView(b.getId(), b.getPosition(), b.getName(), b.getHealth(),
                        b.getMaxHealth(), b.getCurrentPhase(), b.getState(), b.getStateTimer(), b.isVulnerable(),
                        attack, showTargets ? new LinkedHashSet<>(b.getTargetTiles()) : Set.of());
            } else if (e instanceof NormalEnemy n) {
                ev.add(new GameSnapshot.EnemyView(n.getId(), n.getPosition(), n.getDirection(),
                        n instanceof ChaseEnemy ? "CHASE" : "PATROL", n.isChasing()));
            }
        }
        List<GameSnapshot.BombView> bv2 = new ArrayList<>();
        for (Bomb b : bombs) {
            if (b.isActive()) bv2.add(new GameSnapshot.BombView(b.getId(), b.getPosition(), b.getType(), b.getFuseProgress()));
        }
        List<GameSnapshot.ExplosionView> xv = new ArrayList<>();
        for (Explosion x : explosions) {
            xv.add(new GameSnapshot.ExplosionView(x.getId(), x.getOrigin(), x.getTiles(), x.getProgress(), x.getBombType()));
        }
        List<GameSnapshot.BlockView> blv = new ArrayList<>();
        for (Block b : blocks) {
            if (b.isActive()) blv.add(new GameSnapshot.BlockView(b.getId(), b.getPosition(), b.getSymbol()));
        }
        List<GameSnapshot.PowerUpView> pu = new ArrayList<>();
        for (AbstractPowerUp p : powerUps) {
            if (p.isActive()) pu.add(new GameSnapshot.PowerUpView(p.getId(), p.getPosition(), p.getType()));
        }
        SecuritySystem sec = currentMap.getSecurity();
        return new GameSnapshot(currentMap.getWidth(), currentMap.getHeight(), List.copyOf(tiles), pv,
                List.copyOf(ev), bv, List.copyOf(bv2), List.copyOf(xv), List.copyOf(blv), List.copyOf(pu),
                score, timer, gameState, sec.isRunning(), sec.getRemaining(), sec.isWarning(),
                remainingNormalEnemies(), bossesDefeated, enemiesKilled, powerUpsCollected, elapsed, message);
    }
}
