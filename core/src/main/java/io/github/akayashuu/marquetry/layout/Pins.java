package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;

final class Pins {
    private Pins() {}

    static Fragment nudged(Fragment fragment, Size space) {
        Style style = fragment.style();
        if (style.keyword(Property.POSITION) != Keyword.RELATIVE) {
            return fragment;
        }
        double left = style.length(Property.LEFT).within(space.width());
        double right = style.length(Property.RIGHT).within(space.width(), 0);
        double top = style.length(Property.TOP).within(space.height());
        double bottom = style.length(Property.BOTTOM).within(space.height(), 0);
        return fragment.shifted(
                Double.isNaN(left) ? -right : left, Double.isNaN(top) ? -bottom : top);
    }

    static Fragment pinned(Layout layout, Element element, Box area, Point usual) {
        Style style = layout.style(element);
        Size parent = area.size();
        Edges margin = style.margin(parent.width());
        double left = style.length(Property.LEFT).within(parent.width());
        double right = style.length(Property.RIGHT).within(parent.width());
        double top = style.length(Property.TOP).within(parent.height());
        double bottom = style.length(Property.BOTTOM).within(parent.height());
        double width = width(layout, element, parent, left + right + margin.horizontal());
        double height =
                style.length(Property.HEIGHT)
                        .within(
                                parent.height(),
                                style.amount(Property.ASPECT_RATIO) > 0
                                        ? Double.NaN
                                        : parent.height() - top - bottom - margin.vertical());
        Fragment laid = layout.lay(new Layout.Request(element, parent, new Size(width, height)));
        double freeAcross = parent.width() - laid.box().width();
        double freeDown = parent.height() - laid.box().height();
        double x =
                start(left + margin.left(), freeAcross - right - margin.right())
                        + centered(style, Axis.ACROSS, freeAcross - left - right);
        double y =
                start(top + margin.top(), freeDown - bottom - margin.bottom())
                        + centered(style, Axis.DOWN, freeDown - top - bottom);
        return laid.shifted(
                Double.isNaN(x) ? usual.x() + margin.left() : area.x() + x,
                Double.isNaN(y) ? usual.y() + margin.top() : area.y() + y);
    }

    private static double width(Layout layout, Element element, Size parent, double taken) {
        Style style = layout.style(element);
        double written = style.length(Property.WIDTH).within(parent.width());
        double between = Math.max(0, parent.width() - taken);
        double free =
                Double.isNaN(between) || layout.solid(element)
                        ? layout.widths().fit(element, parent.width())
                        : between;
        return Layout.wideness(style, parent.width(), Double.isNaN(written) ? free : written);
    }

    private static double start(double near, double far) {
        return Double.isNaN(near) ? far : near;
    }

    private static double centered(Style style, Axis axis, double free) {
        boolean before =
                style.length(axis.property(Property.MARGIN_LEFT, Property.MARGIN_TOP)).automatic();
        boolean after =
                style.length(axis.property(Property.MARGIN_RIGHT, Property.MARGIN_BOTTOM))
                        .automatic();
        return before && after && free > 0 ? free / 2 : 0;
    }
}
