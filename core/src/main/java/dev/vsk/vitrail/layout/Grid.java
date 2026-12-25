package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.geometry.Edges;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.style.Length;
import dev.vsk.vitrail.style.Property;
import dev.vsk.vitrail.style.Style;
import dev.vsk.vitrail.style.Track;
import dev.vsk.vitrail.style.Tracks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class Grid {
    private record Cell(Element element, int column, int span) {}

    private final Layout layout;
    private final Style style;
    private final Size inner;
    private final double gap;
    private final Content content = Content.empty();

    Grid(Layout layout, Style style, Size inner) {
        this.layout = layout;
        this.style = style;
        this.inner = inner;
        this.gap = style.length(Property.COLUMN_GAP).within(inner.width(), 0);
    }

    Content lay(Element element) {
        List<Track> tracks = tracks();
        List<List<Cell>> rows = rows(layout.flowing(element), tracks.size());
        double[] widths = widths(tracks, rows);
        double rowGap = style.length(Property.ROW_GAP).within(inner.width(), 0);
        double down = 0;
        for (List<Cell> row : rows) {
            down += row(row, widths, down) + rowGap;
        }
        return new Content(content.children(), content.pieces(), Math.max(0, down - rowGap));
    }

    private List<Track> tracks() {
        Tracks written = style.tracks();
        if (written.repeat() == Tracks.Repeat.ONCE) {
            return written.columns();
        }
        Track column = written.columns().getFirst();
        double width =
                column instanceof Track.Sized sized
                        ? sized.width().within(inner.width(), inner.width())
                        : inner.width();
        int count = (int) Math.floor((inner.width() + gap) / Math.max(1, width + gap));
        return Collections.nCopies(Math.max(1, count), column);
    }

    private List<List<Cell>> rows(List<Element> elements, int columns) {
        List<List<Cell>> rows = new ArrayList<>();
        int column = columns;
        for (Element element : elements) {
            double wanted = layout.style(element).amount(Property.GRID_COLUMN);
            int span = (int) Math.min(columns, wanted);
            if (column + span > columns) {
                rows.add(new ArrayList<>());
                column = 0;
            }
            rows.getLast().add(new Cell(element, column, span));
            column += span;
        }
        return rows;
    }

    private double[] widths(List<Track> tracks, List<List<Cell>> rows) {
        double[] widths = new double[tracks.size()];
        double left = inner.width() - gap * (tracks.size() - 1);
        double weights = 0;
        for (int at = 0; at < widths.length; at++) {
            switch (tracks.get(at)) {
                case Track.Sized sized -> widths[at] = sized(sized.width(), rows, at);
                case Track.Part part -> weights += part.weight();
            }
            left -= widths[at];
        }
        for (int at = 0; at < widths.length; at++) {
            if (tracks.get(at) instanceof Track.Part part) {
                widths[at] = Math.max(0, left) * part.weight() / weights;
            }
        }
        return widths;
    }

    private double sized(Length width, List<List<Cell>> rows, int column) {
        double widest = 0;
        for (List<Cell> row : rows) {
            for (Cell cell : row) {
                if (cell.column == column && cell.span == 1) {
                    widest = Math.max(widest, natural(cell.element));
                }
            }
        }
        return width.within(inner.width(), widest);
    }

    private double natural(Element element) {
        double margin = layout.style(element).margin(inner.width()).horizontal();
        return layout.widths().of(element, Widths.Fit.WIDE) + margin;
    }

    private double row(List<Cell> row, double[] widths, double down) {
        double tallest = 0;
        for (Cell cell : row) {
            Fragment laid = lay(cell, widths, Double.NaN);
            double margin = laid.style().margin(inner.width()).vertical();
            tallest = Math.max(tallest, laid.box().height() + margin);
        }
        for (Cell cell : row) {
            Edges margin = layout.style(cell.element).margin(inner.width());
            boolean free = layout.style(cell.element).length(Property.HEIGHT).automatic();
            double height = free ? tallest - margin.vertical() : Double.NaN;
            double x = width(widths, 0, cell.column) + (cell.column > 0 ? gap : 0);
            Fragment placed =
                    lay(cell, widths, height).shifted(x + margin.left(), down + margin.top());
            content.children().add(Nudge.applied(placed, inner));
        }
        return tallest;
    }

    private Fragment lay(Cell cell, double[] widths, double height) {
        Style own = layout.style(cell.element);
        double space = width(widths, cell.column, cell.span);
        double free = space - own.margin(inner.width()).horizontal();
        double wide = own.length(Property.WIDTH).within(space, free);
        Size fixed = new Size(Layout.wideness(own, space, wide), height);
        Size around = new Size(space, Double.NaN);
        return layout.lay(new Layout.Request(cell.element, around, fixed));
    }

    private double width(double[] widths, int first, int count) {
        double sum = gap * Math.max(0, count - 1);
        for (int at = first; at < first + count; at++) {
            sum += widths[at];
        }
        return sum;
    }
}
