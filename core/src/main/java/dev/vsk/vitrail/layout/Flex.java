package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.style.Keyword;
import dev.vsk.vitrail.style.Property;
import dev.vsk.vitrail.style.Style;
import java.util.ArrayList;
import java.util.List;

final class Flex {
    private final Layout layout;
    private final Style style;
    private final Size inner;
    private final Axis axis;
    private final double gap;
    private final double lineGap;
    private final Content content = Content.empty();

    Flex(Layout layout, Style style, Size inner) {
        this.layout = layout;
        this.style = style;
        this.inner = inner;
        this.axis = style.keyword(Property.FLEX_DIRECTION) == Keyword.ROW ? Axis.ACROSS : Axis.DOWN;
        this.gap = gap(axis.property(Property.COLUMN_GAP, Property.ROW_GAP));
        this.lineGap = gap(axis.property(Property.ROW_GAP, Property.COLUMN_GAP));
    }

    Content lay(Element element) {
        List<List<Item>> lines = lines(element);
        double cross = 0;
        double longest = 0;
        for (List<Item> line : lines) {
            double tall =
                    line(line, cross, lines.size() == 1 ? axis.other().of(inner) : Double.NaN);
            cross += tall + lineGap;
            longest = Math.max(longest, outer(line));
        }
        double depth = Math.max(0, cross - lineGap);
        return new Content(
                content.children(), content.pieces(), axis == Axis.ACROSS ? depth : longest);
    }

    private double gap(Property property) {
        return style.length(property).within(inner.width(), 0);
    }

    private List<List<Item>> lines(Element element) {
        boolean wraps = style.keyword(Property.FLEX_WRAP) == Keyword.WRAP;
        List<List<Item>> lines = new ArrayList<>();
        List<Item> line = new ArrayList<>();
        for (Element child : layout.flowing(element)) {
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
        return lines;
    }

    private Item item(Element child) {
        Style own = layout.style(child);
        double written = own.length(Property.FLEX_BASIS).within(axis.of(inner));
        Property size = axis.property(Property.WIDTH, Property.HEIGHT);
        double base = Double.isNaN(written) ? own.length(size).within(axis.of(inner)) : written;
        double natural = Double.isNaN(base) ? natural(child) : base;
        double least = own.keyword(Property.OVERFLOW) == Keyword.VISIBLE ? least(child) : 0;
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
        Fragment laid = layout.lay(new Layout.Request(child, free(), fixed));
        double height = laid.box().height();
        boolean solid = child.tag().equals("img");
        return new Tall(height, solid ? height : laid.inside().depth());
    }

    private Size free() {
        return new Size(inner.width(), Double.NaN);
    }

    private double crossWidth(Element child) {
        Style own = layout.style(child);
        double stretched = inner.width() - own.margin(inner.width()).horizontal();
        double natural =
                alignment(own) == Keyword.STRETCH
                        ? stretched
                        : layout.widths().fit(child, inner.width());
        double wanted = own.length(Property.WIDTH).within(inner.width(), natural);
        return Layout.wideness(own, inner.width(), wanted);
    }

    private double outer(List<Item> line) {
        return line.stream().mapToDouble(Item::outer).sum() + gap * (line.size() - 1);
    }

    private double line(List<Item> line, double cross, double height) {
        double space = axis.of(inner);
        if (!Double.isNaN(space)) {
            Shares.spread(line, space - gap * (line.size() - 1));
        }
        List<Fragment> laid = line.stream().map(this::lay).toList();
        double tall = Double.isNaN(height) ? tallest(line, laid) : height;
        double free = Double.isNaN(space) ? 0 : space - outer(line);
        int automatic = line.stream().mapToInt(Item::automaticMargins).sum();
        double pushed = automatic > 0 ? Math.max(0, free) / automatic : 0;
        Spread spread =
                automatic > 0
                        ? new Spread(0, 0)
                        : Spread.of(style.keyword(Property.JUSTIFY_CONTENT), free, line.size());
        double along = spread.before();
        for (int at = 0; at < line.size(); at++) {
            Item item = line.get(at);
            along += item.startsAutomatic() ? pushed : 0;
            Size start = axis.size(along + axis.before(item.margin()), cross);
            put(item, laid.get(at), start, tall);
            along += item.outer() + gap + spread.between() + (item.endsAutomatic() ? pushed : 0);
        }
        return tall;
    }

    private Fragment lay(Item item) {
        Size fixed =
                axis == Axis.ACROSS
                        ? new Size(item.main(), Double.NaN)
                        : new Size(crossWidth(item.element()), item.main());
        return layout.lay(new Layout.Request(item.element(), inner, fixed));
    }

    private double tallest(List<Item> line, List<Fragment> laid) {
        double tallest = 0;
        for (int at = 0; at < line.size(); at++) {
            tallest = Math.max(tallest, crossed(line.get(at), laid.get(at)));
        }
        return tallest;
    }

    private double crossed(Item item, Fragment laid) {
        Size size = new Size(laid.box().width(), laid.box().height());
        return axis.other().of(size) + axis.other().around(item.margin());
    }

    private void put(Item item, Fragment laid, Size start, double tall) {
        Fragment placed = laid;
        Keyword alignment = alignment(item.style());
        if (axis == Axis.ACROSS
                && alignment == Keyword.STRETCH
                && item.style().length(Property.HEIGHT).automatic()) {
            double height = Layout.tallness(item.style(), inner, tall - item.margin().vertical());
            placed =
                    layout.lay(
                            new Layout.Request(
                                    item.element(), inner, new Size(item.main(), height)));
        }
        double free = tall - crossed(item, placed);
        double shift =
                axis.other().before(item.margin())
                        + switch (alignment) {
                            case CENTER -> free / 2;
                            case END -> free;
                            default -> 0;
                        };
        Size nudge = axis.size(0, shift);
        Fragment moved =
                placed.shifted(start.width() + nudge.width(), start.height() + nudge.height());
        content.children().add(Nudge.applied(moved, inner));
    }

    private Keyword alignment(Style own) {
        Keyword wanted = own.keyword(Property.ALIGN_SELF);
        return wanted == Keyword.AUTO ? style.keyword(Property.ALIGN_ITEMS) : wanted;
    }
}
