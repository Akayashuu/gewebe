package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.style.Property;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

final class Shorthand {
    private static final List<String> SIDES = List.of("top", "right", "bottom", "left");
    private static final List<Property> CORNERS =
            List.of(
                    Property.BORDER_TOP_LEFT_RADIUS,
                    Property.BORDER_TOP_RIGHT_RADIUS,
                    Property.BORDER_BOTTOM_RIGHT_RADIUS,
                    Property.BORDER_BOTTOM_LEFT_RADIUS);
    private static final Set<String> STYLES =
            Set.of("solid", "dashed", "dotted", "double", "groove", "ridge", "inset", "outset");
    private static final Set<String> HIDDEN = Set.of("none", "hidden");
    private static final Map<String, String> THICKNESS =
            Map.of("thin", "1px", "medium", "3px", "thick", "5px");
    private static final Map<String, String> PLACES =
            Map.of("left", "0%", "top", "0%", "center", "50%", "right", "100%", "bottom", "100%");
    private static final Set<String> REPEATS =
            Set.of("repeat", "no-repeat", "repeat-x", "repeat-y");
    private static final Set<String> DECORATIONS = Set.of("none", "underline", "line-through");
    private static final Set<String> MARKS = Set.of("none", "disc", "decimal");
    private static final String NOTHING = "0";

    private Shorthand() {}

    static Map<Property, String> expand(String name, String written) {
        List<String> parts = parts(written);
        return switch (name) {
            case "margin", "padding" -> sides(side -> property(name + "-" + side), parts);
            case "inset" -> sides(Shorthand::property, parts);
            case "margin-inline", "padding-inline", "margin-block", "padding-block" ->
                    axis(name, parts);
            case "border-width" -> widths(parts);
            case "border-color" -> sides(side -> property("border-" + side + "-color"), parts);
            case "border-radius" -> corners(parts);
            case "border", "border-top", "border-right", "border-bottom", "border-left" ->
                    border(name, parts);
            case "border-style" -> HIDDEN.contains(written) ? widths(List.of(NOTHING)) : Map.of();
            case "outline" -> outline(parts);
            default -> layouts(name, written, parts);
        };
    }

    static boolean radius(String name, Property property) {
        return name.equals("border-radius") && CORNERS.contains(property);
    }

    static List<String> parts(String written) {
        List<String> parts = new ArrayList<>();
        Cursor cursor = Cursor.over(written);
        cursor.skipBlanks();
        while (!cursor.done()) {
            parts.add(cursor.takeOutside(" \t\n\r"));
            cursor.skipBlanks();
        }
        return parts;
    }

    private static Map<Property, String> layouts(String name, String written, List<String> parts) {
        return switch (name) {
            case "gap", "grid-gap", "border-spacing" ->
                    pair(Property.ROW_GAP, Property.COLUMN_GAP, parts);
            case "overflow" -> pair(Property.OVERFLOW_X, Property.OVERFLOW_Y, parts);
            case "place-items" -> pair(Property.ALIGN_ITEMS, Property.JUSTIFY_ITEMS, parts);
            case "place-content" -> pair(Property.ALIGN_CONTENT, Property.JUSTIFY_CONTENT, parts);
            case "place-self" -> pair(Property.ALIGN_SELF, Property.JUSTIFY_SELF, parts);
            case "flex" -> flex(parts);
            case "flex-flow" -> flow(parts);
            default -> looks(name, written, parts);
        };
    }

    private static Map<Property, String> looks(String name, String written, List<String> parts) {
        return switch (name) {
            case "background" -> background(parts);
            case "background-size" ->
                    Map.of(Property.BACKGROUND_SIZE, written.startsWith("100%") ? "fill" : written);
            case "font" -> font(written, parts);
            case "transform-origin" -> origin(parts);
            case "text-decoration" -> Map.of(Property.TEXT_DECORATION, first(parts, DECORATIONS));
            case "list-style" -> Map.of(Property.LIST_STYLE_TYPE, first(parts, MARKS));
            default ->
                    Property.named(name)
                            .filter(property -> property != Property.TRANSFORM_ORIGIN_Y)
                            .map(property -> Map.of(property, written))
                            .orElse(Map.of());
        };
    }

    private static Property property(String name) {
        return Property.named(name).orElseThrow();
    }

    private static String first(List<String> parts, Set<String> known) {
        return parts.stream().filter(known::contains).findFirst().orElse(parts.getFirst());
    }

    private interface Sides {
        Property of(String side);
    }

    private static Map<Property, String> sides(Sides sides, List<String> parts) {
        return spread(SIDES.stream().map(sides::of).toList(), parts);
    }

    private static Map<Property, String> spread(List<Property> all, List<String> parts) {
        Map<Property, String> spread = new EnumMap<>(Property.class);
        for (int side = 0; side < all.size(); side++) {
            int part = side < parts.size() ? side : side % 2 < parts.size() ? side % 2 : 0;
            spread.put(all.get(side), parts.get(part));
        }
        return spread;
    }

    private static Map<Property, String> corners(List<String> parts) {
        int elliptic = parts.indexOf("/");
        return spread(CORNERS, elliptic > 0 ? parts.subList(0, elliptic) : parts);
    }

    private static Map<Property, String> axis(String name, List<String> parts) {
        String box = name.substring(0, name.indexOf('-'));
        boolean across = name.endsWith("inline");
        return pair(
                property(box + (across ? "-left" : "-top")),
                property(box + (across ? "-right" : "-bottom")),
                parts);
    }

