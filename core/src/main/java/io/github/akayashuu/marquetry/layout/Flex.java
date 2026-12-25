package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

final class Flex {
    private final Layout layout;
    private final Style style;
    private final Size inner;
    private final Axis axis;
    private final boolean backwards;
    private final double gap;
    private final double lineGap;
    private final Content content = new Content();

    Flex(Layout layout, Style style, Size inner) {
        this.layout = layout;
        this.style = style;
        this.inner = inner;
        Keyword direction = style.keyword(Property.FLEX_DIRECTION);
        this.backwards = direction == Keyword.ROW_REVERSE || direction == Keyword.COLUMN_REVERSE;
        boolean across = direction == Keyword.ROW || direction == Keyword.ROW_REVERSE;
        this.axis = across ? Axis.ACROSS : Axis.DOWN;
        this.gap = gap(axis.property(Property.COLUMN_GAP, Property.ROW_GAP));
        this.lineGap = gap(axis.property(Property.ROW_GAP, Property.COLUMN_GAP));
    }

    private record Laid(List<Item> items, List<Fragment> fragments, double tall) {}

    Content lay(Element element) {
        List<Laid> lines = lines(element).stream().map(this::lay).toList();
        double space = axis.other().of(inner);
        double used =
                lines.stream().mapToDouble(Laid::tall).sum()
                        + lineGap * Math.max(0, lines.size() - 1);
        double free = Double.isNaN(space) ? 0 : space - used;
        Keyword packing = style.keyword(Property.ALIGN_CONTENT);
        boolean stretched = packing == Keyword.NORMAL || packing == Keyword.STRETCH;
        double extra = stretched && !lines.isEmpty() ? extra(free, lines.size()) : 0;
        Spread spread =
                stretched ? Spread.NONE : Spread.of(packing, free, Math.max(1, lines.size()));
        double cross = spread.before();
        double longest = 0;
        for (Laid line : lines) {
            double tall = line.tall + extra;
            put(line, cross, tall);
            cross += tall + lineGap + spread.between();
            longest = Math.max(longest, outer(line.items));
        }
        double depth = Math.max(0, cross - lineGap - spread.between());
        content.grow(axis == Axis.ACROSS ? depth : longest);
        return content;
    }

    private double extra(double free, int lines) {
        boolean single = lines == 1 && style.keyword(Property.FLEX_WRAP) != Keyword.WRAP;
        return free > 0 || single ? free / lines : 0;
    }

    private double gap(Property property) {
        return style.length(property).within(inner.width(), 0);
    }

    private List<List<Item>> lines(Element element) {
        boolean wraps = style.keyword(Property.FLEX_WRAP) == Keyword.WRAP;
        List<Element> children = new ArrayList<>(layout.items(element));
        children.sort(
                Comparator.comparingDouble(child -> layout.style(child).amount(Property.ORDER)));
        List<List<Item>> lines = new ArrayList<>();
        List<Item> line = new ArrayList<>();
        for (Element child : children) {
            Item item = item(child);
            if (wraps && !line.isEmpty() && outer(line) + gap + item.outer() > axis.of(inner)) {
                lines.add(line);
                line = new ArrayList<>();
            }
            line.add(item);
        }
        if (!line.isEmpty()) {
            lines.add(line);
        }
        if (backwards) {
            lines.forEach(Collections::reverse);
        }
        return lines;
    }

    private Item item(Element child) {
        Style own = layout.style(child);
        double written = own.length(Property.FLEX_BASIS).within(axis.of(inner));
        Property size = axis.property(Property.WIDTH, Property.HEIGHT);
        double base = Double.isNaN(written) ? own.length(size).within(axis.of(inner)) : written;
        double natural = Double.isNaN(base) ? natural(child) : base;
        double least = own.cuts() ? 0 : least(child);
        return new Item(child, own, axis, new Item.Measure(inner, natural, least));
    }

    private double least(Element child) {
        double content = axis == Axis.ACROSS ? layout.widths().least(child) : tall(child).depth();
        Property size = axis.property(Property.WIDTH, Property.HEIGHT);
        double written = layout.style(child).length(size).within(axis.of(inner));
        return Double.isNaN(written) ? content : Math.min(content, written);
    }

    private double natural(Element child) {
        return axis == Axis.ACROSS
                ? layout.widths().of(child, Widths.Fit.WIDE)
                : tall(child).height();
    }

    private record Tall(double height, double depth) {}

    private Tall tall(Element child) {
        Size fixed = new Size(crossWidth(child), Double.NaN);
        Fragment laid =
                layout.lay(new Layout.Request(child, new Size(inner.width(), Double.NaN), fixed));
        double height = laid.box().height();
        return new Tall(height, layout.solid(child) ? height : laid.inside().extent().height());
    }

