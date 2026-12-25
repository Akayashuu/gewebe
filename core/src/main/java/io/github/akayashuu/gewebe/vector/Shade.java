package io.github.akayashuu.gewebe.vector;

import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;

/** The colour of every place, packed as alpha, red, green and blue. */
@FunctionalInterface
public interface Shade {
    /** The colour there. */
    int at(double x, double y);

    /** The same colour everywhere. */
    static Shade even(int colour) {
        return (x, y) -> colour;
    }

    /** The shade once transformed. */
    default Shade bent(Matrix matrix) {
        return (x, y) -> {
            Point place = matrix.undo(new Point(x, y));
            return at(place.x(), place.y());
        };
    }
}
