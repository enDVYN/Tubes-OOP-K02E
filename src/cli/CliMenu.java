import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Minimal CLI (required by the spec). On Linux/macOS it switches the terminal to raw mode
 * with `stty` so keys work without Enter; on Windows it reads whole lines instead.
 * Further polishing of the CLI is left to Jeremy (see TEAM_HANDOFF.md).
 */
public class CliMenu {
    private static final String CLEAR = "\u001b[H\u001b[2J";

    private final GameController controller;
    private final ConsoleView view = new ConsoleView();
    private final InputStream in = System.in;
    private final boolean raw;

    public CliMenu(GameController controller) {
        this.controller = controller;
        this.raw = enableRawMode();
    }

    public void run() {
        try {
            mainMenu();
        } finally {
            if (raw) runStty("sane");
            controller.shutdown();
            System.out.println("\nThanks for playing Nangor Blast!");
        }
    }

    private void mainMenu() {
        String error = "";
        while (true) {
            System.out.print((raw ? CLEAR : "\n") + "=== NANGOR BLAST - Map E: Black Fortress ===\n"
                    + "1. Start Game\n2. How to Play\n3. Exit\n" + (error.isEmpty() ? "" : "! " + error + "\n")
                    + "Choose (1-3): ");
            System.out.flush();
            int c = readKey();
            if (c < 0) return;
            switch (c) {
                case '1' -> {
                    error = "";
                    try {
                        controller.startGame();
                        if (!playLoop()) return;
                    } catch (InvalidMapException e) {
                        error = "Map is not valid: " + e.getMessage();
                    }
                }
                case '2' -> {
                    error = "";
                    showHowToPlay();
                }
                case '3' -> {
                    return;
                }
                default -> error = "Invalid choice '" + (char) c + "'. Please enter 1, 2 or 3.";
            }
        }
    }

    private void showHowToPlay() {
        System.out.print((raw ? CLEAR : "\n")
                + "Goal: defeat 5 Normal Enemies, Cerberus and then Altair, then reach the exit X within 300 s.\n"
                + "Controls: W A S D move, SPACE bomb, 1/2/3 Normal/Pumped/Remote, E detonate, P pause.\n"
                + "Switch S opens every gate and turns lasers off for 6 s (they blink from second 5).\n"
                + "The boss attacks when you enter its arena; '!' marks where it will hit.\n"
                + "Press any key to go back...");
        System.out.flush();
        readKey();
    }

    /** @return false when the player chose to quit the program. */
    private boolean playLoop() {
        while (true) {
            GameSnapshot s = controller.getSnapshot();
            draw(s);
            GameState state = controller.getState();
            if (state.isOver()) {
                System.out.print("\n" + (state == GameState.WIN ? "YOU WIN!" : "GAME OVER")
                        + "  Final score: " + s.score() + "\n1. Restart   2. Main Menu\n> ");
                System.out.flush();
                int c = readKey();
                if (c == '1') restart();
                else if (c == '2' || c < 0) return c >= 0;
                continue;
            }
            if (state == GameState.PAUSED) {
                System.out.print("\n== PAUSED ==  1. Resume  2. Restart  3. Main Menu\n> ");
                System.out.flush();
                int c = readKey();
                if (c == '1' || c == 'p') controller.resumeGame();
                else if (c == '2') restart();
                else if (c == '3') {
                    controller.backToMenu();
                    return true;
                } else if (c < 0) return false;
                continue;
            }
            int c = raw ? pollKey(150) : readLineKeys();
            if (c == -1) return false;
            if (c > 0) controller.handleInput((char) c);
        }
    }

    private void restart() {
        try {
            controller.restartGame();
        } catch (InvalidMapException e) {
            System.out.println("Restart failed: " + e.getMessage());
        }
    }

    private void draw(GameSnapshot s) {
        if (s.player() == null) return;
        List<String> lines = view.render(s);
        StringBuilder sb = new StringBuilder(raw ? CLEAR : "\n");
        for (String l : lines) sb.append(l).append(raw ? "\r\n" : "\n");
        System.out.print(sb);
        System.out.flush();
    }

    /** Line mode: every character of the typed line is sent as a key. */
    private int readLineKeys() {
        try {
            System.out.print("> ");
            System.out.flush();
            StringBuilder line = new StringBuilder();
            int c;
            while ((c = in.read()) != -1 && c != '\n') {
                if (c != '\r') line.append((char) c);
            }
            if (c == -1 && line.length() == 0) return -1;
            String text = line.toString();
            if (text.isEmpty()) return 0;
            for (int i = 0; i < text.length() - 1; i++) {
                controller.handleInput(text.charAt(i));
                sleep(220); // wait for the move cooldown (1 / speed)
            }
            return text.charAt(text.length() - 1);
        } catch (IOException e) {
            return -1;
        }
    }

    private int readKey() {
        try {
            int c;
            do {
                c = in.read();
            } while (c == '\n' || c == '\r');
            return c < 0 ? -1 : Character.toLowerCase(c);
        } catch (IOException e) {
            return -1;
        }
    }

    /** Raw mode: returns a key, 0 when nothing was pressed within the timeout, -1 on end of input. */
    private int pollKey(long timeoutMs) {
        long end = System.currentTimeMillis() + timeoutMs;
        try {
            while (System.currentTimeMillis() < end) {
                if (in.available() > 0) {
                    int c = in.read();
                    return c < 0 ? -1 : Character.toLowerCase(c);
                }
                sleep(10);
            }
        } catch (IOException e) {
            return -1;
        }
        return 0;
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static boolean enableRawMode() {
        if (System.getProperty("os.name", "").toLowerCase().contains("win") || System.console() == null) return false;
        return runStty("-icanon min 1 -echo");
    }

    private static boolean runStty(String args) {
        try {
            Process p = new ProcessBuilder("sh", "-c", "stty " + args + " < /dev/tty").inheritIO().start();
            return p.waitFor() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
