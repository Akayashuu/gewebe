package io.github.akayashuu.gewebe.style;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/** The names of the parts of a grid, row by row. */
public record Areas(List<List<String>> rows) implements Value {
    /** No part named. */
    public static final Areas NONE = new Areas(List.of());

    /** Copies the rows. */
    public Areas {
        rows = rows.stream().map(List::copyOf).toList();
    }

    /** How many columns the names cover. */
    public int columns() {
        return rows.stream().mapToInt(List::size).max().orElse(0);
    }

    /** The first row that holds the name, counted from 0. */
    public OptionalInt firstRow(String name) {
        for (int row = 0; row < rows.size(); row++) {
            if (rows.get(row).contains(name)) {
                return OptionalInt.of(row);
            }
        }
        return OptionalInt.empty();
    }

    /** The same parts, their rows read as columns. */
    public Areas turned() {
        List<List<String>> turned = new ArrayList<>();
        for (int column = 0; column < columns(); column++) {
            int at = column;
            turned.add(rows.stream().map(row -> at < row.size() ? row.get(at) : ".").toList());
        }
        return new Areas(turned);
    }

    /** The last row that holds the name, counted from 0. */
    public OptionalInt lastRow(String name) {
        for (int row = rows.size() - 1; row >= 0; row--) {
            if (rows.get(row).contains(name)) {
                return OptionalInt.of(row);
            }
        }
        return OptionalInt.empty();
    }
}
