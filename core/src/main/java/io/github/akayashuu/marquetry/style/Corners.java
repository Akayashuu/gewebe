package io.github.akayashuu.marquetry.style;

/** How round each corner of a box is, in pixels. */
public record Corners(double topLeft, double topRight, double bottomRight, double bottomLeft) {
    /** Square corners. */
    public static final Corners SQUARE = new Corners(0, 0, 0, 0);

    /** Whether no corner is round. */
    public boolean square() {
        return equals(SQUARE);
    }

    /** The corners of a box grown by this distance, square ones staying square. */
    public Corners grown(double distance) {
        return new Corners(
                grown(topLeft, distance),
                grown(topRight, distance),
                grown(bottomRight, distance),
                grown(bottomLeft, distance));
    }

    /** The corners made small enough for two of them to fit on each side. */
    public Corners fitting(double width, double height) {
        double across = Math.max(topLeft + topRight, bottomLeft + bottomRight);
        double down = Math.max(topLeft + bottomLeft, topRight + bottomRight);
        double share = Math.min(1, Math.min(ratio(width, across), ratio(height, down)));
        return new Corners(
                topLeft * share, topRight * share, bottomRight * share, bottomLeft * share);
    }

    private static double ratio(double space, double wanted) {
        return wanted <= 0 ? 1 : space / wanted;
    }

    private static double grown(double radius, double distance) {
        return radius <= 0 ? 0 : Math.max(0, radius + distance);
    }
}
