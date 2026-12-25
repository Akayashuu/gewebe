package io.github.akayashuu.marquetry.geometry;

/** A distance on each side of a box. */
public record Edges(double top, double right, double bottom, double left) {
    /** The same distance on the four sides. */
    public static Edges all(double distance) {
        return new Edges(distance, distance, distance, distance);
    }

    /** The left and right distances together. */
    public double horizontal() {
        return left + right;
    }

    /** The top and bottom distances together. */
    public double vertical() {
        return top + bottom;
    }

    /** Both distances side by side. */
    public Edges plus(Edges other) {
        return new Edges(
                top + other.top, right + other.right, bottom + other.bottom, left + other.left);
    }
}
