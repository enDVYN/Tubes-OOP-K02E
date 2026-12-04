package gui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

final class Draw {
    private Draw() {
    }

    static void image(Graphics2D g, BufferedImage image, double centerX, double centerY) {
        if (image != null) {
            g.drawImage(image, (int) Math.round(centerX - image.getWidth() / 2.0),
                    (int) Math.round(centerY - image.getHeight() / 2.0), null);
        }
    }

    static void image(Graphics2D g, BufferedImage image, double centerX, double centerY, float alpha) {
        if (image == null || alpha <= 0) {
            return;
        }
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        image(g, image, centerX, centerY);
        g.setComposite(old);
    }

    static void imageTransformed(Graphics2D g, BufferedImage image, double centerX, double centerY,
                                 double scale, double rotation, float alpha) {
        if (image == null || alpha <= 0) {
            return;
        }
        AffineTransform oldTransform = g.getTransform();
        Composite oldComposite = g.getComposite();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        g.translate(centerX, centerY);
        g.rotate(rotation);
        g.scale(scale, scale);
        g.drawImage(image, -image.getWidth() / 2, -image.getHeight() / 2, null);
        g.setTransform(oldTransform);
        g.setComposite(oldComposite);
    }

    static void text(Graphics2D g, String text, Font font, Color color, int x, int y) {
        g.setFont(font);
        g.setColor(new Color(0, 0, 0, Math.min(200, color.getAlpha())));
        g.drawString(text, x + 2, y + 2);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    static void centeredText(Graphics2D g, String text, Font font, Color color, int centerX, int y) {
        g.setFont(font);
        int width = g.getFontMetrics().stringWidth(text);
        text(g, text, font, color, centerX - width / 2, y);
    }

    static void rightText(Graphics2D g, String text, Font font, Color color, int rightX, int y) {
        g.setFont(font);
        int width = g.getFontMetrics().stringWidth(text);
        text(g, text, font, color, rightX - width, y);
    }

    static List<String> wrap(Graphics2D g, String text, Font font, int maxWidth) {
        FontMetrics metrics = g.getFontMetrics(font);
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = current.length() == 0 ? word : current + " " + word;
            if (metrics.stringWidth(candidate) > maxWidth && current.length() > 0) {
                lines.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }

    static void fill(Graphics2D g, Color color, int x, int y, int w, int h) {
        g.setColor(color);
        g.fillRect(x, y, w, h);
    }

    static double pulse(long now, double periodSeconds) {
        double t = now / 1_000_000_000.0;
        return 0.5 + 0.5 * Math.sin(t * Math.PI * 2 / periodSeconds);
    }

    static boolean blink(long now, double periodSeconds) {
        double t = now / 1_000_000_000.0;
        return ((long) (t / (periodSeconds / 2))) % 2 == 0;
    }
}
