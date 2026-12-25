package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import java.util.List;

final class Columns {
    private final Layout layout;
    private final List<Cells.Cell> cells;
    private final double gap;
    private final int count;
    private final boolean fixed;
    private final boolean[] firm;

    Columns(Layout layout, Style style, List<Cells.Cell> cells, double gap) {
        this.layout = layout;
        this.gap = gap;
        this.count = Cells.reach(cells, Axis.ACROSS);
        this.firm = new boolean[count];
        this.fixed =
                style.keyword(Property.TABLE_LAYOUT) == Keyword.FIXED
                        && !style.length(Property.WIDTH).automatic();
        this.cells =
                fixed ? cells.stream().filter(cell -> cell.down().start() == 0).toList() : cells;
    }

    double width(Widths.Fit fit) {
        return grid().sizes(Double.NaN, Grid.needs(layout, fit), Cells.Rest.LEAVE).total();
    }

    Cells.Sizes sizes(double space) {
        for (Cells.Cell cell : cells) {
            boolean written = !length(cell).automatic();
            firm[cell.across().start()] |= written && cell.across().count() == 1;
        }
        double room = space - gap * Math.max(0, count - 1);
        Cells.Needs needs =
                fixed
                        ? Cells.Needs.same(cell -> written(cell, room, 0))
                        : new Cells.Needs(
                                cell -> layout.widths().least(cell.element()),
                                cell -> written(cell, room, wide(cell)));
        return grid().sizes(space, needs, Cells.Rest.LEAVE).shared(space, firm);
    }

    private Cells grid() {
        return new Cells(Cells.automatic(count), cells, Axis.ACROSS, gap);
    }

    private double wide(Cells.Cell cell) {
        return layout.widths().outer(cell.element(), Widths.Fit.WIDE);
    }

    private double written(Cells.Cell cell, double room, double otherwise) {
        Style style = layout.style(cell.element());
        Length length = length(cell);
        if (length.automatic()) {
            return otherwise;
        }
        return length.relative()
                ? Math.max(length.within(room, 0), otherwise > 0 ? least(cell) : 0)
                : Math.max(Extents.wide(style, room), otherwise > 0 ? least(cell) : 0);
    }

    private double least(Cells.Cell cell) {
        return layout.widths().least(cell.element());
    }

    private Length length(Cells.Cell cell) {
        return layout.style(cell.element()).length(Property.WIDTH);
    }
}
