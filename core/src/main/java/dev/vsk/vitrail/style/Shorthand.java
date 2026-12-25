package dev.vsk.vitrail.style;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

final class Shorthand {
    private static final List<Property> MARGIN =
            List.of(
                    Property.MARGIN_TOP,
                    Property.MARGIN_RIGHT,
                    Property.MARGIN_BOTTOM,
                    Property.MARGIN_LEFT);
    private static final List<Property> PADDING =
            List.of(
                    Property.PADDING_TOP,
                    Property.PADDING_RIGHT,
                    Property.PADDING_BOTTOM,
                    Property.PADDING_LEFT);
    private static final List<Property> INSET =
            List.of(Property.TOP, Property.RIGHT, Property.BOTTOM, Property.LEFT);

    private Shorthand() {}

    static Map<Property, String> expand(String name, String written) {
        List<String> parts = parts(written);
        return switch (name) {
            case "margin" -> sides(MARGIN, parts);
            case "padding" -> sides(PADDING, parts);
            case "inset" -> sides(INSET, parts);
            case "gap" ->
                    Map.of(
                            Property.ROW_GAP, parts.getFirst(),
                            Property.COLUMN_GAP, parts.getLast());
            case "border" -> border(parts);
            case "flex" -> flex(parts);
            case "transition" -> Map.of(Property.TRANSITION, duration(parts));
            case "background-color", "background-image" -> Map.of(Property.BACKGROUND, written);
            default -> Map.of();
        };
    }

    private static List<String> parts(String written) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int at = 0; at < written.length(); at++) {
            char letter = written.charAt(at);
            depth += letter == '(' ? 1 : letter == ')' ? -1 : 0;
            if (depth == 0 && Character.isWhitespace(letter)) {
                parts.add(written.substring(start, at));
                start = at + 1;
            }
        }
        parts.add(written.substring(start));
        parts.removeIf(String::isBlank);
        return parts;
    }

    private static Map<Property, String> sides(List<Property> all, List<String> parts) {
        Map<Property, String> sides = new EnumMap<>(Property.class);
        for (int side = 0; side < all.size(); side++) {
            int part = side < parts.size() ? side : side % 2 < parts.size() ? side % 2 : 0;
            sides.put(all.get(side), parts.get(part));
        }
        return sides;
    }

    private static Map<Property, String> border(List<String> parts) {
        if (parts.equals(List.of("none"))) {
            return Map.of(Property.BORDER_WIDTH, "0");
        }
        return Map.of(
                Property.BORDER_WIDTH, parts.getFirst(),
                Property.BORDER_COLOR, parts.getLast());
    }

    private static Map<Property, String> flex(List<String> parts) {
        String grow = parts.getFirst().equals("none") ? "0" : parts.getFirst();
        String shrink = parts.getFirst().equals("none") ? "0" : "1";
        String basis = parts.getFirst().equals("none") ? "auto" : "0";
        return Map.of(
                Property.FLEX_GROW, grow,
                Property.FLEX_SHRINK, parts.size() > 1 ? parts.get(1) : shrink,
                Property.FLEX_BASIS, parts.size() > 2 ? parts.get(2) : basis);
    }

    private static String duration(List<String> parts) {
        return parts.stream()
                .filter(part -> Character.isDigit(part.charAt(0)) || part.startsWith("."))
                .findFirst()
                .orElse(parts.getFirst());
    }
}
