package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.geometry.Edges;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.style.Property;

enum Axis {
    ACROSS {
        @Override
        double of(Size size) {
            return size.width();
        }

        @Override
        double before(Edges edges) {
            return edges.left();
        }

        @Override
        double around(Edges edges) {
            return edges.horizontal();
        }

        @Override
        Size size(double main, double cross) {
            return new Size(main, cross);
        }

        @Override
        Axis other() {
            return DOWN;
        }

        @Override
        Property property(Property across, Property down) {
            return across;
        }
    },
    DOWN {
        @Override
        double of(Size size) {
            return size.height();
        }

        @Override
        double before(Edges edges) {
            return edges.top();
        }

        @Override
        double around(Edges edges) {
            return edges.vertical();
        }

        @Override
        Size size(double main, double cross) {
            return new Size(cross, main);
        }

        @Override
        Axis other() {
            return ACROSS;
        }

        @Override
        Property property(Property across, Property down) {
            return down;
        }
    };

    abstract double of(Size size);

    abstract double before(Edges edges);

    abstract double around(Edges edges);

    abstract Size size(double main, double cross);

    abstract Axis other();

    abstract Property property(Property across, Property down);
}
