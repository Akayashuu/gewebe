package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;

final class Extents {
    private Extents() {}

    static double wide(Style style, double space) {
        return written(style, Property.WIDTH, space, inset(style, space).horizontal());
    }

    static double tall(Style style, Size space) {
        return written(
                style, Property.HEIGHT, space.height(), inset(style, space.width()).vertical());
    }

    static double along(Style style, Axis axis, Size space) {
        return axis == Axis.ACROSS ? wide(style, space.width()) : tall(style, space);
    }

    static double basis(Style style, Axis axis, Size space) {
        double inset = axis.around(inset(style, space.width()));
        return Math.max(inset, written(style, Property.FLEX_BASIS, axis.of(space), inset));
    }

    static double wideness(Style style, double space, double width) {
        double inset = inset(style, space).horizontal();
        double most = written(style, Property.MAX_WIDTH, space, inset);
        double least = written(style, Property.MIN_WIDTH, space, inset);
        return bounded(width, Math.max(inset, or(least, 0)), or(most, Double.MAX_VALUE));
    }

    static double tallness(Style style, Size space, double height) {
        double inset = inset(style, space.width()).vertical();
        double most = written(style, Property.MAX_HEIGHT, space.height(), inset);
        double least = written(style, Property.MIN_HEIGHT, space.height(), inset);
        return bounded(height, Math.max(inset, or(least, 0)), or(most, Double.MAX_VALUE));
    }

    static double least(Style style, Axis axis, Size space, double otherwise) {
        Property property = axis.property(Property.MIN_WIDTH, Property.MIN_HEIGHT);
        double inset = axis.around(inset(style, space.width()));
        return Math.max(inset, or(written(style, property, axis.of(space), inset), otherwise));
    }

    static double most(Style style, Axis axis, Size space) {
        Property property = axis.property(Property.MAX_WIDTH, Property.MAX_HEIGHT);
        double inset = axis.around(inset(style, space.width()));
        return or(written(style, property, axis.of(space), inset), Double.MAX_VALUE);
    }

    private static double written(Style style, Property property, double space, double inset) {
        double written = style.length(property).within(space);
        return style.whole() ? written : written + inset;
    }

    private static Edges inset(Style style, double space) {
        return style.inset(Double.isNaN(space) ? 0 : space);
    }

    private static double bounded(double size, double least, double most) {
        return Math.max(least, Math.min(most, size));
    }

    private static double or(double written, double otherwise) {
        return Double.isNaN(written) ? otherwise : written;
    }
}
