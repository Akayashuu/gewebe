package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.dom.Node;
import dev.vsk.vitrail.dom.Text;
import dev.vsk.vitrail.geometry.Edges;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.style.Keyword;
import dev.vsk.vitrail.style.Property;
import dev.vsk.vitrail.style.Style;
import java.util.List;

final class Flow {
    private final Layout layout;
    private final Style style;
    private final Size inner;
    private final Content content = Content.empty();
    private double down;

    Flow(Layout layout, Style style, Size inner) {
        this.layout = layout;
        this.style = style;
        this.inner = inner;
    }

    static List<Node> nodes(Element element) {
        if (!element.tag().equals("input")) {
            return element.children();
        }
        String value = element.attribute("value").orElse("");
        String shown = value.isEmpty() ? element.attribute("placeholder").orElse("") : value;
        return List.of(new Text(shown.replace(' ', '\u00a0')));
    }

    static boolean takesLine(Style style) {
        return switch (style.keyword(Property.DISPLAY)) {
            case INLINE, INLINE_BLOCK, NONE -> false;
            default -> true;
        };
    }

    Content lay(Element element) {
        Lines lines = new Lines(layout, style, inner.width());
        for (Node node : nodes(element)) {
            if (node instanceof Element child && layout.absolute(child)) {
                continue;
            }
            if (node instanceof Element child && takesLine(layout.style(child))) {
                close(lines);
                lines = new Lines(layout, style, inner.width());
                block(child);
            } else {
                lines.add(node, element, style);
            }
        }
        close(lines);
        return new Content(content.children(), content.pieces(), down);
    }

    private void close(Lines lines) {
        down += lines.finish(content, down);
    }

    private void block(Element child) {
        Style own = layout.style(child);
        Edges margin = own.margin(inner.width());
        Fragment laid = layout.lay(new Layout.Request(child, inner, Size.FREE));
        double free = inner.width() - laid.box().width() - margin.horizontal();
        double x = margin.left() + pushed(own, free);
        Fragment placed = laid.shifted(x, down + margin.top());
        content.children().add(Nudge.applied(placed, inner));
        down += margin.vertical() + laid.box().height();
    }

    private static double pushed(Style own, double free) {
        if (!own.length(Property.MARGIN_LEFT).automatic() || free <= 0) {
            return 0;
        }
        return own.length(Property.MARGIN_RIGHT).automatic() ? free / 2 : free;
    }

    static boolean breaks(Style style) {
        return style.keyword(Property.WHITE_SPACE) != Keyword.NOWRAP;
    }
}
