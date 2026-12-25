package io.github.akayashuu.gewebe.vector;

import io.github.akayashuu.gewebe.geometry.Point;
import java.util.List;

/** Points joined by straight lines. */
public record Track(List<Point> points, Ends ends) {
    /** Whether the last point is joined to the first one. */
    public enum Ends {
        /** They are apart. */
        OPEN,
        /** They are joined. */
        CLOSED
    }

    /** Copies the points. */
    public Track {
        points = List.copyOf(points);
    }
}
