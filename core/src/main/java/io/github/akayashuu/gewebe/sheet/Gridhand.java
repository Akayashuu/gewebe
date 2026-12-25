package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.style.Property;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

final class Gridhand {
    private static final String AUTO = "auto";
    private static final String NONE = "none";
    private static final String QUOTES = "\"'";
    private static final List<Property> LINES =
            List.of(
                    Property.GRID_ROW_START,
                    Property.GRID_COLUMN_START,
                    Property.GRID_ROW_END,
                    Property.GRID_COLUMN_END);

    private Gridhand() {}

    static Map<Property, String> expand(String name, String written, List<String> parts) {
        return switch (name) {
            case "grid-column" ->
                    between(Property.GRID_COLUMN_START, Property.GRID_COLUMN_END, written);
            case "grid-row" -> between(Property.GRID_ROW_START, Property.GRID_ROW_END, written);
            case "grid-area" -> area(written);
            case "grid-auto-flow" -> Map.of(Property.GRID_AUTO_FLOW, flow(parts));
            case "grid-template", "grid" -> template(written);
            default ->
                    Property.named(name)
                            .map(property -> Map.of(property, written))
                            .orElse(Map.of());
        };
    }

    private static Map<Property, String> between(Property start, Property end, String written) {
        List<String> lines = split(written);
        String first = lines.getFirst();
        return Map.of(start, first, end, lines.size() > 1 ? lines.get(1) : same(first));
    }

    private static Map<Property, String> area(String written) {
        List<String> lines = new ArrayList<>(split(written));
        while (lines.size() < LINES.size()) {
            lines.add(same(lines.get(lines.size() < 2 ? 0 : lines.size() - 2)));
        }
        Map<Property, String> area = new EnumMap<>(Property.class);
        for (Property line : LINES) {
            area.put(line, lines.get(LINES.indexOf(line)));
        }
        return area;
    }

    private static String same(String line) {
        boolean named = !line.contains(" ") && Character.isLetter(line.charAt(0));
        return named ? line : AUTO;
    }

    private static String flow(List<String> parts) {
        String way = parts.contains("column") ? "column" : "row";
        return parts.contains("dense") ? way + "-dense" : way;
    }

    private static Map<Property, String> template(String written) {
        List<String> sides = split(written);
        List<String> areas = new ArrayList<>();
        List<String> rows = new ArrayList<>();
        for (String part : Shorthand.parts(sides.getFirst())) {
            boolean names = QUOTES.indexOf(part.charAt(0)) >= 0;
            if (names) {
                areas.add(part);
                rows.add(AUTO);
            } else if (areas.isEmpty()) {
                rows.add(part);
            } else {
                rows.set(rows.size() - 1, part);
            }
        }
        return Map.of(
                Property.GRID_TEMPLATE_AREAS, areas.isEmpty() ? NONE : String.join(" ", areas),
                Property.GRID_TEMPLATE_ROWS, String.join(" ", rows),
                Property.GRID_TEMPLATE_COLUMNS, sides.size() > 1 ? sides.get(1) : NONE);
    }

    private static List<String> split(String written) {
        List<String> parts = new ArrayList<>();
        Cursor cursor = Cursor.over(written);
        do {
            parts.add(cursor.takeOutside("/").strip());
        } while (cursor.take("/"));
        return parts;
    }
}
