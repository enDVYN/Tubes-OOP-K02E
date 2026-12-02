import java.util.ArrayList;
import java.util.List;

/** Draws a GameSnapshot as ASCII text (F09.3 "Print Map"). No game logic here. */
public class ConsoleView {

    public List<String> render(GameSnapshot s) {
        char[][] grid = new char[s.height()][s.width()];
        for (int y = 0; y < s.height(); y++) {
            for (int x = 0; x < s.width(); x++) grid[y][x] = tileSymbol(s.tileAt(x, y));
        }
        for (GameSnapshot.BlockView b : s.blocks()) put(grid, b.position(), b.kind());
        for (GameSnapshot.PowerUpView p : s.powerUps()) put(grid, p.position(), p.type().getSymbol());
        for (GameSnapshot.BombView b : s.bombs()) put(grid, b.position(), bombSymbol(b.type()));
        if (s.boss() != null) {
            boolean warning = s.boss().state() == BossState.WARNING;
            for (Position t : s.boss().targetTiles()) put(grid, t, warning ? '!' : '%');
        }
        for (GameSnapshot.ExplosionView e : s.explosions()) {
            for (Position t : e.tiles()) put(grid, t, '*');
        }
        for (GameSnapshot.EnemyView e : s.enemies()) put(grid, e.position(), 'E');
        if (s.boss() != null) put(grid, s.boss().position(), 'B');
        if (s.player() != null && s.player().alive()) put(grid, s.player().position(), 'P');

        List<String> out = new ArrayList<>();
        for (char[] row : grid) {
            StringBuilder sb = new StringBuilder();
            for (char c : row) sb.append(c).append(' ');
            out.add(sb.toString());
        }
        GameSnapshot.PlayerView p = s.player();
        out.add("");
        out.add(String.format("Lives %d  Score %d  Time %d  Bomb %s (%d/%d)  Range %d  Speed +%d%%",
                p.lives(), s.score(), (int) Math.ceil(s.timer()), p.selectedBomb(), p.activeBombs(),
                p.bombCapacity(), p.blastRange(), p.speedLevel() * 50));
        String boss = s.boss() == null ? "-" : s.boss().name() + " HP " + s.boss().health() + "/"
                + s.boss().maxHealth() + " " + s.boss().state() + (s.boss().vulnerable() ? " VULNERABLE" : "");
        out.add("Enemies " + s.normalEnemiesLeft() + "  Boss " + boss + "  Switch "
                + (s.securityRunning() ? String.format("%.1fs", s.securityRemaining()) : "-"));
        if (!s.message().isEmpty()) out.add(">> " + s.message());
        out.add("WASD move | SPACE bomb | 1/2/3 bomb type | E detonate | P pause");
        return out;
    }

    private static void put(char[][] grid, Position p, char c) {
        if (p.getY() >= 0 && p.getY() < grid.length && p.getX() >= 0 && p.getX() < grid[0].length) {
            grid[p.getY()][p.getX()] = c;
        }
    }

    private static char tileSymbol(GameSnapshot.TileView t) {
        return switch (t.kind()) {
            case FLOOR -> '.';
            case EXIT -> 'X';
            case SWITCH -> 'S';
            case GATE -> t.gateOpen() ? 'g' : 'G';
            case LASER -> switch (t.laser()) {
                case ACTIVE -> 'L';
                case WARNING -> 'l';
                case OFF -> '_';
            };
        };
    }

    private static char bombSymbol(BombType t) {
        return switch (t) {
            case NORMAL -> 'o';
            case PUMPED -> 'O';
            case REMOTE -> '@';
        };
    }
}
