package controller;

import java.io.IOException;
import java.io.InputStream;

public class TerminalMode {
    private boolean rawMode;
    private String savedSettings;

    public void enable() {
        rawMode = false;
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            return;
        }
        savedSettings = stty("-g");
        if (savedSettings != null && stty("-icanon -echo min 1") != null) {
            rawMode = true;
        }
    }

    public void disable() {
        if (rawMode && savedSettings != null) {
            stty(savedSettings.trim());
        }
        rawMode = false;
    }

    public boolean isRawMode() {
        return rawMode;
    }

    private String stty(String args) {
        try {
            Process process = new ProcessBuilder("sh", "-c", "stty " + args + " < /dev/tty").start();
            String output;
            try (InputStream stream = process.getInputStream()) {
                output = new String(stream.readAllBytes());
            }
            return process.waitFor() == 0 ? output : null;
        } catch (IOException e) {
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }
}
