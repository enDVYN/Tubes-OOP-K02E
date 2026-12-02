import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;

/**
 * Small synthesized sound effects (no audio files). Clips are built on a background
 * thread; if the machine has no audio device the game simply stays silent.
 * M toggles mute.
 */
public final class Sfx {
    public enum Sound { PLACE, BOOM, BIG_BOOM, PICKUP, HIT, WARNING, SWITCH, ZAP, SELECT, VULNERABLE, WIN, LOSE, COUNT, GO }

    private static final float RATE = 22050f;

    private final Map<Sound, Clip> clips = new EnumMap<>(Sound.class);
    private volatile boolean ready;
    private volatile boolean muted;

    public Sfx() {
        Thread loader = new Thread(this::buildAll, "sfx-loader");
        loader.setDaemon(true);
        loader.start();
    }

    public boolean isMuted() { return muted; }

    public void toggleMute() { muted = !muted; }

    public void play(Sound s) {
        if (!ready || muted) return;
        Clip c = clips.get(s);
        if (c == null) return;
        c.stop();
        c.setFramePosition(0);
        c.start();
    }

    private void buildAll() {
        try {
            put(Sound.PLACE, tone(0.08, 520, 380, 0.35, false));
            put(Sound.BOOM, noise(0.45, 0.8, 900));
            put(Sound.BIG_BOOM, noise(0.9, 0.9, 500));
            put(Sound.PICKUP, arpeggio(new double[] {660, 880, 1320}, 0.06, 0.35));
            put(Sound.HIT, tone(0.25, 220, 70, 0.55, true));
            put(Sound.WARNING, arpeggio(new double[] {880, 660, 880, 660}, 0.08, 0.3));
            put(Sound.SWITCH, arpeggio(new double[] {440, 660}, 0.05, 0.35));
            put(Sound.ZAP, tone(0.18, 1400, 300, 0.25, true));
            put(Sound.SELECT, tone(0.04, 900, 900, 0.25, true));
            put(Sound.VULNERABLE, arpeggio(new double[] {523, 659, 784, 1046}, 0.05, 0.3));
            put(Sound.WIN, arpeggio(new double[] {523, 659, 784, 1046, 784, 1046}, 0.11, 0.35));
            put(Sound.LOSE, arpeggio(new double[] {392, 330, 262, 196}, 0.16, 0.35));
            put(Sound.COUNT, tone(0.10, 660, 660, 0.3, true));
            put(Sound.GO, tone(0.30, 990, 990, 0.3, true));
            ready = true;
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
            System.err.println("[Sfx] audio not available: " + e.getMessage());
        }
    }

    private void put(Sound s, byte[] pcm) throws LineUnavailableException {
        Clip clip = AudioSystem.getClip();
        clip.open(new AudioFormat(RATE, 16, 1, true, false), pcm, 0, pcm.length);
        clips.put(s, clip);
    }

    /** Sliding square or sine tone from f0 to f1 Hz with a fade-out envelope. */
    private static byte[] tone(double secs, double f0, double f1, double vol, boolean square) {
        int n = (int) (secs * RATE);
        byte[] out = new byte[n * 2];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            phase += 2 * Math.PI * (f0 + (f1 - f0) * t) / RATE;
            double v = square ? Math.signum(Math.sin(phase)) * 0.6 : Math.sin(phase);
            write(out, i, v * vol * (1 - t));
        }
        return out;
    }

    /** Low-passed noise burst, used for explosions. */
    private static byte[] noise(double secs, double vol, double cutoff) {
        int n = (int) (secs * RATE);
        byte[] out = new byte[n * 2];
        Random r = new Random(3);
        double y = 0;
        double a = cutoff / RATE;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            y += a * ((r.nextDouble() * 2 - 1) - y) * 6;
            write(out, i, y * vol * Math.pow(1 - t, 2) * 2.5);
        }
        return out;
    }

    private static byte[] arpeggio(double[] notes, double noteSecs, double vol) {
        int per = (int) (noteSecs * RATE);
        byte[] out = new byte[per * notes.length * 2];
        for (int k = 0; k < notes.length; k++) {
            double phase = 0;
            for (int i = 0; i < per; i++) {
                phase += 2 * Math.PI * notes[k] / RATE;
                double env = 1 - i / (double) per * 0.7;
                write(out, k * per + i, Math.signum(Math.sin(phase)) * 0.5 * vol * env);
            }
        }
        return out;
    }

    private static void write(byte[] out, int i, double v) {
        int s = (int) (Math.max(-1, Math.min(1, v)) * 32767);
        out[i * 2] = (byte) s;
        out[i * 2 + 1] = (byte) (s >> 8);
    }
}
