package view;

import bomb.Bomb;
import common.GameState;
import common.Position;
import enemy.Boss;
import enemy.Enemy;
import java.util.HashSet;
import java.util.Set;
import map.GameMap;
import map.SecuritySystem;
import player.Player;
import powerup.AbstractPowerUp;
import world.GameWorld;

public class ConsoleRenderer {
    public static final String CLEAR_SCREEN = "\033[H\033[2J";
    private static final String CURSOR_HOME = "\033[H";
    private static final String CLEAR_LINE = "\033[K";
    private static final String CLEAR_BELOW = "\033[J";

    public String render(GameWorld world, boolean rawMode, String error) {
        StringBuilder sb = new StringBuilder(CURSOR_HOME);
        line(sb, "=== NANGOR BLAST : Black Fortress ===");
        appendGrid(sb, world);
        appendHud(sb, world);
        appendOverlay(sb, world);
        if (error != null) {
            line(sb, "Error: " + error);
        }
        line(sb, "WASD/panah gerak | Spasi bomb | 1 normal  2 pumped  3 remote | Q detonate | P pause");
        if (!rawMode) {
            line(sb, "(Ketik tombol lalu tekan Enter)");
        }
        line(sb, "Legenda: P player  E enemy  B boss  * ledakan  ! peringatan  % serangan boss");
        line(sb, "Bomb   : o Normal  O Pumped  Q Remote");
        line(sb, "         # D blok  S switch  G/g gate  L/l laser  X exit  + f s r h power-up");
        sb.append(CLEAR_BELOW);
        return sb.toString();
    }

    private void appendGrid(StringBuilder sb, GameWorld world) {
        GameMap map = world.getCurrentMap();
        Set<Position> warningTiles = new HashSet<>();
        Set<Position> attackTiles = new HashSet<>();
        Boss boss = world.getActiveBoss();
        if (boss != null && boss.isWarning()) {
            warningTiles.addAll(boss.getTargetTiles());
        }
        if (boss != null && boss.isAttackActive()) {
            attackTiles.addAll(boss.getTargetTiles());
        }
        for (int y = 0; y < map.getHeight(); y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < map.getWidth(); x++) {
                Position p = new Position(x, y);
                row.append(symbolAt(world, p, warningTiles, attackTiles)).append(' ');
            }
            line(sb, row.toString());
        }
    }

    private char symbolAt(GameWorld world, Position p, Set<Position> warningTiles, Set<Position> attackTiles) {
        Player player = world.getPlayer();
        if (player.getPosition().equals(p)) {
            return player.getSymbol();
        }
        Enemy enemy = world.getEnemyAt(p);
        if (enemy != null) {
            return enemy.getSymbol();
        }
        if (world.isCoveredByExplosion(p)) {
            return '*';
        }
        if (attackTiles.contains(p)) {
            return '%';
        }
        if (warningTiles.contains(p)) {
            return '!';
        }
        Bomb bomb = world.getBombAt(p);
        if (bomb != null) {
            return bomb.getSymbol();
        }
        if (world.getBlockAt(p) != null) {
            return world.getBlockAt(p).getSymbol();
        }
        AbstractPowerUp powerUp = world.getPowerUpAt(p);
        if (powerUp != null) {
            return powerUp.getSymbol();
        }
        return world.getCurrentMap().getTile(p).getSymbol();
    }

    private void appendHud(StringBuilder sb, GameWorld world) {
        Player player = world.getPlayer();
        line(sb, String.format("Nyawa: %d/%d   Score: %d   Waktu: %ds   Musuh tersisa: %d",
                player.getLives(), Player.MAX_LIVES, world.getScore(), (int) Math.ceil(world.getTimer()),
                world.remainingEnemies()));
        line(sb, String.format("Bomb: %s (%d/%d aktif)   Range: %d   Speed: +%d%%   Remote: %s%s",
                player.getSelectedBomb().getDisplayName(), player.getActiveBombs(), player.getBombCapacity(),
                player.getBlastRange(), player.getSpeedBonusPercent(),
                player.isRemoteUnlocked() ? "terbuka" : "terkunci",
                player.isInvulnerable() ? "   [KEBAL]" : ""));
        Boss boss = world.getActiveBoss();
        if (boss != null) {
            String attack = boss.getAttackPattern() == null ? "-" : boss.getAttackPattern().getName();
            line(sb, String.format("Boss: %s HP %d/%d Fase %d | %s (%s)%s",
                    boss.getName(), boss.getHealth(), boss.getMaxHealth(), boss.getCurrentPhase(),
                    world.isBossWaiting(boss) ? "MENUNGGU (masuk arena untuk bertarung)" : boss.getState(), attack, boss.isVulnerable() ? " | RENTAN!" : ""));
        } else {
            line(sb, "Boss: semua boss sudah dikalahkan");
        }
        SecuritySystem security = world.getCurrentMap().getSecurity();
        if (security.isActive()) {
            line(sb, String.format("Security: Gate terbuka, laser mati (%.1fs)%s",
                    security.getRemaining(), security.isWarning() ? " - LASER SEGERA AKTIF!" : ""));
        } else {
            line(sb, "Security: Gate tertutup, laser aktif");
        }
        line(sb, "Pesan: " + world.getMessage());
    }

    private void appendOverlay(StringBuilder sb, GameWorld world) {
        GameState state = world.getGameState();
        if (state == GameState.PAUSED) {
            line(sb, ">>> PAUSED <<<   [P] Lanjut   [T] Restart   [M] Menu utama");
        } else if (state == GameState.WIN) {
            line(sb, ">>> MENANG! <<<   Score akhir: " + world.getScore() + "   [Enter] Menu utama   [T] Main lagi");
        } else if (state == GameState.LOSE) {
            String reason = world.getPlayer().getLives() <= 0 ? "Nyawa habis" : "Waktu habis";
            line(sb, ">>> KALAH (" + reason + ") <<<   Score akhir: " + world.getScore()
                    + "   [Enter] Menu utama   [T] Main lagi");
        } else {
            line(sb, "");
        }
    }

    private void line(StringBuilder sb, String text) {
        sb.append(text).append(CLEAR_LINE).append('\n');
    }
}
