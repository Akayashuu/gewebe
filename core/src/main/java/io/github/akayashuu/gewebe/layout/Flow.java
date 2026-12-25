package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Node;
import io.github.akayashuu.gewebe.geometry.Edges;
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
    private double margin;
    private boolean boxes;

    Flow(Layout layout, Style style, Size inner) {
        this.layout = layout;
        this.style = style;
        this.inner = inner;
    }

    static boolean takesLine(Style style) {
        return !TOGETHER.contains(style.keyword(Property.DISPLAY));
    }

    Content lay(Element element) {
        Lines measured = layout.known(element).measured();
        if (measured != null && measured.fits(inner.width())) {
            content.grow(measured.finish(content, inner.width(), 0));
            return content;
        }
        Lines lines = lines();
        for (Node node : layout.nodes(element)) {
            if (node instanceof Element child && layout.style(child).leaves()) {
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
        close(lines);
        content.grow(down);
        return content;
    }

    boolean holdsBoxes() {
        return boxes;
    }

    private Lines lines() {
        return new Lines(layout, style, inner.width(), this::atom);
    }

    private Fragment atom(Element child, double width) {
        boxes = true;
        double wanted = layout.style(child).length(Property.WIDTH).within(width);
        if (Double.isNaN(wanted)) {
            wanted = layout.widths().fit(child, width);
        }
        double wide = Layout.wideness(layout.style(child), width, wanted);
        return layout.lay(new Layout.Request(child, inner, new Size(wide, Double.NaN)));
    }

    private void close(Lines lines) {
        double tall = lines.finish(content, inner.width(), down);
        down += tall;
        margin = tall > 0 ? 0 : margin;
    }

    private void block(Element child) {
        boxes = true;
        Style own = layout.style(child);
        Edges around = own.margin(inner.width());
        Fragment laid = layout.lay(new Layout.Request(child, inner, Size.FREE));
        double free = inner.width() - laid.box().width() - around.horizontal();
        double x = around.left() + pushed(own, free);
        double shared = Math.max(0, Math.min(margin, around.top()));
        double y = down - shared + around.top();
        content.add(Pins.nudged(laid.shifted(x, y), inner));
        down = y + laid.box().height() + around.bottom();
        margin = around.bottom();
    }

    private static double pushed(Style own, double free) {
        if (!own.length(Property.MARGIN_LEFT).automatic() || free <= 0) {
            return 0;
        }
        return own.length(Property.MARGIN_RIGHT).automatic() ? free / 2 : free;
    }
}
