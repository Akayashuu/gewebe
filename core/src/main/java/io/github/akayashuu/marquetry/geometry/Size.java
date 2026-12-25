package io.github.akayashuu.marquetry.geometry;

/** A width and a height, either of which is not a number when it is still free. */
public record Size(double width, double height) {
    /** A size nothing decided yet. */
    public static final Size FREE = new Size(Double.NaN, Double.NaN);

    /** The size left inside these edges, never negative. */
    public Size within(Edges edges) {
        return new Size(
                Math.max(0, width - edges.horizontal()), Math.max(0, height - edges.vertical()));
    }
}