    private double crossWidth(Element child) {
        Style own = layout.style(child);
        double stretched = inner.width() - own.margin(inner.width()).horizontal();
        boolean fills =
                !layout.solid(child)
                        && Layout.stretches(own, own.length(Property.WIDTH), alignment(own));
        double natural = fills ? stretched : layout.widths().fit(child, inner.width());
        double wanted = own.length(Property.WIDTH).within(inner.width(), natural);
        return Layout.wideness(own, inner.width(), wanted);
    }

    private double outer(List<Item> line) {
        return line.stream().mapToDouble(Item::outer).sum() + gap * (line.size() - 1);
    }

    private Laid lay(List<Item> line) {
        double space = axis.of(inner);
        if (!Double.isNaN(space)) {
            Shares.spread(line, space - gap * (line.size() - 1));
        }
        List<Fragment> laid = line.stream().map(this::lay).toList();
        double tallest = 0;
        for (int at = 0; at < line.size(); at++) {
            tallest = Math.max(tallest, crossed(line.get(at), laid.get(at)));
        }
        return new Laid(line, laid, tallest);
    }

    private void put(Laid line, double cross, double tall) {
        List<Item> items = line.items;
        double space = axis.of(inner);
        double free = Double.isNaN(space) ? 0 : space - outer(items);
        int automatic = items.stream().mapToInt(Item::automaticMargins).sum();
        double pushed = automatic > 0 ? Math.max(0, free) / automatic : 0;
        Keyword justify = style.keyword(Property.JUSTIFY_CONTENT);
        Spread spread =
                automatic > 0
                        ? Spread.NONE
                        : Spread.of(
                                backwards ? Spread.reversed(justify) : justify, free, items.size());
        double baseline = baseline(line);
        double along = spread.before();
        for (int at = 0; at < items.size(); at++) {
            Item item = items.get(at);
            along += item.startsAutomatic() ? pushed : 0;
            Fragment placed = stretched(item, line.fragments.get(at), tall);
            double shift = shift(item, placed, tall, baseline);
            Size start = axis.size(along + axis.before(item.margin()), cross + shift);
            content.add(Pins.nudged(placed.shifted(start.width(), start.height()), inner));
            along += item.outer() + gap + spread.between() + (item.endsAutomatic() ? pushed : 0);
        }
    }

    private Fragment lay(Item item) {
        Size fixed =
                axis == Axis.ACROSS
                        ? new Size(item.main(), Double.NaN)
                        : new Size(crossWidth(item.element()), item.main());
        return layout.lay(new Layout.Request(item.element(), inner, fixed));
    }

    private double crossed(Item item, Fragment laid) {
        return axis.other().of(laid.box().size()) + axis.other().around(item.margin());
    }

    private Fragment stretched(Item item, Fragment laid, double tall) {
        Style own = item.style();
        boolean stretches =
                axis == Axis.ACROSS
                        && !layout.solid(item.element())
                        && Layout.stretches(own, own.length(Property.HEIGHT), alignment(own));
        if (!stretches) {
            return laid;
        }
        double height = Layout.tallness(own, inner, tall - item.margin().vertical());
        return layout.lay(new Layout.Request(item.element(), inner, new Size(item.main(), height)));
    }

    private double baseline(Laid line) {
        double lowest = 0;
        for (int at = 0; at < line.items.size(); at++) {
            if (alignment(line.items.get(at).style()) == Keyword.BASELINE) {
                double top = line.items.get(at).margin().top();
                lowest = Math.max(lowest, top + line.fragments.get(at).baseline());
            }
        }
        return lowest;
    }

    private double shift(Item item, Fragment placed, double tall, double baseline) {
        Keyword alignment = alignment(item.style());
        double before = axis.other().before(item.margin());
        if (alignment == Keyword.BASELINE && axis == Axis.ACROSS) {
            return baseline - placed.baseline();
        }
        Property start = axis.other().property(Property.MARGIN_LEFT, Property.MARGIN_TOP);
        Property end = axis.other().property(Property.MARGIN_RIGHT, Property.MARGIN_BOTTOM);
        double free = tall - crossed(item, placed);
        if (item.style().length(start).automatic()) {
            return item.style().length(end).automatic() ? free / 2 : free;
        }
        return before + Spread.shift(alignment, free);
    }

    private Keyword alignment(Style own) {
        Keyword wanted = own.keyword(Property.ALIGN_SELF);
        return wanted == Keyword.AUTO ? style.keyword(Property.ALIGN_ITEMS) : wanted;
    }
}
