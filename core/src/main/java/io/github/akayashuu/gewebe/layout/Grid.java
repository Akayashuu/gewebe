package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Track;
import io.github.akayashuu.gewebe.style.Tracks;
import java.util.ArrayList;
import java.util.List;

final class Grid {
    private final Layout layout;
    private final Style style;
    private final Size inner;
    private final double gap;
    private final double rowGap;

    Grid(Layout layout, Style style, Size inner) {
        this.layout = layout;
        this.style = style;
        this.inner = inner;
        this.gap = style.length(Property.COLUMN_GAP).within(inner.width(), 0);
        this.rowGap = style.length(Property.ROW_GAP).within(inner.width(), 0);
    }

    Content lay(Element element) {
        List<Track> columns = tracks(Axis.ACROSS, inner.width());
        List<Track> rows = tracks(Axis.DOWN, inner.height());
        List<Cells.Cell> cells = placed(element, columns.size(), rows.size());
        List<Track> across = completed(columns, cells, Axis.ACROSS);
        Keyword justify = style.keyword(Property.JUSTIFY_CONTENT);
        Cells.Sizes widths =
                new Cells(across, cells, Axis.ACROSS, gap)
                        .sizes(inner.width(), widths(), Cells.Rest.of(justify));
        List<Track> down = completed(rows, cells, Axis.DOWN);
        Keyword align = style.keyword(Property.ALIGN_CONTENT);
        Cells.Sizes heights =
                new Cells(down, cells, Axis.DOWN, rowGap)
                        .sizes(inner.height(), heights(widths), Cells.Rest.of(align));
        Spread columnSpread = spread(justify, inner.width(), widths);
        Spread rowSpread = spread(align, inner.height(), heights);
        Content content = new Content();
        for (Cells.Cell cell : cells) {
            double x =
                    columnSpread.before()
                            + widths.before(cell.across().start())
                            + columnSpread.between() * cell.across().start();
            double y =
                    rowSpread.before()
                            + heights.before(cell.down().start())
                            + rowSpread.between() * cell.down().start();
            Size space = new Size(widths.of(cell.across()), heights.of(cell.down()));
            content.add(Pins.nudged(fitted(cell.element(), space).shifted(x, y), space));
        }
        content.grow(heights.total());
        return content;
    }

    double width(Element element, Widths.Fit fit) {
        List<Track> columns = tracks(Axis.ACROSS, Double.NaN);
        int rows = tracks(Axis.DOWN, Double.NaN).size();
        List<Cells.Cell> cells = placed(element, columns.size(), rows);
        Cells across = new Cells(completed(columns, cells, Axis.ACROSS), cells, Axis.ACROSS, gap);
        return across.sizes(Double.NaN, needs(layout, fit), Cells.Rest.LEAVE).total();
    }

    static Cells.Needs needs(Layout layout, Widths.Fit fit) {
        return new Cells.Needs(
                cell -> layout.widths().outer(cell.element(), Widths.Fit.NARROW),
                cell -> layout.widths().outer(cell.element(), fit));
    }

    private Cells.Needs widths() {
        return needs(layout, Widths.Fit.WIDE);
    }

    private Cells.Needs heights(Cells.Sizes widths) {
        return Cells.Needs.same(cell -> height(cell, widths));
    }

    private double height(Cells.Cell cell, Cells.Sizes widths) {
        Size space = new Size(widths.of(cell.across()), Double.NaN);
        double margin = layout.style(cell.element()).margin(space.width()).vertical();
        return lay(cell.element(), space, Double.NaN).box().height() + margin;
    }

    private Spread spread(Keyword wanted, double space, Cells.Sizes sizes) {
        return Double.isNaN(space)
                ? Spread.NONE
                : Spread.of(wanted, space - sizes.total(), sizes.count());
    }

    private List<Track> tracks(Axis axis, double space) {
        Tracks written = style.as(Tracks.class, templates(axis));
        return written.filling(space, axis == Axis.ACROSS ? gap : rowGap);
    }

    private static Property templates(Axis axis) {
        return axis.property(Property.GRID_TEMPLATE_COLUMNS, Property.GRID_TEMPLATE_ROWS);
    }

    private List<Track> completed(List<Track> written, List<Cells.Cell> cells, Axis axis) {
        int needed = Cells.reach(cells, axis);
        Property property = axis.property(Property.GRID_AUTO_COLUMNS, Property.GRID_AUTO_ROWS);
        List<Track> usual = style.as(Tracks.class, property).all();
        List<Track> all = new ArrayList<>(written);
        while (all.size() < needed) {
            all.add(usual.get((all.size() - written.size()) % usual.size()));
        }
        Tracks.Again again = style.as(Tracks.class, templates(axis)).again();
        boolean fits = axis == Axis.ACROSS && again.repeat() == Tracks.Repeat.FIT;
        return fits ? all.subList(0, Math.max(1, Math.min(all.size(), needed))) : all;
    }

    private List<Cells.Cell> placed(Element element, int columns, int rows) {
        return new Placing(layout, style, columns, rows).placed(layout.ordered(element));
    }

    private Fragment fitted(Element element, Size space) {
        Style own = layout.style(element);
        Edges margin = own.margin(space.width());
        Keyword alignment = alignment(own, Property.ALIGN_SELF, Property.ALIGN_ITEMS);
        boolean fills =
                !layout.solid(element)
                        && Layout.stretches(own, own.length(Property.HEIGHT), alignment);
        double tall = Extents.tallness(own, space, space.height() - margin.vertical());
        Fragment laid = lay(element, space, fills ? tall : Double.NaN);
        double freeAcross = space.width() - laid.box().width() - margin.horizontal();
        double freeDown = space.height() - laid.box().height() - margin.vertical();
        Keyword justify = alignment(own, Property.JUSTIFY_SELF, Property.JUSTIFY_ITEMS);
        double x =
                own.length(Property.MARGIN_LEFT).automatic()
                        ? freeAcross / (own.length(Property.MARGIN_RIGHT).automatic() ? 2 : 1)
                        : Spread.shift(justify, freeAcross);
        return laid.shifted(margin.left() + x, margin.top() + Spread.shift(alignment, freeDown));
    }

    private Keyword alignment(Style own, Property self, Property items) {
        Keyword wanted = own.keyword(self);
        return wanted == Keyword.AUTO ? style.keyword(items) : wanted;
    }

    private Fragment lay(Element element, Size space, double height) {
        Style own = layout.style(element);
        Keyword justify = alignment(own, Property.JUSTIFY_SELF, Property.JUSTIFY_ITEMS);
        boolean fills =
                !layout.solid(element)
                        && Layout.stretches(own, own.length(Property.WIDTH), justify);
        double free = space.width() - own.margin(space.width()).horizontal();
        double wide = Extents.wide(own, space.width());
        if (Double.isNaN(wide)) {
            wide = fills ? free : layout.widths().fit(element, space.width());
        }
        Size fixed = new Size(Extents.wideness(own, space.width(), wide), height);
        return layout.lay(new Layout.Request(element, space, fixed));
    }
}
