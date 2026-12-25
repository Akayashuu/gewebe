package io.github.akayashuu.marquetry.geometry;

/** A rectangle in interface pixels. */
public record Box(double x, double y, double width, double height) {
    /** Where the rectangle ends across. */
    public double right() {
        return x + width;
    }

    /** Where the rectangle ends down. */
    public double bottom() {
        return y + height;
    }

    /** The width and the height. */
    public Size size() {
        return new Size(width, height);
    }

    /** The smallest rectangle around this one and another. */
    public Box around(Box other) {
        double left = Math.min(x, other.x);
        double top = Math.min(y, other.y);
        return new Box(
                left,
                top,
                Math.max(right(), other.right()) - left,
                Math.max(bottom(), other.bottom()) - top);
    }

    /** The same rectangle moved. */
    public Box shifted(double right, double down) {
        return new Box(x + right, y + down, width, height);
    }

    /** The rectangle left inside these edges, never negative. */
    public Box within(Edges edges) {
        Size inner = new Size(width, height).within(edges);
        return new Box(x + edges.left(), y + edges.top(), inner.width(), inner.height());
    }

    /** Whether the point is inside. */
    public boolean contains(Point point) {
        return point.x() >= x && point.y() >= y && point.x() < right() && point.y() < bottom();
    }

    /** The part shared with the other rectangle, empty when they do not meet. */
    public Box shared(Box other) {
        double left = Math.max(x, other.x);
        double top = Math.max(y, other.y);
        double right = Math.min(x + width, other.x + other.width);
        double bottom = Math.min(y + height, other.y + other.height);
        return new Box(left, top, Math.max(0, right - left), Math.max(0, bottom - top));
    }
}
