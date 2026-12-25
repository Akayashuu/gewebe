package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Placement;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;
import io.github.akayashuu.marquetry.style.Track;
import io.github.akayashuu.marquetry.style.Tracks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
        List<Element> items = items(element);
        List<Track> columns = tracks(Property.GRID_TEMPLATE_COLUMNS, inner.width(), gap);
        List<Cells.Cell> cells = placed(items, Math.max(1, columns.size()));
        List<Track> across = completed(columns, cells, Axis.ACROSS, Track.Sized.AUTO);
        Keyword justify = style.keyword(Property.JUSTIFY_CONTENT);
        Cells.Sizes widths =
                new Cells(across, cells, Axis.ACROSS, gap)
                        .sizes(inner.width(), widths(), Cells.Rest.of(justify));
        List<Track> rows = tracks(Property.GRID_TEMPLATE_ROWS, inner.height(), rowGap);
        Track usual = style.as(Tracks.class, Property.GRID_AUTO_ROWS).all().getFirst();
        List<Track> down = completed(rows, cells, Axis.DOWN, usual);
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
        List<Track> columns = tracks(Property.GRID_TEMPLATE_COLUMNS, Double.NaN, gap);
        List<Cells.Cell> cells = placed(items(element), Math.max(1, columns.size()));
        Cells across =
                new Cells(
                        completed(columns, cells, Axis.ACROSS, Track.Sized.AUTO),
                        cells,
                        Axis.ACROSS,
                        gap);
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
        return new Cells.Needs(cell -> height(cell, widths), cell -> height(cell, widths));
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

    private List<Element> items(Element element) {
        List<Element> items = new ArrayList<>(layout.items(element));
        items.sort(Comparator.comparingDouble(child -> layout.style(child).amount(Property.ORDER)));
        return items;
    }

    private List<Track> tracks(Property property, double space, double between) {
        Tracks written = style.as(Tracks.class, property);
        if (written.repeat() == Tracks.Repeat.ONCE || Double.isNaN(space)) {
            return written.all();
        }
        double once = 0;
        for (Track track : written.all()) {
            once += Math.max(1, track.least(space)) + between;
        }
        int times = (int) Math.max(1, Math.floor((space + between) / once));
        List<Track> all = new ArrayList<>();
        for (int time = 0; time < times; time++) {
            all.addAll(written.all());
        }
        return all;
    }

    private List<Track> completed(
            List<Track> written, List<Cells.Cell> cells, Axis axis, Track usual) {
        int needed = cells.stream().mapToInt(cell -> cell.along(axis).end()).max().orElse(0);
        List<Track> all = new ArrayList<>(written);
        while (all.size() < needed) {
            all.add(usual);
        }
        boolean fits =
                axis == Axis.ACROSS
                        && style.as(Tracks.class, Property.GRID_TEMPLATE_COLUMNS).repeat()
                                == Tracks.Repeat.FIT;
        return fits ? all.subList(0, Math.max(1, Math.min(all.size(), needed))) : all;
    }

    private record Spot(int row, int column) {}

    private List<Cells.Cell> placed(List<Element> items, int columns) {
        List<Cells.Cell> cells = new ArrayList<>();
        Set<Spot> taken = new HashSet<>();
        Spot cursor = new Spot(0, 0);
        for (Element item : items) {
            Placement across = layout.style(item).as(Placement.class, Property.GRID_COLUMN);
            Placement down = layout.style(item).as(Placement.class, Property.GRID_ROW);
            Cells.Span column = span(across, columns);
            Cells.Span row = span(down, 1);
            Spot spot =
                    across.line() != 0 && down.line() != 0
                            ? new Spot(row.start(), column.start())
                            : free(taken, cursor, new Wanted(across, down, column, row, columns));
            Cells.Cell cell =
                    new Cells.Cell(
                            item,
                            new Cells.Span(spot.column, column.count()),
                            new Cells.Span(spot.row, row.count()));
            cells.add(cell);
            take(taken, cell);
            cursor = across.line() == 0 && down.line() == 0 ? spot : cursor;
        }
        return cells;
    }

    private static Cells.Span span(Placement placement, int tracks) {
        int count = placement.span() < 0 ? tracks : placement.span();
        int start = placement.line() < 0 ? tracks + placement.line() : placement.line() - 1;
        int from = Math.max(0, start);
        boolean toEnd = placement.span() < 0;
        return new Cells.Span(from, toEnd ? Math.max(1, tracks - from) : count);
    }

    private record Wanted(
            Placement across, Placement down, Cells.Span column, Cells.Span row, int columns) {
        boolean allows(Spot spot) {
            boolean fits = spot.column == 0 || spot.column + column.count() <= columns;
            return fits
                    && (across.line() == 0 || spot.column == column.start())
                    && (down.line() == 0 || spot.row == row.start());
        }
    }

    private static Spot free(Set<Spot> taken, Spot cursor, Wanted wanted) {
        boolean anywhere = wanted.across.line() == 0 && wanted.down.line() == 0;
        int row = wanted.down.line() == 0 ? cursor.row : wanted.row.start();
        Spot spot = new Spot(row, anywhere ? cursor.column : 0);
        int columns = Math.max(wanted.columns, wanted.column.end());
        boolean stuck = false;
        while (!stuck && !(wanted.allows(spot) && open(taken, spot, wanted))) {
            boolean past = spot.column + 1 >= columns;
            stuck = past && wanted.down.line() != 0;
            spot = past ? new Spot(spot.row + 1, 0) : new Spot(spot.row, spot.column + 1);
        }
        return stuck ? new Spot(row, columns) : spot;
    }

    private static boolean open(Set<Spot> taken, Spot spot, Wanted wanted) {
        for (int row = 0; row < wanted.row.count(); row++) {
            for (int column = 0; column < wanted.column.count(); column++) {
                if (taken.contains(new Spot(spot.row + row, spot.column + column))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void take(Set<Spot> taken, Cells.Cell cell) {
        for (int row = cell.down().start(); row < cell.down().end(); row++) {
            for (int column = cell.across().start(); column < cell.across().end(); column++) {
                taken.add(new Spot(row, column));
            }
        }
    }

    private Fragment fitted(Element element, Size space) {
        Style own = layout.style(element);
        Edges margin = own.margin(space.width());
        Keyword alignment = alignment(own, Property.ALIGN_SELF, Property.ALIGN_ITEMS);
        boolean fills =
                !layout.solid(element)
                        && Layout.stretches(own, own.length(Property.HEIGHT), alignment);
        double tall = Layout.tallness(own, space, space.height() - margin.vertical());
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
        double automatic = fills ? free : layout.widths().fit(element, space.width());
        double wide = own.length(Property.WIDTH).within(space.width(), automatic);
        Size fixed = new Size(Layout.wideness(own, space.width(), wide), height);
        return layout.lay(new Layout.Request(element, space, fixed));
    }
}
