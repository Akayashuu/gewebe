package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.style.Corners;

/** A box with its corners. */
public record Outline(Box box, Corners corners) {
    /** A box with square corners. */
    public static Outline square(Box box) {
        return new Outline(box, Corners.SQUARE);
    }

    /** The shape left inside these edges. */
    public Outline within(Edges edges) {
        double thinnest =
                Math.min(
                        Math.min(edges.top(), edges.bottom()),
                        Math.min(edges.left(), edges.right()));
        return new Outline(box.within(edges), corners.grown(-thinnest));
    }

    /** The same shape grown by this distance on every side. */
    public Outline grown(double distance) {
        return new Outline(box.within(Edges.all(-distance)), corners.grown(distance));
    }
}
