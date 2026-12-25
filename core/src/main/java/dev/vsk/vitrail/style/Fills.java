package dev.vsk.vitrail.style;

import dev.vsk.vitrail.source.Cursor;
import dev.vsk.vitrail.source.SyntaxException;

final class Fills {
    private static final double DOWNWARD = 180;
    private static final double RIGHTWARD = 90;

    private Fills() {}

    static Value read(Cursor cursor) throws SyntaxException {
        if (cursor.take("none")) {
            return Colour.CLEAR;
        }
        if (cursor.take("url(")) {
            return new Picture(cursor.takeUntil(")").strip());
        }
        return cursor.take("linear-gradient(") ? gradient(cursor) : Colours.read(cursor);
    }

    static Shadow shadow(Cursor cursor, Scale scale) throws SyntaxException {
        if (cursor.take("none")) {
            return Shadow.NONE;
        }
        double right = distance(cursor, scale);
        double down = distance(cursor, scale);
        double blur = distance(cursor, scale);
        return new Shadow(right, down, blur, Colours.read(cursor));
    }

    private static double distance(Cursor cursor, Scale scale) throws SyntaxException {
        double distance = Lengths.read(cursor, scale).within(0, 0);
        cursor.skipBlanks();
        return distance;
    }

    private static Gradient gradient(Cursor cursor) throws SyntaxException {
        double degrees = angle(cursor);
        cursor.skipBlanks();
        Colour from = Colours.read(cursor);
        cursor.skipBlanks();
        cursor.expect(",");
        cursor.skipBlanks();
        Colour to = Colours.read(cursor);
        cursor.skipBlanks();
        cursor.expect(")");
        return new Gradient(degrees, from, to);
    }

    private static double angle(Cursor cursor) throws SyntaxException {
        double degrees = DOWNWARD;
        if (cursor.take("to right")) {
            degrees = RIGHTWARD;
        } else if (cursor.sees(letter -> Character.isDigit(letter) || letter == '-')) {
            degrees = Lengths.number(cursor);
            cursor.expect("deg");
        } else if (!cursor.take("to bottom")) {
            return degrees;
        }
        cursor.expect(",");
        return degrees;
    }
}
