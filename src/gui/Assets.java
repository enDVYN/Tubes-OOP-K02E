package gui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

public class Assets {
    private final Map<String, BufferedImage> originals = new HashMap<>();
    private final Map<String, BufferedImage> cache = new HashMap<>();
    private final Font pixelFont;
    private final Font bodyFont;

    public Assets(String root) throws IOException {
        Path base = Path.of(root);
        if (!Files.isDirectory(base)) {
            throw new IOException("Folder aset tidak ditemukan: " + base.toAbsolutePath());
        }
        List<Path> images;
        try (Stream<Path> walk = Files.walk(base)) {
            images = walk.filter(p -> p.toString().endsWith(".png")).collect(Collectors.toList());
        }
        for (Path path : images) {
            String name = path.getFileName().toString().replace(".png", "");
            BufferedImage image = ImageIO.read(path.toFile());
            if (image != null) {
                originals.put(name, toArgb(image));
            }
        }
        pixelFont = loadFont(base.resolve("fonts/PressStart2P-Regular.ttf").toFile(), Font.MONOSPACED);
        bodyFont = loadFont(base.resolve("fonts/VT323-Regular.ttf").toFile(), Font.MONOSPACED);
    }

    private Font loadFont(File file, String fallback) {
        try {
            return Font.createFont(Font.TRUETYPE_FONT, file);
        } catch (FontFormatException | IOException e) {
            return new Font(fallback, Font.BOLD, 12);
        }
    }

    private static BufferedImage toArgb(BufferedImage source) {
        BufferedImage copy = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(source, 0, 0, null);
        g.dispose();
        return copy;
    }

    public boolean has(String name) {
        return originals.containsKey(name);
    }

    public BufferedImage get(String name) {
        return originals.get(name);
    }

    public BufferedImage fit(String name, int maxWidth, int maxHeight) {
        BufferedImage source = originals.get(name);
        if (source == null) {
            return null;
        }
        double ratio = Math.min((double) maxWidth / source.getWidth(), (double) maxHeight / source.getHeight());
        int w = Math.max(1, (int) Math.round(source.getWidth() * ratio));
        int h = Math.max(1, (int) Math.round(source.getHeight() * ratio));
        return scaled(name, w, h);
    }

    public BufferedImage scaled(String name, int width, int height) {
        String key = name + "@" + width + "x" + height;
        BufferedImage hit = cache.get(key);
        if (hit != null) {
            return hit;
        }
        BufferedImage source = originals.get(name);
        if (source == null) {
            return null;
        }
        BufferedImage result = resize(source, width, height);
        cache.put(key, result);
        return result;
    }

    public BufferedImage tinted(String name, int width, int height, Color color) {
        String key = name + "@" + width + "x" + height + "#" + Integer.toHexString(color.getRGB());
        BufferedImage hit = cache.get(key);
        if (hit != null) {
            return hit;
        }
        BufferedImage base = scaled(name, width, height);
        if (base == null) {
            return null;
        }
        BufferedImage result = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        g.drawImage(base, 0, 0, null);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_ATOP, color.getAlpha() / 255f));
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue()));
        g.fillRect(0, 0, base.getWidth(), base.getHeight());
        g.dispose();
        cache.put(key, result);
        return result;
    }

    private static BufferedImage resize(BufferedImage source, int width, int height) {
        BufferedImage current = source;
        int w = source.getWidth();
        int h = source.getHeight();
        while (w / 2 >= width && h / 2 >= height) {
            w /= 2;
            h /= 2;
            current = draw(current, w, h);
        }
        return draw(current, width, height);
    }

    private static BufferedImage draw(BufferedImage source, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();
        return result;
    }

    public Font pixel(float size) {
        return pixelFont.deriveFont(size);
    }

    public Font body(float size) {
        return bodyFont.deriveFont(size);
    }
}
