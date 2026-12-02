import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/** Breadth-first search on the 4-neighbour grid. */
public final class Pathfinder {
    private Pathfinder() { }

    /**
     * First tile on a shortest path from {@code from} to {@code to}, or null.
     * The target tile is always allowed so an enemy can step onto the player.
     */
    public static Position firstStep(GameMap map, Position from, Position to, Predicate<Position> passable) {
        if (from.equals(to)) return null;
        Map<Position, Position> parent = new HashMap<>();
        Deque<Position> queue = new ArrayDeque<>();
        parent.put(from, from);
        queue.add(from);
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            if (cur.equals(to)) {
                Position step = cur;
                while (!parent.get(step).equals(from)) step = parent.get(step);
                return step;
            }
            for (Direction d : Direction.values()) {
                Position n = cur.translate(d);
                if (!map.isInside(n) || parent.containsKey(n)) continue;
                if (n.equals(to) || passable.test(n)) {
                    parent.put(n, cur);
                    queue.add(n);
                }
            }
        }
        return null;
    }

    /** Nearest tile (BFS order) from start that satisfies {@code goal}, walking through {@code passable}. */
    public static Position nearest(GameMap map, Position start, Predicate<Position> passable, Predicate<Position> goal) {
        Deque<Position> queue = new ArrayDeque<>();
        Map<Position, Boolean> seen = new HashMap<>();
        queue.add(start);
        seen.put(start, true);
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            if (goal.test(cur)) return cur;
            for (Direction d : Direction.values()) {
                Position n = cur.translate(d);
                if (map.isInside(n) && !seen.containsKey(n) && passable.test(n)) {
                    seen.put(n, true);
                    queue.add(n);
                }
            }
        }
        return null;
    }
}
