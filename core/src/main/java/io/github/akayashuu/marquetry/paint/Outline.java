package io.github.akayashuu.marquetry.paint;

import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.style.Corners;

/** A box with its corners. */
public record Outline(Box box, Corners corners) {
    /** A box with square corners. */
    public static Outline square(Box box) {
        return new Outline(box, Corners.SQUARE);
    }

    /** The same shape grown by this distance on every side. */
    public Outline grown(double distance) {
        return new Outline(box.within(Edges.all(-distance)), corners.grown(distance));
    }
}
