package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Node;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import java.util.EnumSet;
import java.util.Set;

final class Flow {
    private static final Set<Keyword> TOGETHER =
            EnumSet.of(
                    Keyword.INLINE,
                    Keyword.INLINE_BLOCK,
                    Keyword.INLINE_FLEX,
                    Keyword.INLINE_GRID,
                    Keyword.NONE);

    private final Layout layout;
    private final Style style;
    private final Size inner;
    private final Content content = new Content();
    private double down;
    private final Margins margins;
    private Margins.Merged margin = Margins.Merged.NONE;
    private boolean started;
    private boolean boxes;

    Flow(Layout layout, Style style, Size inner) {
        this.layout = layout;
        this.style = style;
        this.inner = inner;
        this.margins = new Margins(layout, inner.width());
    }

    static boolean takesLine(Style style) {
        return !TOGETHER.contains(style.keyword(Property.DISPLAY));
    }

    Content lay(Element element) {
        Lines measured = layout.known(element).measured();
        if (measured != null && !layout.loose() && measured.fits(inner.width())) {
            content.grow(measured.finish(content, inner.width(), 0));
            return content;
        }
        started = !margins.opensAbove(element);
        close(flow(element));
        down += margins.opensBelow(element) || !started ? 0 : margin.size();
        content.grow(down);
        return content;
    }

    private Lines flow(Element element) {
        Lines lines = lines();
        for (Node node : layout.nodes(element)) {
            if (node instanceof Element child && layout.style(child).leaves()) {
                spot(child, lines);
                continue;
            }
            if (node instanceof Element child && takesLine(layout.style(child))) {
                close(lines);
                lines = lines();
                block(child);
            } else {
                lines.add(node, element, style);
            }
        }
        return lines;
    }

    boolean holdsBoxes() {
        return boxes;
    }

    private Lines lines() {
        return new Lines(layout, style, inner.width(), this::atom);
    }

    private Fragment atom(Element child, double width) {
        boxes = true;
        double wanted = Extents.wide(layout.style(child), width);
        if (Double.isNaN(wanted)) {
            wanted = layout.widths().fit(child, width);
        }
        double wide = Extents.wideness(layout.style(child), width, wanted);
        return layout.lay(new Layout.Request(child, inner, new Size(wide, Double.NaN)));
    }

    private void spot(Element child, Lines lines) {
        boolean flowing = TOGETHER.contains(layout.style(child).keyword(Property.DISPLAY));
        double before = started ? margin.size() : 0;
        Point end = lines.end(flowing ? Lines.Turn.SAME : Lines.Turn.NEXT);
        layout.known(child).spot(new Point(end.x(), down + before + end.y()));
    }

    private void close(Lines lines) {
        if (lines.empty()) {
            return;
        }
        down += started ? margin.size() : 0;
        down += lines.finish(content, inner.width(), down);
        margin = Margins.Merged.NONE;
        started = true;
    }

    private void block(Element child) {
        boxes = true;
        Style own = layout.style(child);
        Edges around = own.margin(inner.width());
        Fragment laid = layout.lay(new Layout.Request(child, inner, Size.FREE));
        double free = inner.width() - laid.box().width() - around.horizontal();
        double x = around.left() + pushed(own, free);
        Margins.Merged above = margin.with(margins.above(child));
        double y = down + (started ? above.size() : 0);
        content.add(Pins.nudged(laid.shifted(x, y), inner));
        if (margins.empty(child)) {
            margin = above.with(margins.below(child));
            return;
        }
        down = y + laid.box().height();
        margin = margins.below(child);
        started = true;
    }

    private static double pushed(Style own, double free) {
        if (!own.length(Property.MARGIN_LEFT).automatic() || free <= 0) {
            return 0;
        }
        return own.length(Property.MARGIN_RIGHT).automatic() ? free / 2 : free;
    }
}
