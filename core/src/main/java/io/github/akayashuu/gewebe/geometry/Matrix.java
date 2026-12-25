package io.github.akayashuu.gewebe.geometry;

/** A flat transformation: where the unit steps across and down go, and where the corner goes. */
public record Matrix(double xx, double xy, double yx, double yy, double x, double y) {
    /** The transformation that changes nothing. */
    public static final Matrix NONE = new Matrix(1, 0, 0, 1, 0, 0);

    /** Moves by this distance. */
    public static Matrix move(double x, double y) {
        return new Matrix(1, 0, 0, 1, x, y);
    }

    /** Grows by these factors around the corner. */
    public static Matrix grow(double across, double down) {
        return new Matrix(across, 0, 0, down, 0, 0);
    }

    /** Turns clockwise around the corner. */
    public static Matrix turn(double degrees) {
        double angle = Math.toRadians(degrees);
        double cosine = Math.cos(angle);
        double sine = Math.sin(angle);
        return new Matrix(cosine, sine, -sine, cosine, 0, 0);
    }

    /** Leans across and down by these angles. */
    public static Matrix lean(double across, double down) {
        double downward = Math.tan(Math.toRadians(down));
        return new Matrix(1, downward, Math.tan(Math.toRadians(across)), 1, 0, 0);
    }

    /** This transformation applied after the inner one. */
    public Matrix around(Matrix inner) {
        return new Matrix(
                xx * inner.xx + yx * inner.xy,
                xy * inner.xx + yy * inner.xy,
                xx * inner.yx + yx * inner.yy,
                xy * inner.yx + yy * inner.yy,
                xx * inner.x + yx * inner.y + x,
                xy * inner.x + yy * inner.y + y);
    }

    /** This transformation with a point that stays in place. */
    public Matrix about(double centerX, double centerY) {
        return move(centerX, centerY).around(this).around(move(-centerX, -centerY));
    }

    /** The transformation part of the way to another one. */
    public Matrix mixed(Matrix other, double progress) {
        double left = 1 - progress;
        return new Matrix(
                xx * left + other.xx * progress,
                xy * left + other.xy * progress,
                yx * left + other.yx * progress,
                yy * left + other.yy * progress,
                x * left + other.x * progress,
                y * left + other.y * progress);
    }

    /** How much larger surfaces get, below zero when mirrored. */
    public double surface() {
        return xx * yy - xy * yx;
    }

    /** Where the point goes. */
    public Point apply(Point point) {
        return new Point(xx * point.x() + yx * point.y() + x, xy * point.x() + yy * point.y() + y);
    }

    /** The point that goes there, or a point nowhere when everything is flattened. */
    public Point undo(Point point) {
        double surface = surface();
        double right = point.x() - x;
        double down = point.y() - y;
        return new Point((right * yy - down * yx) / surface, (down * xx - right * xy) / surface);
    }

    /** The upright rectangle around the transformed one. */
    public Box around(Box box) {
        Point first = apply(new Point(box.x(), box.y()));
        Point second = apply(new Point(box.right(), box.y()));
        Point third = apply(new Point(box.x(), box.bottom()));
        Point fourth = apply(new Point(box.right(), box.bottom()));
        double left = Math.min(Math.min(first.x(), second.x()), Math.min(third.x(), fourth.x()));
        double top = Math.min(Math.min(first.y(), second.y()), Math.min(third.y(), fourth.y()));
        double right = Math.max(Math.max(first.x(), second.x()), Math.max(third.x(), fourth.x()));
        double bottom = Math.max(Math.max(first.y(), second.y()), Math.max(third.y(), fourth.y()));
        return new Box(left, top, right - left, bottom - top);
    }
}
