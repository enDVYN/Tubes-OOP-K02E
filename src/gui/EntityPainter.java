import java.awt.Graphics2D;

/** Strategy for drawing one kind of entity view from the snapshot. */
public interface EntityPainter<V> {
    void paint(Graphics2D g, V view, Motion motion, double time);
}