    private static Map<Property, String> pair(Property one, Property two, List<String> parts) {
        return Map.of(
                one, parts.getFirst(), two, parts.size() > 1 ? parts.get(1) : parts.getFirst());
    }

    private static Map<Property, String> widths(List<String> parts) {
        List<String> widths =
                parts.stream().map(part -> THICKNESS.getOrDefault(part, part)).toList();
        return sides(side -> property("border-" + side + "-width"), widths);
    }

    private record Line(String width, String colour) {}

    private static Line line(List<String> parts) {
        if (parts.stream().anyMatch(HIDDEN::contains)) {
            return new Line(NOTHING, "currentcolor");
        }
        Predicate<String> thick =
                part ->
                        THICKNESS.containsKey(part)
                                || "0123456789.".indexOf(part.charAt(0)) >= 0
                                || part.startsWith("calc(");
        String width = parts.stream().filter(thick).findFirst().orElse("medium");
        String colour =
                parts.stream()
                        .filter(part -> !thick.test(part) && !STYLES.contains(part))
                        .findFirst()
                        .orElse("currentcolor");
        return new Line(THICKNESS.getOrDefault(width, width), colour);
    }

    private static Map<Property, String> border(String name, List<String> parts) {
        Line line = line(parts);
        Map<Property, String> border = new EnumMap<>(Property.class);
        for (String side : SIDES) {
            if (name.equals("border") || name.endsWith(side)) {
                border.put(property("border-" + side + "-width"), line.width);
                border.put(property("border-" + side + "-color"), line.colour);
            }
        }
        return border;
    }

    private static Map<Property, String> outline(List<String> parts) {
        Line line = line(parts);
        return Map.of(Property.OUTLINE_WIDTH, line.width, Property.OUTLINE_COLOR, line.colour);
    }

    private static Map<Property, String> flex(List<String> parts) {
        String first = parts.getFirst();
        List<String> all =
                switch (first) {
                    case "none" -> List.of(NOTHING, NOTHING, "auto");
                    case "auto" -> List.of("1", "1", "auto");
                    case "initial" -> List.of(NOTHING, "1", "auto");
                    default -> {
                        boolean sized = Character.isLetter(first.charAt(first.length() - 1));
                        boolean based = parts.size() == 1 && (sized || first.endsWith("%"));
                        yield based
                                ? List.of("1", "1", first)
                                : List.of(
                                        first,
                                        parts.size() > 1 ? parts.get(1) : "1",
                                        parts.size() > 2 ? parts.get(2) : NOTHING);
                    }
                };
        return Map.of(
                Property.FLEX_GROW, all.getFirst(),
                Property.FLEX_SHRINK, all.get(1),
                Property.FLEX_BASIS, all.getLast());
    }

    private static Map<Property, String> flow(List<String> parts) {
        Map<Property, String> flow = new EnumMap<>(Property.class);
        for (String part : parts) {
            boolean wraps = part.endsWith("wrap");
            flow.put(wraps ? Property.FLEX_WRAP : Property.FLEX_DIRECTION, part);
        }
        return flow;
    }

    private static Map<Property, String> background(List<String> parts) {
        Map<Property, String> all = new EnumMap<>(Property.class);
        all.put(Property.BACKGROUND_COLOR, "transparent");
        all.put(Property.BACKGROUND_IMAGE, "none");
        for (String part : parts) {
            if (part.startsWith("url(") || part.contains("gradient(")) {
                all.put(Property.BACKGROUND_IMAGE, part);
            } else if (part.equals("cover") || part.equals("contain")) {
                all.put(Property.BACKGROUND_SIZE, part);
            } else if (REPEATS.contains(part)) {
                all.put(Property.BACKGROUND_REPEAT, part);
            } else if (!part.equals("/") && !part.equals("none") && !PLACES.containsKey(part)) {
                all.put(Property.BACKGROUND_COLOR, part);
            }
        }
        return all;
    }

    private static Map<Property, String> font(String written, List<String> parts) {
        Map<Property, String> font = new EnumMap<>(Property.class);
        int size = 0;
        while (size < parts.size() - 1 && !sized(parts.get(size))) {
            boolean slanted = parts.get(size).equals("italic");
            font.put(slanted ? Property.FONT_STYLE : Property.FONT_WEIGHT, parts.get(size));
            size++;
        }
        String[] sizes = parts.get(size).split("/", 2);
        font.put(Property.FONT_SIZE, sizes[0]);
        if (sizes.length > 1) {
            font.put(Property.LINE_HEIGHT, sizes[1]);
        }
        String family =
                written.substring(written.indexOf(parts.get(size)) + parts.get(size).length());
        Optional.of(family.strip())
                .filter(name -> !name.isEmpty())
                .ifPresent(name -> font.put(Property.FONT_FAMILY, name));
        return font;
    }

    private static boolean sized(String part) {
        return Character.isDigit(part.charAt(0))
                && !Character.isDigit(part.charAt(part.length() - 1));
    }

    private static Map<Property, String> origin(List<String> parts) {
        List<String> places = parts.stream().map(part -> PLACES.getOrDefault(part, part)).toList();
        boolean swapped = parts.getFirst().equals("top") || parts.getFirst().equals("bottom");
        String second = places.size() > 1 ? places.get(1) : "50%";
        return Map.of(
                Property.TRANSFORM_ORIGIN, swapped ? second : places.getFirst(),
                Property.TRANSFORM_ORIGIN_Y, swapped ? places.getFirst() : second);
    }
}
