package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;

final class Item {
    private final Element element;
    private final Style style;
    private final Edges margin;
    private final Axis axis;
    private final double least;
    private final double most;
    private final double base;
    private double main;

    Item(Element element, Style style, Axis axis, Measure measure) {
        this.element = element;
        this.style = style;
        this.axis = axis;
        this.margin = style.margin(measure.space.width());
        double space = axis.of(measure.space);
        this.least = bound(Property.MIN_WIDTH, Property.MIN_HEIGHT, space, measure.least);
        this.most = bound(Property.MAX_WIDTH, Property.MAX_HEIGHT, space, Double.MAX_VALUE);
        this.base = measure.base;
        this.main = clamped(base);
    }

    record Measure(Size space, double base, double least) {}

    Element element() {
        return element;
    }

    Style style() {
        return style;
    }

    Edges margin() {
        return margin;
    }

    double main() {
        return main;
    }

    double outer() {
        return main + axis.around(margin);
    }

    double wanted(double share) {
        return base + share;
    }

    double base() {
        return base;
    }

    double outerBase() {
        return base + axis.around(margin);
    }

    double clamped(double size) {
        return Math.max(least, Math.min(most, size));
    }

    void settle(double size) {
        main = clamped(size);
    }

    int automaticMargins() {
        return (startsAutomatic() ? 1 : 0) + (endsAutomatic() ? 1 : 0);
    }

    boolean startsAutomatic() {
        return style.length(axis.property(Property.MARGIN_LEFT, Property.MARGIN_TOP)).automatic();
    }

    boolean endsAutomatic() {
        return style.length(axis.property(Property.MARGIN_RIGHT, Property.MARGIN_BOTTOM))
                .automatic();
    }

    private double bound(Property across, Property down, double space, double otherwise) {
        return style.length(axis.property(across, down)).within(space, otherwise);
    }
}
