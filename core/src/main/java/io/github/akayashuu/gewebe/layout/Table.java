package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

final class Table {
    private static final Pattern COUNT = Pattern.compile("[1-9]\\d?");

    private final Layout layout;
    private final Size inner;
    private final boolean shared;
    private final double gap;
    private final double rowGap;
    private final Content content = new Content();

    Table(Layout layout, Style style, Size inner) {
        this.layout = layout;
        this.inner = inner;
        this.shared = Collapse.wanted(style);
        this.gap = shared ? 0 : style.length(Property.COLUMN_GAP).within(0, 0);
        this.rowGap = shared ? 0 : style.length(Property.ROW_GAP).within(0, 0);
    }

    Content lay(Element table) {
        List<Element> rows = rows(table);
        List<Cells.Cell> cells = dressed(table, rows);
        double top = captions(table);
        Cells.Sizes widths =
                columns(cells)
                        .sizes(
                                inner.width(),
                                Grid.needs(layout, Widths.Fit.WIDE),
                                Cells.Rest.STRETCH);
        Cells.Needs tall = Cells.Needs.same(cell -> height(cell, widths));
        Cells.Sizes heights =
                new Cells(Cells.automatic(rows.size()), cells, Axis.DOWN, rowGap)
                        .sizes(inner.height() - top, tall, Cells.Rest.STRETCH);
        Map<Element, List<Fragment>> groups = new LinkedHashMap<>();
        Laid laid = new Laid(byRow(cells, rows.size()), widths, heights);
        for (int at = 0; at < rows.size(); at++) {
            Box box =
                    new Box(
                            0,
                            top + heights.before(at),
                            widths.total(),
                            heights.of(new Cells.Span(at, 1)));
            Fragment row = row(rows.get(at), at, box, laid);
            Element parent = rows.get(at).parent().orElse(table);
            groups.computeIfAbsent(parent, one -> new ArrayList<>()).add(row);
        }
        boolean covers = cells.stream().anyMatch(cell -> cell.down().count() > 1);
        groups.forEach((parent, inside) -> put(table, parent, covers ? inside.reversed() : inside));
        content.grow(top + heights.total());
        return content;
    }

    double width(Element table, Widths.Fit fit) {
        return columns(dressed(table, rows(table)))
                .sizes(Double.NaN, Grid.needs(layout, fit), Cells.Rest.LEAVE)
                .total();
    }

    private record Laid(List<List<Cells.Cell>> rows, Cells.Sizes widths, Cells.Sizes heights) {}

    private Cells columns(List<Cells.Cell> cells) {
        int count = Cells.reach(cells, Axis.ACROSS);
        return new Cells(Cells.automatic(count), cells, Axis.ACROSS, gap);
    }

    private void put(Element table, Element parent, List<Fragment> rows) {
        if (parent == table) {
            rows.forEach(content::add);
            return;
        }
        Box around = rows.stream().map(Fragment::box).reduce(Box::around).orElseThrow();
        List<Fragment> inside =
                rows.stream().map(row -> row.shifted(-around.x(), -around.y())).toList();
        content.add(fragment(parent, around, inside));
    }

    private Fragment fragment(Element element, Box box, List<Fragment> children) {
        return new Fragment(
                element,
                layout.style(element),
                box,
                new Fragment.Inside(children, List.of(), List.of(), box.size()));
    }

    private Fragment row(Element element, int rank, Box box, Laid laid) {
        List<Fragment> inside = new ArrayList<>();
        for (Cells.Cell cell : laid.rows.get(rank)) {
            double tall = laid.heights.of(cell.down());
            Fragment one = lay(cell, laid.widths);
            double free = tall - one.box().height();
            Keyword wanted = one.style().keyword(Property.VERTICAL_ALIGN);
            double down = wanted == Keyword.MIDDLE ? free / 2 : wanted == Keyword.BOTTOM ? free : 0;
            double x = laid.widths.before(cell.across().start());
            inside.add(one.stretched(tall, down).shifted(x, 0));
        }
        return fragment(element, box, inside);
    }

    private static List<List<Cells.Cell>> byRow(List<Cells.Cell> cells, int count) {
        List<List<Cells.Cell>> rows = new ArrayList<>(count);
        for (int row = 0; row < count; row++) {
            rows.add(new ArrayList<>());
        }
        for (Cells.Cell cell : cells) {
            rows.get(cell.down().start()).add(cell);
        }
        return Collections.unmodifiableList(rows);
    }

    private Fragment lay(Cells.Cell cell, Cells.Sizes widths) {
        Size space = new Size(widths.of(cell.across()), Double.NaN);
        return layout.lay(new Layout.Request(cell.element(), space, space));
    }

    private double height(Cells.Cell cell, Cells.Sizes widths) {
        return lay(cell, widths).box().height();
    }

    private double captions(Element table) {
        double down = 0;
        for (Element child : layout.items(table)) {
            if (!is(child, Keyword.TABLE_ROW) && !is(child, Keyword.TABLE_ROW_GROUP)) {
                Fragment laid = layout.lay(new Layout.Request(child, inner, Size.FREE));
                content.add(laid.shifted(0, down));
                down += laid.box().height();
            }
        }
        return down;
    }

    private List<Element> rows(Element table) {
        List<Element> rows = new ArrayList<>();
        for (Element child : layout.items(table)) {
            if (is(child, Keyword.TABLE_ROW)) {
                rows.add(child);
            } else if (is(child, Keyword.TABLE_ROW_GROUP)) {
                layout.items(child).stream()
                        .filter(row -> is(row, Keyword.TABLE_ROW))
                        .forEach(rows::add);
            }
        }
        return rows;
    }

    private boolean is(Element element, Keyword display) {
        return layout.style(element).keyword(Property.DISPLAY) == display;
    }

    private List<Cells.Cell> dressed(Element table, List<Element> rows) {
        Known here = layout.known(table);
        List<Cells.Cell> cells = here.cells();
        if (cells == null) {
            cells = cells(rows);
            here.cells(cells);
            if (shared) {
                new Collapse(layout, table, rows, Cells.reach(cells, Axis.ACROSS)).dress(cells);
            }
        }
        return cells;
    }

    private List<Cells.Cell> cells(List<Element> rows) {
        List<Cells.Cell> cells = new ArrayList<>();
        Map<Integer, Integer> taken = new HashMap<>();
        for (int row = 0; row < rows.size(); row++) {
            int column = 0;
            for (Element element : layout.items(rows.get(row))) {
                while (!taken.isEmpty() && taken.getOrDefault(column, 0) > row) {
                    column++;
                }
                Cells.Span across = new Cells.Span(column, count(element, "colspan"));
                int down = Math.min(rows.size() - row, count(element, "rowspan"));
                cells.add(new Cells.Cell(element, across, new Cells.Span(row, down)));
                for (int at = column; down > 1 && at < across.end(); at++) {
                    taken.merge(at, row + down, Math::max);
                }
                column = across.end();
            }
        }
        return cells;
    }

    private static int count(Element element, String name) {
        return element.attribute(name)
                .filter(written -> COUNT.matcher(written).matches())
                .map(Integer::parseInt)
                .orElse(1);
    }
}
