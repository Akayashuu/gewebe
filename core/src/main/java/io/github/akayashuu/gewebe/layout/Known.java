package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Node;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

final class Known {
    private record Laid(Size space, Size fixed, Fragment fragment) {}

    private record Written(double width, Content content) {}

    private final Element element;
    private final Style style;
    private final boolean tallness;
    private final List<Laid> laid = new ArrayList<>(2);
    private final Map<Widths.Fit, Double> widths = new EnumMap<>(Widths.Fit.class);
    private @Nullable Written written;
    private @Nullable List<Node> nodes;
    private @Nullable List<Element> items;
    private @Nullable List<Cells.Cell> cells;
    private @Nullable Lines measured;
    private double least = Double.NaN;
    private Point spot = Point.ZERO;

    Known(Element element, Style style) {
        this.element = element;
        this.style = style;
        this.tallness =
                style.length(Property.HEIGHT).relative()
                        || style.length(Property.MIN_HEIGHT).relative()
                        || style.length(Property.MAX_HEIGHT).relative();
    }

    Element element() {
        return element;
    }

    Point spot() {
        return spot;
    }

    void spot(Point found) {
        spot = found;
    }

    Style style() {
        return style;
    }

    Map<Widths.Fit, Double> widths() {
        return widths;
    }

    double least() {
        return least;
    }

    void least(double found) {
        least = found;
    }

    @Nullable List<Node> nodes() {
        return nodes;
    }

    void nodes(List<Node> found) {
        nodes = found;
    }

    @Nullable List<Element> items() {
        return items;
    }

    void items(List<Element> found) {
        items = found;
    }

    @Nullable List<Cells.Cell> cells() {
        return cells;
    }

    void cells(List<Cells.Cell> found) {
        cells = found;
    }

    @Nullable Lines measured() {
        return measured;
    }

    void measured(Lines lines) {
        measured = lines;
    }

    @Nullable Content written(double width) {
        Written known = written;
        return known != null && same(known.width, width) ? known.content : null;
    }

    void write(double width, Content content) {
        written = new Written(width, content);
    }

    Layout.Request needed(Layout.Request request) {
        boolean wide = Double.isNaN(request.fixed().width()) || style.elastic();
        boolean decided =
                !Double.isNaN(request.fixed().width()) && !Double.isNaN(request.fixed().height());
        boolean tall = tallness && !decided;
        Size space = request.space();
        Size kept = new Size(wide ? space.width() : Double.NaN, tall ? space.height() : Double.NaN);
        return new Layout.Request(element, kept, request.fixed());
    }

    @Nullable Fragment fragment(Layout.Request request) {
        for (Laid one : laid) {
            if (same(one.space, request.space()) && same(one.fixed, request.fixed())) {
                return one.fragment;
            }
        }
        return null;
    }

    void keep(Layout.Request request, Fragment fragment) {
        laid.add(new Laid(request.space(), request.fixed(), fragment));
    }

    private static boolean same(Size one, Size other) {
        return same(one.width(), other.width()) && same(one.height(), other.height());
    }

    private static boolean same(double one, double other) {
        return one == other || (Double.isNaN(one) && Double.isNaN(other));
    }
}
