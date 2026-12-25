package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.style.Property;

enum Axis {
    ACROSS,
    DOWN;

    double of(Size size) {
        return pick(size.width(), size.height());
    }

    double before(Edges edges) {
        return pick(edges.left(), edges.top());
    }

    double around(Edges edges) {
        return pick(edges.horizontal(), edges.vertical());
    }

    Size size(double main, double cross) {
        return this == ACROSS ? new Size(main, cross) : new Size(cross, main);
    }

    Axis other() {
        return this == ACROSS ? DOWN : ACROSS;
    }

    Property property(Property across, Property down) {
        return this == ACROSS ? across : down;
    }

    private double pick(double across, double down) {
        return this == ACROSS ? across : down;
    }
}
