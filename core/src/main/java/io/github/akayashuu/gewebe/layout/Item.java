package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;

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
        this.least = Extents.least(style, axis, measure.space, measure.least);
        this.most = Extents.most(style, axis, measure.space);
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
}
