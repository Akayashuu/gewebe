package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Value;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

final class Collapse {
    private static final Set<Keyword> AROUND =
            EnumSet.of(Keyword.TABLE, Keyword.TABLE_ROW_GROUP, Keyword.TABLE_ROW);

    private static final List<Keyword> HEAVY =
            List.of(
                    Keyword.INSET,
                    Keyword.GROOVE,
                    Keyword.OUTSET,
                    Keyword.RIDGE,
                    Keyword.DOTTED,
                    Keyword.DASHED,
                    Keyword.SOLID,
                    Keyword.DOUBLE);

    private enum Side {
        TOP(Property.BORDER_TOP_WIDTH, Property.BORDER_TOP_STYLE, Property.BORDER_TOP_COLOR),
        RIGHT(
                Property.BORDER_RIGHT_WIDTH,
                Property.BORDER_RIGHT_STYLE,
                Property.BORDER_RIGHT_COLOR),
        BOTTOM(
                Property.BORDER_BOTTOM_WIDTH,
                Property.BORDER_BOTTOM_STYLE,
                Property.BORDER_BOTTOM_COLOR),
        LEFT(Property.BORDER_LEFT_WIDTH, Property.BORDER_LEFT_STYLE, Property.BORDER_LEFT_COLOR);

        private final Property width;
        private final Property line;
        private final Property colour;

        Side(Property width, Property line, Property colour) {
            this.width = width;
            this.line = line;
            this.colour = colour;
        }

        Edge of(Style style) {
            Edges border = style.border();
            double wide =
                    switch (this) {
                        case TOP -> border.top();
                        case RIGHT -> border.right();
                        case BOTTOM -> border.bottom();
                        case LEFT -> border.left();
                    };
            return new Edge(wide, style.keyword(line), style.colour(colour));
        }

        void put(Edge edge, Map<Property, Value> changes) {
            changes.put(width, Length.pixels(edge.width));
            changes.put(line, edge.line);
            changes.put(colour, edge.colour);
        }
    }

    private record Edge(double width, Keyword line, Colour colour) {
        private static final Edge NONE = new Edge(0, Keyword.NONE, Colour.CLEAR);

        Edge or(Edge other) {
            boolean heavier =
                    other.width == width && HEAVY.indexOf(other.line) > HEAVY.indexOf(line);
            return other.width > width || heavier ? other : this;
        }
    }

    private record Faces(Edge top, Edge right, Edge bottom, Edge left) {
        private static final Faces NONE = new Faces(Edge.NONE, Edge.NONE, Edge.NONE, Edge.NONE);

        static Faces of(Style style) {
            return new Faces(
                    Side.TOP.of(style),
                    Side.RIGHT.of(style),
                    Side.BOTTOM.of(style),
                    Side.LEFT.of(style));
        }

        Style on(Style style) {
            Map<Property, Value> changes = new EnumMap<>(Property.class);
            Side.TOP.put(top, changes);
            Side.RIGHT.put(right, changes);
            Side.BOTTOM.put(bottom, changes);
            Side.LEFT.put(left, changes);
            return style.with(changes);
        }
    }

    private record Look(Style style, Faces faces) {}

    private final Layout layout;
    private final Element table;
    private final List<Element> rows;
    private final int columns;
    private final @Nullable Faces[][] grid;
    private final Map<Style, Faces> known = new HashMap<>();
    private final Map<Look, Style> looks = new HashMap<>();

    Collapse(Layout layout, Element table, List<Element> rows, int columns) {
        this.layout = layout;
        this.table = table;
        this.rows = rows;
        this.columns = columns;
        this.grid = new Faces[rows.size()][columns];
    }

    static boolean wanted(Style style) {
        return style.keyword(Property.BORDER_COLLAPSE) == Keyword.COLLAPSE;
    }

    static boolean gives(Style style) {
        return wanted(style)
                && AROUND.contains(style.keyword(Property.DISPLAY))
                && (style.border().horizontal() > 0 || style.border().vertical() > 0);
    }

    static Style bare(Style style) {
        return Faces.NONE.on(style);
    }

    static Style kept(Style now, Style next) {
        boolean same = now.border().equals(next.border()) || !wanted(next);
        return same ? next : Faces.of(now).on(next);
    }

    void dress(List<Cells.Cell> cells) {
        for (Cells.Cell cell : cells) {
            cover(cell);
        }
        for (Cells.Cell cell : cells) {
            Style style = layout.written(cell.element());
            Look look = new Look(style, shared(cell, faces(style)));
            layout.dress(
                    cell.element(),
                    looks.computeIfAbsent(look, wanted -> wanted.faces.on(wanted.style)));
        }
    }

    private void cover(Cells.Cell cell) {
        Faces faces = faces(cell.element());
        Cells.Span across = cell.across();
        for (int row = cell.down().start(); row < cell.down().end(); row++) {
            Arrays.fill(grid[row], across.start(), across.end(), faces);
        }
    }

    private Faces shared(Cells.Cell cell, Faces own) {
        Cells.Span down = cell.down();
        Cells.Span across = cell.across();
        Edge top = own.top;
        Edge bottom = Edge.NONE;
        for (int column = across.start(); column < across.end(); column++) {
            top = top.or(at(down.start() - 1, column).bottom);
            bottom = empty(down.end(), column) ? own.bottom : bottom;
        }
        Edge left = own.left;
        Edge right = Edge.NONE;
        for (int row = down.start(); row < down.end(); row++) {
            left = left.or(at(row, across.start() - 1).right);
            left = across.start() == 0 ? left.or(outside(row, Faces::left)) : left;
            if (empty(row, across.end())) {
                right = right.or(own.right).or(outside(row, Faces::right));
            }
        }
        return new Faces(
                top.or(line(down.start())),
                right,
                down.end() == rows.size() ? bottom.or(line(down.end())) : bottom,
                left);
    }

    private boolean empty(int row, int column) {
        return row >= rows.size() || column >= columns || grid[row][column] == null;
    }

    private Faces at(int row, int column) {
        Faces faces = row < 0 || column < 0 ? null : grid[row][column];
        return faces == null ? Faces.NONE : faces;
    }

    private Edge outside(int row, Function<Faces, Edge> side) {
        return side.apply(faces(rows.get(row)))
                .or(side.apply(faces(group(row))))
                .or(side.apply(faces(table)));
    }

    private Edge line(int row) {
        boolean first = row == 0;
        boolean last = row == rows.size();
        boolean between = first || last || group(row) != group(row - 1);
        Edge edge = Edge.NONE;
        if (!last) {
            edge = edge.or(faces(rows.get(row)).top);
            edge = between ? edge.or(faces(group(row)).top) : edge;
        }
        if (!first) {
            edge = edge.or(faces(rows.get(row - 1)).bottom);
            edge = between ? edge.or(faces(group(row - 1)).bottom) : edge;
        }
        Faces around = faces(table);
        return first || last ? edge.or(first ? around.top : around.bottom) : edge;
    }

    private Element group(int row) {
        return rows.get(row).parent().orElse(table);
    }

    private Faces faces(Element element) {
        return faces(layout.written(element));
    }

    private Faces faces(Style style) {
        return known.computeIfAbsent(style, Faces::of);
    }
}
