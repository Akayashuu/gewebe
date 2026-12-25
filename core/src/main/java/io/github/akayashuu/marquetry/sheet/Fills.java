package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.style.Colour;
import io.github.akayashuu.marquetry.style.Gradient;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Picture;
import io.github.akayashuu.marquetry.style.Shadows;
import io.github.akayashuu.marquetry.style.Value;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class Fills {
    private static final double DOWNWARD = 180;
    private static final double TURN = 360;
    private static final double PERCENT = 0.01;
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

    private Fills() {}

    static Value image(Cursor cursor) throws SyntaxException {
        if (cursor.takeWord("none")) {
            return Keyword.NONE;
        }
        if (cursor.take("url(")) {
            return new Picture(bare(cursor.takeUntil(")")));
        }
        if (cursor.take("linear-gradient(")) {
            double degrees = angle(cursor);
            return new Gradient(Gradient.Shape.LINEAR, degrees, stops(cursor));
        }
        cursor.expect("radial-gradient(");
        if (cursor.sees("circle") || cursor.sees("ellipse") || cursor.sees("closest")) {
            cursor.takeUntil(",");
        }
        return new Gradient(Gradient.Shape.RADIAL, 0, stops(cursor));
    }

    static Shadows shadows(Cursor cursor, Scale scale) throws SyntaxException {
        List<Shadows.Shadow> shadows = new ArrayList<>();
        if (cursor.takeWord("none")) {
            return Shadows.NONE;
        }
        do {
            cursor.skipBlanks();
            shadows.add(shadow(cursor, scale));
            cursor.skipBlanks();
        } while (cursor.take(","));
        return new Shadows(shadows);
    }

    static String bare(String written) {
        String text = written.strip();
        boolean quoted = text.length() > 1 && "\"'".indexOf(text.charAt(0)) >= 0;
        return quoted ? text.substring(1, text.length() - 1) : text;
    }

    static double angle(Cursor cursor, String unit, double number) throws SyntaxException {
        return switch (unit) {
            case "deg", "" -> number;
            case "turn" -> number * TURN;
            case "rad" -> Math.toDegrees(number);
            default -> throw cursor.fault("unknown angle \"" + unit + "\"");
        };
    }

    private static Shadows.Shadow shadow(Cursor cursor, Scale scale) throws SyntaxException {
        List<Double> distances = new ArrayList<>();
        Colour colour = Colour.BLACK;
        while (!cursor.done() && !cursor.sees(",")) {
            if (cursor.sees(letter -> Character.isDigit(letter) || "-+.".indexOf(letter) >= 0)) {
                distances.add(Lengths.read(cursor, scale).within(0, 0));
            } else {
                colour = Colours.read(cursor);
            }
            cursor.skipBlanks();
        }
        if (distances.size() < 2) {
            throw cursor.fault("a shadow has at least 2 distances");
        }
        distances.addAll(List.of(0.0, 0.0));
        var each = distances.iterator();
        return new Shadows.Shadow(each.next(), each.next(), each.next(), each.next(), colour);
    }

    private static double angle(Cursor cursor) throws SyntaxException {
        double degrees = DOWNWARD;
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
        if (cursor.sees(letter -> Character.isDigit(letter) || "-.".indexOf(letter) >= 0)) {
            double number = Lengths.number(cursor);
            degrees = angle(cursor, cursor.takeWhile(Character::isLetter), number);
            cursor.skipBlanks();
            cursor.expect(",");
        }
        return degrees;
    }

    private static List<Gradient.Stop> stops(Cursor cursor) throws SyntaxException {
        List<Colour> colours = new ArrayList<>();
        List<Double> places = new ArrayList<>();
        do {
            cursor.skipBlanks();
            Colour colour = Colours.read(cursor);
            cursor.skipBlanks();
            colours.add(colour);
            places.add(cursor.sees(Fills::ends) ? Double.NaN : place(cursor));
            if (!cursor.sees(Fills::ends)) {
                colours.add(colour);
                places.add(place(cursor));
            }
        } while (cursor.take(","));
        cursor.expect(")");
        if (colours.size() < 2) {
            throw cursor.fault("a gradient has at least 2 colours");
        }
        return spread(colours, places);
    }

    private static boolean ends(int letter) {
        return letter == ',' || letter == ')';
    }

    private static double place(Cursor cursor) throws SyntaxException {
        double number = Lengths.number(cursor);
        if (!cursor.take("%") && number != 0) {
            throw cursor.fault("the colours of a gradient are placed with \"%\"");
        }
        cursor.skipBlanks();
        return number * PERCENT;
    }

    private static List<Gradient.Stop> spread(List<Colour> colours, List<Double> places) {
        int last = places.size() - 1;
        places.set(0, places.getFirst().isNaN() ? 0 : places.getFirst());
        places.set(last, places.getLast().isNaN() ? 1 : places.getLast());
        List<Gradient.Stop> stops = new ArrayList<>();
        double before = 0;
        for (int at = 0; at <= last; at++) {
            int next = at;
            while (places.get(next).isNaN()) {
                next++;
            }
            double place = before + (places.get(next) - before) / (next - at + 1);
            before = Math.max(before, place);
            stops.add(new Gradient.Stop(colours.get(at), before));
        }
        return stops;
    }
}
