import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;

/**
 * Loads PNG files from design/ once and keeps scaled copies (Registry + cache).
 * Missing game sprites are drawn by FallbackSprites; missing UI images return null
 * and the caller draws its own fallback.
 */
public final class Assets {
    private static final String ROOT = "design/";

    private final Map<String, BufferedImage> raw = new HashMap<>();
    private final Map<String, BufferedImage> scaled = new HashMap<>();
    private final Set<String> missing = new HashSet<>();

    /** Image at design/&lt;path&gt;, or null if it cannot be loaded. */
    public BufferedImage image(String path) {
        if (missing.contains(path)) return null;
        BufferedImage img = raw.get(path);
        if (img != null) return img;
        try {
            img = ImageIO.read(new File(ROOT + path));
            if (img == null) throw new IOException("unsupported image");
            raw.put(path, img);
            return img;
        } catch (IOException e) {
            System.err.println("[Assets] missing " + ROOT + path + " (" + e.getMessage() + ")");
            missing.add(path);
            return null;
        }
    }

    /** Image scaled to exactly w x h, cached. Null if the file is missing. */
    public BufferedImage scaled(String path, int w, int h) {
        String key = path + "@" + w + "x" + h;
        BufferedImage cached = scaled.get(key);
        if (cached != null) return cached;
        BufferedImage src = image(path);
        if (src == null) return null;
        BufferedImage out = resize(src, w, h);
        scaled.put(key, out);
        return out;
    }

    /**
     * Game sprite from design/sprites fitted into a size x size square (aspect kept, centred).
     * Falls back to FallbackSprites when the PNG is missing.
     */
    public BufferedImage sprite(String name, int size) {
        String key = "sprite:" + name + "@" + size;
        BufferedImage cached = scaled.get(key);
        if (cached != null) return cached;
        BufferedImage src = image("sprites/" + name + ".png");
        BufferedImage out;
        if (src == null) {
            out = FallbackSprites.NAMES.contains(name) ? FallbackSprites.create(name, size) : blank(size, size);
        } else {
            double ratio = Math.min((double) size / src.getWidth(), (double) size / src.getHeight());
            int w = Math.max(1, (int) Math.round(src.getWidth() * ratio));
            int h = Math.max(1, (int) Math.round(src.getHeight() * ratio));
            out = blank(size, size);
            Graphics2D g = out.createGraphics();
            g.drawImage(resize(src, w, h), (size - w) / 2, (size - h) / 2, null);
            g.dispose();
        }
        scaled.put(key, out);
        return out;
    }

    /** Sprite stretched to w x h (for beams and explosion arms that must join up). */
    public BufferedImage spriteStretched(String name, int w, int h) {
        String key = "stretch:" + name + "@" + w + "x" + h;
        BufferedImage cached = scaled.get(key);
        if (cached != null) return cached;
        BufferedImage src = image("sprites/" + name + ".png");
        if (src == null) src = FallbackSprites.NAMES.contains(name) ? FallbackSprites.create(name, Math.max(w, h)) : blank(w, h);
        BufferedImage out = resize(src, w, h);
        scaled.put(key, out);
        return out;
    }

    public static BufferedImage blank(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    /** High quality resize: halve step by step, then one bicubic pass. */
    public static BufferedImage resize(BufferedImage src, int w, int h) {
        BufferedImage cur = src;
        int cw = src.getWidth();
        int ch = src.getHeight();
        while (cw / 2 >= w && ch / 2 >= h) {
            cw /= 2;
            ch /= 2;
            cur = draw(cur, cw, ch);
        }
        return draw(cur, w, h);
    }

    private static BufferedImage draw(BufferedImage src, int w, int h) {
        BufferedImage out = blank(w, h);
        Graphics2D g = out.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }
}
