package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.style.Blend;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class Blends {
    private static final double DOWNWARD = 180;
    private static final double TURN = 360;
    private static final double SQUARE = 90;
    private static final double GRADES = 100;
    private static final Map<String, Double> SIDES =
            Map.of(
                    "top", 0.0,
                    "top right", 45.0,
                    "right", 90.0,
                    "bottom right", 135.0,
                    "bottom", 180.0,
                    "bottom left", 225.0,
                    "left", 270.0,
                    "top left", 315.0);
    private static final Map<String, Blend.Extent> EXTENTS =
            Map.of(
                    "closest-side", Blend.Extent.CLOSEST_SIDE,
                    "closest-corner", Blend.Extent.CLOSEST_CORNER,
                    "farthest-side", Blend.Extent.FARTHEST_SIDE,
                    "farthest-corner", Blend.Extent.FARTHEST_CORNER);

    private final Cursor cursor;
    private final Scale scale;

    private Blends(Cursor cursor, Scale scale) {
        this.cursor = cursor;
        this.scale = scale;
    }

    static Blend read(Cursor cursor, Scale scale) throws SyntaxException {
        Blend.Flow flow = cursor.take("repeating-") ? Blend.Flow.AGAIN : Blend.Flow.ONCE;
        Blends blends = new Blends(cursor, scale);
        if (cursor.take("linear-gradient(")) {
            double degrees = blends.angle();
            return new Blend(degrees, blends.marks(), flow, Blend.Round.NONE);
        }
        cursor.expect("radial-gradient(");
        Blend.Round round = blends.round();
        return new Blend(0, blends.marks(), flow, round);
    }

    static double degrees(Cursor cursor, String unit, double number) throws SyntaxException {
        return switch (unit) {
            case "deg", "" -> number;
            case "turn" -> number * TURN;
            case "rad" -> Math.toDegrees(number);
            case "grad" -> number * SQUARE / GRADES;
            default -> throw cursor.fault("unknown angle \"" + unit + "\"");
        };
    }

    private double angle() throws SyntaxException {
        cursor.skipBlanks();
        if (cursor.take("to ")) {
            String side = cursor.takeUntil(",").strip();
            String[] words = side.split("\\s+", 2);
            String turned = words[words.length - 1] + " " + words[0];
            Double known = SIDES.get(SIDES.containsKey(side) ? side : turned);
            if (known == null) {
                throw cursor.fault("unknown side \"" + side + "\"");
            }
            return known;
        }
        if (!numbered()) {
            return DOWNWARD;
        }
        double number = Lengths.number(cursor);
        double degrees = degrees(cursor, cursor.takeWhile(Character::isLetter), number);
        cursor.skipBlanks();
        cursor.expect(",");
        return degrees;
    }

    private boolean numbered() {
        return cursor.sees(letter -> Character.isDigit(letter) || "-+.".indexOf(letter) >= 0);
    }

    private Blend.Round round() throws SyntaxException {
        cursor.skipBlanks();
        Cursor start = cursor.mark();
        String written = cursor.takeOutside(",)");
        if (!shapes(written)) {
            cursor.back(start);
            return new Blend.Round(
                    Blend.Form.ELLIPSE, Blend.Extent.FARTHEST_CORNER, automatic(), Pair.MIDDLE);
        }
        cursor.expect(",");
        List<String> parts = Shorthand.parts(written);
        int at = parts.indexOf("at");
        return at < 0
                ? round(parts, Pair.MIDDLE)
                : round(
                        parts.subList(0, at),
                        Backdrops.place(parts.subList(at + 1, parts.size()), scale));
    }

    private Blend.Round round(List<String> parts, Pair centre) throws SyntaxException {
        Blend.Form form = null;
        Blend.Extent extent = Blend.Extent.FARTHEST_CORNER;
        List<Length> radii = new ArrayList<>();
        for (String part : parts) {
            if (part.equals("circle") || part.equals("ellipse")) {
                form = part.equals("circle") ? Blend.Form.CIRCLE : Blend.Form.ELLIPSE;
            } else if (EXTENTS.containsKey(part)) {
                extent = EXTENTS.getOrDefault(part, extent);
            } else {
                radii.add(Lengths.read(Cursor.over(part), scale));
            }
        }
        boolean circle = form == Blend.Form.CIRCLE || (form == null && radii.size() == 1);
        Pair both = radii.isEmpty() ? automatic() : new Pair(radii.getFirst(), radii.getLast());
        return new Blend.Round(
                circle ? Blend.Form.CIRCLE : Blend.Form.ELLIPSE, extent, both, centre);
    }

    private static Pair automatic() {
        return new Pair(Length.Linear.AUTO, Length.Linear.AUTO);
    }

    private static boolean shapes(String written) {
        String first = written.strip();
        return first.startsWith("circle")
                || first.startsWith("ellipse")
                || first.startsWith("closest")
                || first.startsWith("farthest")
                || first.startsWith("at ")
                || Character.isDigit(first.charAt(0));
    }

    private List<Blend.Mark> marks() throws SyntaxException {
        List<Blend.Mark> marks = new ArrayList<>();
        do {
            cursor.skipBlanks();
            Colour colour = Colours.read(cursor);
            cursor.skipBlanks();
            marks.add(new Blend.Mark(colour, ends() ? Length.Linear.AUTO : place()));
            if (!ends()) {
                marks.add(new Blend.Mark(colour, place()));
            }
        } while (cursor.take(","));
        cursor.expect(")");
        if (marks.size() < 2) {
            throw cursor.fault("a gradient has at least 2 colours");
        }
        return marks;
    }

    private boolean ends() {
        return cursor.sees(letter -> letter == ',' || letter == ')');
    }

    private Length place() throws SyntaxException {
        Length place = Lengths.read(cursor, scale);
        cursor.skipBlanks();
        return place;
    }
}
