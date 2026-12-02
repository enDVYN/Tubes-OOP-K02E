/** Immutable grid coordinate (x = column, y = row, both 0-based). */
public final class Position {
    private final int x;
    private final int y;

    public Position(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() { return x; }
    public int getY() { return y; }

    public Position translate(Direction d) {
        return new Position(x + d.getDx(), y + d.getDy());
    }

    public int manhattan(Position other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }

    /** Direction to an adjacent tile, or null if the tile is not a neighbour. */
    public Direction directionTo(Position next) {
        for (Direction d : Direction.values()) {
            if (translate(d).equals(next)) return d;
        }
        return null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Position)) return false;
        Position p = (Position) o;
        return x == p.x && y == p.y;
    }

    @Override
    public int hashCode() {
        return 31 * x + y;
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + ")";
    }
}
