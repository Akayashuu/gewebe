package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.style.Colour;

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
