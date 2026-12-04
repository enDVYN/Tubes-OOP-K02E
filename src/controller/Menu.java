package controller;

import exception.InvalidMapException;
import java.io.BufferedReader;
import java.io.IOException;
import view.ConsoleRenderer;

public class Menu {
    private final BufferedReader in;
    private final GameController controller;
    private final TerminalMode terminal;
    private final String mapFile;

    public Menu(BufferedReader in, GameController controller, TerminalMode terminal, String mapFile) {
        this.in = in;
        this.controller = controller;
        this.terminal = terminal;
        this.mapFile = mapFile;
    }

    public void run() {
        while (true) {
            printMenu();
            String choice = readLine();
            if (choice == null) {
                return;
            }
            switch (choice.trim()) {
                case "1":
                    startGame();
                    break;
                case "2":
                    showHowToPlay();
                    break;
                case "3":
                    System.out.println("Terima kasih sudah bermain Nangor Blast!");
                    return;
                default:
                    System.out.println("Pilihan tidak valid. Masukkan 1, 2, atau 3.");
                    break;
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("==============================");
        System.out.println("          NANGOR BLAST        ");
        System.out.println("     Map E - Black Fortress   ");
        System.out.println("==============================");
        System.out.println("1. Start Game");
        System.out.println("2. How to Play");
        System.out.println("3. Exit");
        System.out.print("Pilih menu: ");
        System.out.flush();
    }

    private void startGame() {
        try {
            controller.startGame(mapFile);
        } catch (InvalidMapException e) {
            System.out.println("Map tidak valid: " + e.getMessage());
            System.out.println("Permainan tidak dapat dimulai.");
            return;
        }
        terminal.enable();
        System.out.print(ConsoleRenderer.CLEAR_SCREEN);
        try {
            readKeysWhileRunning();
        } finally {
            controller.stopGame();
            terminal.disable();
            System.out.print(ConsoleRenderer.CLEAR_SCREEN);
            System.out.flush();
        }
    }

    private void readKeysWhileRunning() {
        try {
            while (controller.isRunning()) {
                int c = in.read();
                if (c < 0) {
                    return;
                }
                if (c == 27) {
                    handleEscapeSequence();
                } else {
                    controller.handleInput((char) c);
                }
            }
        } catch (IOException e) {
            return;
        }
    }

    private void handleEscapeSequence() throws IOException {
        if (in.read() != '[') {
            return;
        }
        switch (in.read()) {
            case 'A':
                controller.handleInput('w');
                break;
            case 'B':
                controller.handleInput('s');
                break;
            case 'C':
                controller.handleInput('d');
                break;
            case 'D':
                controller.handleInput('a');
                break;
            default:
                break;
        }
    }

    private void showHowToPlay() {
        System.out.println();
        System.out.println("=== HOW TO PLAY ===");
        System.out.println("Tujuan: kalahkan 5 Normal Enemy, Cerberus, lalu Altair, kemudian capai pintu keluar (X).");
        System.out.println("Waktu 300 detik. Kamu mulai dengan 3 nyawa.");
        System.out.println();
        System.out.println("Kontrol:");
        System.out.println("  W A S D / panah : bergerak");
        System.out.println("  Spasi           : pasang bomb");
        System.out.println("  1 / 2 / 3       : pilih Normal / Pumped / Remote Bomb");
        System.out.println("  Q               : ledakkan semua Remote Bomb");
        System.out.println("  P               : pause");
        System.out.println();
        System.out.println("Black Fortress:");
        System.out.println("  Injak Switch (S) untuk membuka Gate (G) dan mematikan Laser Trap (L) selama 6 detik.");
        System.out.println("  Boss hanya bisa dilukai saat RENTAN, yaitu 4 detik setelah serangannya selesai.");
        System.out.println("  Tanda ! = area yang akan diserang, % = serangan boss sedang aktif.");
        System.out.println();
        System.out.println("Di Windows, ketik tombol lalu tekan Enter. Untuk GUI jalankan: make gui");
        System.out.print("Tekan Enter untuk kembali ke menu...");
        System.out.flush();
        readLine();
    }

    private String readLine() {
        try {
            return in.readLine();
        } catch (IOException e) {
            return null;
        }
    }
}
