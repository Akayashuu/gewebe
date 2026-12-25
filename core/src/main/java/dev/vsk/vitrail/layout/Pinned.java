package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.geometry.Edges;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.style.Property;
import dev.vsk.vitrail.style.Style;

final class Pinned {
    private Pinned() {}

    static Fragment place(Layout layout, Element element, Size parent) {
        Style style = layout.style(element);
        Edges margin = style.margin(parent.width());
        double left = style.length(Property.LEFT).within(parent.width());
        double right = style.length(Property.RIGHT).within(parent.width());
        double top = style.length(Property.TOP).within(parent.height());
        double bottom = style.length(Property.BOTTOM).within(parent.height());
        double width = style.length(Property.WIDTH).within(parent.width());
        if (Double.isNaN(width)) {
            double between = parent.width() - left - right - margin.horizontal();
            width =
                    Double.isNaN(between)
                            ? layout.widths().fit(element, parent.width())
                            : Math.max(0, between);
        }
        double height =
                style.length(Property.HEIGHT)
                        .within(
                                parent.height(),
                                parent.height() - top - bottom - margin.vertical());
        Fragment laid =
                layout.lay(
                        new Layout.Request(
                                element,
                                parent,
                                new Size(Layout.wideness(style, parent.width(), width), height)));
        double x =
                start(left, right, parent.width() - laid.box().width() - margin.right())
                        + (Double.isNaN(left) && !Double.isNaN(right) ? 0 : margin.left());
        double y =
                start(top, bottom, parent.height() - laid.box().height() - margin.bottom())
                        + (Double.isNaN(top) && !Double.isNaN(bottom) ? 0 : margin.top());
        return laid.shifted(x, y);
    }

    private static double start(double near, double far, double free) {
        if (!Double.isNaN(near)) {
            return near;
        }
        return Double.isNaN(far) ? 0 : free - far;
    }
}
