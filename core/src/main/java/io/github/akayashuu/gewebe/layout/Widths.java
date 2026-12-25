package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Node;
import io.github.akayashuu.gewebe.dom.Role;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import java.util.List;
import java.util.Map;

final class Widths {
    enum Fit {
        NARROW,
        WIDE
    }

    private final Layout layout;

    Widths(Layout layout) {
        this.layout = layout;
    }

    double fit(Element element, double space) {
        double free = space - layout.style(element).margin(space).horizontal();
        double wide = of(element, Fit.WIDE);
        return wide <= free ? wide : Math.max(of(element, Fit.NARROW), free);
    }

    double around(Element table, double wanted) {
        Style style = layout.style(table);
        double inset = style.inset(0).horizontal();
        return wanted >= content(table, style, Fit.WIDE) + inset
                ? wanted
                : Math.max(wanted, least(table));
    }

    double least(Element element) {
        if (layout.solid(element)) {
            return of(element, Fit.NARROW);
        }
        Known here = layout.known(element);
        if (Double.isNaN(here.least())) {
            Style style = here.style();
            here.least(content(element, style, Fit.NARROW) + style.inset(0).horizontal());
        }
        return here.least();
    }

    double of(Element element, Fit fit) {
        Map<Fit, Double> known = layout.known(element).widths();
        Double found = known.get(fit);
        if (found == null) {
            found = measure(element, fit);
            known.put(fit, found);
        }
        return found;
    }

    double outer(Element element, Fit fit) {
        return of(element, fit) + layout.style(element).margin(0).horizontal();
    }

    private double measure(Element element, Fit fit) {
        Style style = layout.style(element);
        double written = style.length(Property.WIDTH).within(Double.NaN);
        double inset = style.inset(0).horizontal();
        double width = written;
        if (Double.isNaN(width) && element.role() == Role.IMAGE) {
            double tall = style.length(Property.HEIGHT).within(Double.NaN);
            double ratio = layout.ratio(element, style);
            Size natural = layout.natural(element);
            width = Double.isNaN(tall) ? natural.width() + inset : tall * ratio;
        }
        if (Double.isNaN(width)) {
            width = content(element, style, fit) + inset;
        }
        return Layout.wideness(style, 0, width);
    }

    private double content(Element element, Style style, Fit fit) {
        if (layout.solid(element)) {
            return 0;
        }
        return switch (Layout.Kind.of(style)) {
            case FLEX -> flex(element, style, fit);
            case GRID -> new Grid(layout, style, Size.FREE).width(element, fit);
            case TABLE -> new Table(layout, style, Size.FREE).width(element, fit);
            case FLOW -> flow(element, style, fit);
        };
    }

    private double flex(Element element, Style style, Fit fit) {
        Keyword direction = style.keyword(Property.FLEX_DIRECTION);
        boolean stacked =
                direction == Keyword.COLUMN
                        || direction == Keyword.COLUMN_REVERSE
                        || (fit == Fit.NARROW && style.keyword(Property.FLEX_WRAP) == Keyword.WRAP);
        double gap = style.length(Property.COLUMN_GAP).within(0, 0);
        List<Element> items = layout.items(element);
        double sum = 0;
        double widest = 0;
        for (Element child : items) {
            double wide = outer(child, fit);
            sum += wide;
            widest = Math.max(widest, wide);
        }
        return stacked ? widest : sum + gap * Math.max(0, items.size() - 1);
    }

    private double flow(Element element, Style style, Fit fit) {
        double widest = 0;
        boolean blocks = false;
        Lines lines = lines(style, fit);
        for (Node node : layout.nodes(element)) {
            boolean block =
                    node instanceof Element child
                            && layout.shown(child)
                            && !layout.style(child).leaves()
                            && Flow.takesLine(layout.style(child));
            if (block && node instanceof Element child) {
                blocks = true;
                widest = Math.max(widest, Math.max(lines.longest(), outer(child, fit)));
                lines = lines(style, fit);
            } else {
                lines.add(node, element, style);
            }
        }
        if (fit == Fit.WIDE && !blocks) {
            layout.known(element).measured(lines);
        }
        return Math.max(widest, lines.longest());
    }

    private Lines lines(Style style, Fit fit) {
        double width = fit == Fit.WIDE ? Double.POSITIVE_INFINITY : 0;
        return new Lines(layout, style, width, (child, space) -> stub(child, fit));
    }

    private Fragment stub(Element child, Fit fit) {
        Box box = new Box(0, 0, of(child, fit), 0);
        return new Fragment(child, layout.style(child), box, Fragment.Inside.NOTHING);
    }
}
