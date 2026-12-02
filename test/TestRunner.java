import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Small test runner without external libraries. Run with `make test`. */
public class TestRunner {
    private interface Test {
        void run() throws Exception;
    }

    private static final Map<String, Test> TESTS = new LinkedHashMap<>();

    public static void main(String[] args) {
        register();
        int pass = 0;
        List<String> failed = new ArrayList<>();
        for (Map.Entry<String, Test> t : TESTS.entrySet()) {
            try {
                t.getValue().run();
                pass++;
                System.out.println("PASS  " + t.getKey());
            } catch (Throwable e) {
                failed.add(t.getKey());
                System.out.println("FAIL  " + t.getKey() + " -> " + e);
            }
        }
        System.out.println("\n" + pass + " passed, " + failed.size() + " failed");
        System.exit(failed.isEmpty() ? 0 : 1);
    }

    // ------------------------------------------------------------------ helpers

    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    static void equal(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected + " but was " + actual);
        }
    }

    static Position p(int x, int y) { return new Position(x, y); }

    static GameMap mapE() throws InvalidMapException {
        return new MapLoader().load("config/map_e.txt");
    }

    static GameWorld world() throws InvalidMapException {
        MapLoader loader = new MapLoader();
        return new GameWorld(loader.load("config/map_e.txt"), loader.loadPatrolRoutes("config/map_e_patrol.txt"), 42);
    }

    /** Puts the player on a tile and clears the respawn invulnerability. */
    static void teleport(GameWorld w, Position at) {
        w.getPlayer().respawn(at);
        w.getPlayer().tick(Player.INVULNERABLE_TIME + 0.1);
    }

    static void runMap(GameWorld w, double seconds) {
        for (int i = 0; i < Math.round(seconds / 0.05); i++) w.updateBombsAndMap(0.05);
    }

    static void runEnemies(GameWorld w, double seconds) {
        for (int i = 0; i < Math.round(seconds / 0.05); i++) w.updateEnemies(0.05);
    }

    static void killNormalEnemies(GameWorld w) {
        for (Enemy e : w.getEnemies()) if (!e.isBoss()) e.takeDamage(1, null);
    }

    static List<String> rows(String... r) { return List.of(r); }

    /** Keeps the player in the arena (refreshing invulnerability) until the boss is vulnerable. */
    static void waitUntilVulnerable(GameWorld w, Boss boss) {
        teleport(w, p(11, 6));
        for (int i = 0; i < 400 && !boss.isVulnerable(); i++) {
            w.getPlayer().respawn(new Position(11, 6));
            runEnemies(w, 0.05);
        }
        check(boss.isVulnerable(), "boss became vulnerable");
    }

    static final List<String> MAP_E = rows(
            "##############", "#P..D...L...X#", "#.##.##.##.E.#", "#.E.S..G..L..#", "###.###.###..#",
            "#D..L...D.E..#", "#.##.###.##..#", "#...S..G.B...#", "#E....D....E.#", "##############");

    // ------------------------------------------------------------------ tests

    static void register() {
        TESTS.put("Map E loads with the right spawns", () -> {
            GameMap m = mapE();
            equal(14, m.getWidth(), "width");
            equal(10, m.getHeight(), "height");
            equal(p(1, 1), m.getPlayerSpawn(), "player spawn");
            equal(p(9, 7), m.getBossSpawn(), "boss spawn");
            equal(p(12, 1), m.getExit(), "exit");
            equal(5, m.getEnemySpawns().size(), "enemy spawns");
            equal(2, m.getGates().size(), "gates");
            equal(3, m.getLasers().size(), "lasers");
        });

        TESTS.put("Invalid maps are rejected", () -> {
            List<String> shortMap = new ArrayList<>(MAP_E);
            shortMap.remove(9);
            expectInvalid(shortMap, "9 rows");
            List<String> fourEnemies = new ArrayList<>(MAP_E);
            fourEnemies.set(8, "#.....D....E.#");
            expectInvalid(fourEnemies, "4 enemies");
            List<String> unknown = new ArrayList<>(MAP_E);
            unknown.set(3, "#.E.S..G..Z..#");
            expectInvalid(unknown, "unknown symbol");
            List<String> walledExit = new ArrayList<>(MAP_E);
            walledExit.set(1, "#P..D...L..#X#");
            walledExit.set(2, "#.##.##.##.E##");
            expectInvalid(walledExit, "exit unreachable");
        });

        TESTS.put("Explosion stops at blocks and breaks the Destructible Block", () -> {
            GameWorld w = world();
            teleport(w, p(3, 1));
            check(w.placeBomb(), "bomb placed");
            teleport(w, p(1, 2));
            runMap(w, 2.9);
            equal(1, w.getBombs().size(), "still waiting after 2.9 s");
            runMap(w, 0.15);
            equal(0, w.getBombs().size(), "exploded after 3 s");
            Explosion e = w.getExplosions().get(0);
            check(e.covers(p(3, 1)) && e.covers(p(2, 1)), "centre and left arm");
            check(!e.covers(p(4, 1)), "block tile is not part of the explosion");
            check(!e.covers(p(3, 2)), "wall tile is not part of the explosion");
            check(w.getBlockAt(p(4, 1)) == null, "Destructible Block destroyed");
            equal(0, w.getPlayer().getActiveBombs(), "capacity returned");
            runMap(w, 0.55);
            check(w.getExplosions().isEmpty(), "explosion lasts 0.5 s");
        });

        TESTS.put("Pumped Bomb: fuse 4.5 s, range +2 (max 7), boss damage 2", () -> {
            Player pl = new Player(p(1, 1));
            PumpedBomb b = new PumpedBomb(p(1, 1), pl);
            equal(3, b.getBlastRange(), "range 1 + 2");
            equal(4.5, b.getFuseTime(), "fuse");
            equal(2, b.getBossDamage(), "boss damage");
            check(b.canDestroyReinforced(), "breaks reinforced blocks");
            for (int i = 0; i < 10; i++) pl.increaseBlastRange();
            equal(7, new PumpedBomb(p(1, 1), pl).getBlastRange(), "capped at 7");
            check(!new RemoteBomb(p(1, 1), pl).usesFuse(), "remote has no fuse");
        });

        TESTS.put("Gate stops explosions only while closed", () -> {
            GameWorld w = world();
            w.getPlayer().selectBomb(BombType.PUMPED);
            teleport(w, p(5, 3));
            w.placeBomb();
            teleport(w, p(1, 1));
            runMap(w, 4.55);
            Explosion e = w.getExplosions().get(0);
            check(e.covers(p(6, 3)), "reaches the tile before the gate");
            check(!e.covers(p(7, 3)), "closed gate blocks");
        });

        TESTS.put("Chain reaction triggers the second bomb", () -> {
            GameWorld w = world();
            w.getPlayer().increaseBombCapacity();
            teleport(w, p(5, 1));
            w.placeBomb();
            teleport(w, p(6, 1));
            w.placeBomb();
            teleport(w, p(1, 1));
            runMap(w, 3.05);
            equal(0, w.getBombs().size(), "both exploded");
            equal(2, w.getExplosions().size(), "two explosions");
        });

        TESTS.put("Power-ups stop at their caps", () -> {
            Player pl = new Player(p(1, 1));
            for (int i = 0; i < 10; i++) {
                pl.collect(new BombUp(p(0, 0)));
                pl.collect(new FireUp(p(0, 0)));
                pl.collect(new SpeedUp(p(0, 0)));
                pl.collect(new Heart(p(0, 0)));
            }
            equal(3, pl.getBombCapacity(), "bomb capacity");
            equal(5, pl.getBlastRange(), "blast range");
            equal(5, pl.getLives(), "lives");
            equal(Player.BASE_SPEED * 2, pl.getSpeed(), "speed +100%");
            check(!pl.collect(new BombUp(p(0, 0))), "returns false at max");
            check(pl.collect(new RemoteDetonator(p(0, 0))), "remote unlocks");
            check(pl.isRemoteUnlocked(), "remote unlocked");
        });

        TESTS.put("Remote bomb needs the detonator and explodes on detonate()", () -> {
            GameWorld w = world();
            check(!w.selectBomb(BombType.REMOTE), "locked at start");
            w.getPlayer().unlockRemote();
            check(w.selectBomb(BombType.REMOTE), "unlocked");
            teleport(w, p(3, 1));
            w.placeBomb();
            teleport(w, p(1, 2));
            runMap(w, 10);
            equal(1, w.getBombs().size(), "no fuse");
            check(w.detonate(), "detonate");
            runMap(w, 0.05);
            equal(0, w.getBombs().size(), "exploded");
        });

        TESTS.put("Destructible Block drop chance is about 30% (seeded)", () -> {
            Random r = new Random(7);
            int drops = 0;
            for (int i = 0; i < 10000; i++) if (DestructibleBlock.rollHiddenPowerUp(r) != null) drops++;
            check(drops > 2800 && drops < 3200, "drops = " + drops);
        });

        TESTS.put("Guaranteed Remote Detonator under block (9,6)", () -> {
            GameWorld w = world();
            DestructibleBlock b = (DestructibleBlock) w.getBlockAt(GameWorld.GUARANTEED_REMOTE);
            equal(PowerUpType.REMOTE_DETONATOR, b.getHiddenPowerUp(), "hidden power-up");
        });

        TESTS.put("Switch: gates open, lasers off 6 s, warning at 5 s, gates close when empty", () -> {
            GameWorld w = world();
            teleport(w, p(3, 3));
            check(w.movePlayer(Direction.RIGHT), "step on switch");
            GameMap m = w.getCurrentMap();
            m.getGates().forEach(g -> check(g.isOpen(), "gate open"));
            m.getLasers().forEach(l -> equal(LaserState.OFF, l.getState(), "laser off"));
            teleport(w, p(7, 3)); // stand on a gate
            runMap(w, 4.9);
            check(!m.getSecurity().isWarning(), "no warning before 5 s");
            runMap(w, 0.2);
            check(m.getSecurity().isWarning(), "warning after 5 s");
            m.getLasers().forEach(l -> equal(LaserState.WARNING, l.getState(), "laser warning"));
            runMap(w, 1.0);
            m.getLasers().forEach(l -> equal(LaserState.ACTIVE, l.getState(), "laser back on"));
            GateTile occupied = (GateTile) m.getTile(p(7, 3));
            check(occupied.isOpen() && occupied.isClosePending(), "gate waits for the player");
            check(!((GateTile) m.getTile(p(7, 7))).isOpen(), "empty gate closed");
            teleport(w, p(8, 3));
            runMap(w, 0.05);
            check(!occupied.isOpen(), "closes once empty");
        });

        TESTS.put("Stepping on the switch again resets the 6 s", () -> {
            GameWorld w = world();
            teleport(w, p(3, 3));
            w.movePlayer(Direction.RIGHT);
            runMap(w, 4.0);
            w.getPlayer().tick(1);
            w.movePlayer(Direction.LEFT);
            w.getPlayer().tick(1);
            w.movePlayer(Direction.RIGHT);
            equal(6.0, w.getCurrentMap().getSecurity().getRemaining(), "reset to 6 s");
        });

        TESTS.put("Laser hurts once per laser per active period", () -> {
            GameWorld w = world();
            teleport(w, p(7, 1));
            w.movePlayer(Direction.RIGHT); // onto laser (8,1)
            equal(2, w.getPlayer().getLives(), "first hit");
            teleport(w, p(8, 1));
            runMap(w, 0.1);
            equal(2, w.getPlayer().getLives(), "same laser, same period");
        });

        TESTS.put("Invulnerable for 1.5 s after respawn", () -> {
            GameWorld w = world();
            check(w.damagePlayer("test"), "first hit");
            check(w.getPlayer().isInvulnerable(), "invulnerable after respawn");
            check(!w.damagePlayer("test"), "no damage while invulnerable");
            w.getPlayer().tick(1.4);
            check(w.getPlayer().isInvulnerable(), "still invulnerable at 1.4 s");
            w.getPlayer().tick(0.2);
            check(!w.getPlayer().isInvulnerable(), "over after 1.5 s");
        });

        TESTS.put("Boss waits outside the arena, then WARNING -> ATTACKING -> COOLDOWN", () -> {
            GameWorld w = world();
            killNormalEnemies(w);
            Boss boss = w.getBoss();
            runEnemies(w, 2);
            equal(BossState.READY, boss.getState(), "idle while player is far away");
            teleport(w, p(11, 6));
            runEnemies(w, 0.05);
            equal(BossState.WARNING, boss.getState(), "warning when player enters arena");
            check(!boss.getTargetTiles().isEmpty(), "targets locked");
            runEnemies(w, 1.0);
            equal(BossState.ATTACKING, boss.getState(), "attack after 1 s");
        });

        TESTS.put("Boss: immune until vulnerable, vulnerable only 4 s, phase 2 at half health", () -> {
            GameWorld w = world();
            killNormalEnemies(w);
            Boss cerberus = w.getBoss();
            check(!cerberus.takeDamage(2, null), "immune when not vulnerable");
            equal(4, cerberus.getHealth(), "no damage");
            waitUntilVulnerable(w, cerberus);
            equal(BossState.COOLDOWN, cerberus.getState(), "vulnerable during cooldown");
            cerberus.takeDamage(2, null);
            equal(2, cerberus.getCurrentPhase(), "phase 2 at half health");
            runEnemies(w, 4.05);
            check(!cerberus.isVulnerable(), "vulnerable for 4 s only");
        });

        TESTS.put("Explosion hits vulnerable boss; defeat gives 250 and spawns Altair", () -> {
            GameWorld w = world();
            killNormalEnemies(w);
            Boss cerberus = w.getBoss();
            w.getPlayer().unlockRemote();
            w.selectBomb(BombType.REMOTE);
            teleport(w, p(10, 7));
            w.placeBomb();
            waitUntilVulnerable(w, cerberus);
            cerberus.takeDamage(3, null);
            equal(1, cerberus.getHealth(), "one health left");
            int before = w.getScore();
            teleport(w, p(12, 8));
            check(w.detonate(), "detonate");
            runMap(w, 0.05);
            check(!cerberus.isActive(), "Cerberus defeated by the explosion");
            equal(before + 250, w.getScore(), "250 points");
            Boss altair = w.getBoss();
            check(altair instanceof Altair, "Altair spawned");
            equal(p(9, 7), altair.getPosition(), "same arena");
        });

        TESTS.put("Altair phase 2 only uses X-Beam", () -> {
            GameWorld w = world();
            killNormalEnemies(w);
            Boss cerberus = w.getBoss();
            waitUntilVulnerable(w, cerberus);
            cerberus.takeDamage(4, null);
            Boss altair = cerberus.getSuccessor();
            teleport(w, p(11, 6));
            for (int round = 0; round < 3; round++) {
                for (int i = 0; i < 400 && altair.getState() != BossState.WARNING; i++) altair.update(w, 0.05);
                if (altair.getCurrentPhase() == 2) check(altair.getAttackPattern() instanceof XBeam, "X-Beam only");
                for (int i = 0; i < 400 && !altair.isVulnerable(); i++) altair.update(w, 0.05);
                if (altair.getCurrentPhase() == 1) altair.takeDamage(2, null);
            }
            equal(2, altair.getCurrentPhase(), "reached phase 2");
        });

        TESTS.put("Cerberus and Altair: 4 health, 250 points each", () -> {
            Cerberus c = new Cerberus(p(9, 7));
            Boss next = c.getSuccessor();
            equal("Altair", next.getName(), "successor");
            equal(4, c.getMaxHealth(), "cerberus health");
            equal(4, next.getMaxHealth(), "altair health");
            equal(250, c.getScoreValue(), "cerberus score");
            equal(250, next.getScoreValue(), "altair score");
            check(next.getSuccessor() == null, "Altair is the last boss");
        });

        TESTS.put("X-Beam is a + shape through the player", () -> {
            GameWorld w = world();
            teleport(w, p(11, 6));
            Set<Position> tiles = new XBeam().getTargetTiles(w, new Altair(p(9, 7)));
            check(tiles.contains(p(11, 6)), "player tile");
            check(tiles.contains(p(12, 6)) && tiles.contains(p(11, 5)) && tiles.contains(p(11, 8)), "row and column");
            check(!tiles.contains(p(12, 7)), "no diagonal");
        });

        TESTS.put("WIN needs every enemy and boss gone plus the exit; bonus added", () -> {
            GameWorld w = world();
            teleport(w, p(12, 1));
            w.checkWin();
            equal(GameState.PLAYING, w.getGameState(), "not yet: enemies left");
            for (Enemy e : w.getEnemies()) e.deactivate();
            w.checkWin();
            equal(GameState.WIN, w.getGameState(), "win");
            check(w.getScore() >= 3 * 100 + 299 * 10, "bonus lives*100 + seconds*10");
        });

        TESTS.put("LOSE when lives run out or time runs out", () -> {
            GameWorld w = world();
            for (int i = 0; i < 3; i++) {
                w.getPlayer().tick(2);
                w.damagePlayer("test");
            }
            equal(GameState.LOSE, w.getGameState(), "no lives");
            GameWorld w2 = world();
            w2.tickTimer(299.99);
            runMap(w2, 0.05);
            equal(GameState.LOSE, w2.getGameState(), "time up");
        });

        TESTS.put("Controller: pause stops the timer, threads stop on shutdown", () -> {
            GameController c = new GameController();
            c.startGame();
            Thread.sleep(250);
            check(c.getSnapshot().timer() < 300, "timer runs");
            c.pauseGame();
            double t = c.getSnapshot().timer();
            Thread.sleep(250);
            equal(GameState.PAUSED, c.getState(), "paused");
            check(Math.abs(c.getSnapshot().timer() - t) < 1e-9, "timer frozen");
            c.resumeGame();
            c.move(Direction.RIGHT);
            Thread.sleep(50);
            equal(p(2, 1), c.getSnapshot().player().position(), "moved after resume");
            c.shutdown();
            Thread.sleep(100);
            for (Thread th : Thread.getAllStackTraces().keySet()) {
                check(!th.getName().endsWith("-loop") || !th.isAlive(), "thread still alive: " + th.getName());
            }
        });
    }

    private static void expectInvalid(List<String> lines, String what) {
        try {
            new MapLoader().parse(lines);
        } catch (InvalidMapException e) {
            return;
        }
        throw new AssertionError("map should be invalid: " + what);
    }
}
