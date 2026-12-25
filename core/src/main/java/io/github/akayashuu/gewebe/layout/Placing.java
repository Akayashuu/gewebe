package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.style.Areas;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Placement;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Tracks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

final class Placing {
    private static final int FREE = -1;

    private record Range(int start, int count) {
        boolean free() {
            return start == FREE;
        }

        int end() {
            return Math.max(0, start) + count;
        }

        Range at(int place) {
            return new Range(place, count);
        }
    }

    private record Wanted(Element element, Range along, Range over) {}

    private record Spot(int over, int along) {}

    private final class Lines {
        private final Map<String, Integer> names;
        private final Areas areas;
        private final int tracks;

        Lines(Axis axis, int written) {
            Areas parts = style.as(Areas.class, Property.GRID_TEMPLATE_AREAS);
            Property template =
                    axis.property(Property.GRID_TEMPLATE_COLUMNS, Property.GRID_TEMPLATE_ROWS);
            this.names = style.as(Tracks.class, template).names();
            this.areas = axis == Axis.DOWN ? parts : parts.turned();
            this.tracks = Math.max(written, areas.rows().size());
        }

        Range range(Style own, Property from, Property to) {
            Placement first = own.as(Placement.class, from);
            Placement last = own.as(Placement.class, to);
            int start = line(first, Edge.START);
            int end = line(last, Edge.END);
            if (start > 0 && end > 0) {
                int near = Math.min(start, end);
                return new Range(near - 1, Math.max(1, Math.abs(end - start)));
            }
            int count = Math.max(1, Math.max(first.span(), last.span()));
            if (end > 0) {
                return new Range(Math.max(0, end - 1 - count), count);
            }
            return new Range(start > 0 ? start - 1 : FREE, count);
        }

        private int line(Placement written, Edge edge) {
            if (written.line() < 0) {
                return Math.max(1, tracks + 2 + written.line());
            }
            return written.name().isEmpty() ? written.line() : named(written.name(), edge);
        }

        private int named(String name, Edge edge) {
            OptionalInt found = edge == Edge.START ? areas.firstRow(name) : areas.lastRow(name);
            if (found.isPresent()) {
                return found.orElseThrow() + (edge == Edge.START ? 1 : 2);
            }
            return names.getOrDefault(name, 0);
        }
    }

    private enum Edge {
        START,
        END
    }

    private final Layout layout;
    private final Style style;
    private final Lines columns;
    private final Lines rows;
    private final boolean upright;
    private final boolean dense;
    private final Set<Spot> taken = new HashSet<>();
    private final List<Cells.Cell> cells = new ArrayList<>();
    private int width;
    private Spot cursor = new Spot(0, 0);

    Placing(Layout layout, Style style, int columns, int rows) {
        this.layout = layout;
        this.style = style;
        this.columns = new Lines(Axis.ACROSS, columns);
        this.rows = new Lines(Axis.DOWN, rows);
        Keyword flow = style.keyword(Property.GRID_AUTO_FLOW);
        this.upright = flow == Keyword.COLUMN || flow == Keyword.COLUMN_DENSE;
        this.dense = flow == Keyword.ROW_DENSE || flow == Keyword.COLUMN_DENSE;
    }

    List<Cells.Cell> placed(List<Element> items) {
        List<Wanted> wanted = items.stream().map(this::wanted).toList();
        width = Math.max(1, (upright ? rows : columns).tracks);
        for (Wanted one : wanted) {
            width = Math.max(width, one.along.end());
        }
        Cells.Cell[] found = new Cells.Cell[items.size()];
        for (Pass pass : Pass.values()) {
            for (int at = 0; at < found.length; at++) {
                Wanted one = wanted.get(at);
                if (Pass.of(one) == pass) {
                    found[at] = put(one, spot(one, pass));
                }
            }
        }
        cells.addAll(List.of(found));
        return cells;
    }

    private enum Pass {
        SETTLED,
        HELD,
        LOOSE;

        static Pass of(Wanted one) {
            if (one.over.free()) {
                return LOOSE;
            }
            return one.along.free() ? HELD : SETTLED;
        }
    }

    private Wanted wanted(Element item) {
        Style own = layout.style(item);
        Range across = columns.range(own, Property.GRID_COLUMN_START, Property.GRID_COLUMN_END);
        Range down = rows.range(own, Property.GRID_ROW_START, Property.GRID_ROW_END);
        return upright ? new Wanted(item, down, across) : new Wanted(item, across, down);
    }

    private Spot spot(Wanted one, Pass pass) {
        return switch (pass) {
            case SETTLED -> new Spot(one.over.start, one.along.start);
            case HELD -> held(one);
            case LOOSE -> loose(one);
        };
    }

    private Spot held(Wanted one) {
        Spot spot = new Spot(one.over.start, 0);
        while (!open(one, spot)) {
            spot = new Spot(spot.over, spot.along + 1);
        }
        width = Math.max(width, spot.along + one.along.count);
        return spot;
    }

    private Spot loose(Wanted one) {
        Spot from = dense ? new Spot(0, 0) : cursor;
        Spot spot = one.along.free() ? from : from(one.along.start, from);
        while (!open(one, spot)) {
            boolean past = !one.along.free() || spot.along + 1 >= width;
            int along = one.along.free() ? 0 : one.along.start;
            spot = past ? new Spot(spot.over + 1, along) : new Spot(spot.over, spot.along + 1);
        }
        cursor = spot;
        return spot;
    }

    private static Spot from(int along, Spot from) {
        return new Spot(along < from.along ? from.over + 1 : from.over, along);
    }

    private boolean open(Wanted one, Spot spot) {
        boolean fits = spot.along + one.along.count <= width || !one.over.free();
        for (int over = 0; fits && over < one.over.count; over++) {
            for (int along = 0; along < one.along.count; along++) {
                fits &= !taken.contains(new Spot(spot.over + over, spot.along + along));
            }
        }
        return fits;
    }

    private Cells.Cell put(Wanted one, Spot spot) {
        for (int over = 0; over < one.over.count; over++) {
            for (int along = 0; along < one.along.count; along++) {
                taken.add(new Spot(spot.over + over, spot.along + along));
            }
        }
        Cells.Span main = span(one.along.at(spot.along));
        Cells.Span cross = span(one.over.at(spot.over));
        return new Cells.Cell(one.element, upright ? cross : main, upright ? main : cross);
    }

    private static Cells.Span span(Range range) {
        return new Cells.Span(range.start, range.count);
    }
}
