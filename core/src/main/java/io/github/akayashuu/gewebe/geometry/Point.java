package io.github.akayashuu.gewebe.geometry;

/** A place in interface pixels. */
public record Point(double x, double y) {
    /** The corner everything is measured from. */
    public static final Point ZERO = new Point(0, 0);

    /** The point moved. */
    public Point shifted(double right, double down) {
        return new Point(x + right, y + down);
    }
}
