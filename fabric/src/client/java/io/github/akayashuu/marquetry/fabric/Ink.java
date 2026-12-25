package io.github.akayashuu.marquetry.fabric;

import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.style.Colour;

@FunctionalInterface
interface Ink {
    Colour at(Point point);

    default Ink faded(double share) {
        return point -> {
            Colour colour = at(point);
            return colour.strength((int) Math.round(colour.alpha() * share));
        };
    }
}
