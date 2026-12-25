package dev.vsk.vitrail.style;

import dev.vsk.vitrail.source.Cursor;
import dev.vsk.vitrail.source.SyntaxException;
import java.util.regex.Pattern;

final class Lengths {
    private static final double PERCENT = 0.01;
    private static final Pattern NUMBER = Pattern.compile("[+-]?(\\d+(\\.\\d*)?|\\.\\d+)");

    private Lengths() {}

    static Length read(Cursor cursor, Scale scale) throws SyntaxException {
        if (cursor.take("auto") || cursor.take("none")) {
            return Length.AUTO;
        }
        if (!cursor.take("calc(")) {
            return term(cursor, scale);
        }
        Length sum = sum(cursor, scale);
        cursor.expect(")");
        return sum;
    }

    static double number(Cursor cursor) throws SyntaxException {
        String written =
                cursor.takeWhile(letter -> Character.isDigit(letter) || "+-.".indexOf(letter) >= 0);
        if (!NUMBER.matcher(written).matches()) {
            throw cursor.fault("expected a number");
        }
        return Double.parseDouble(written);
    }

    private static Length sum(Cursor cursor, Scale scale) throws SyntaxException {
        cursor.skipBlanks();
        Length sum = term(cursor, scale);
        cursor.skipBlanks();
        while (cursor.sees("+") || cursor.sees("-")) {
            int sign = cursor.sees("+") ? 1 : -1;
            cursor.expect(sign > 0 ? "+" : "-");
            cursor.skipBlanks();
            Length term = term(cursor, scale);
            sum =
                    new Length(
                            sum.pixels() + sign * term.pixels(), sum.share() + sign * term.share());
            cursor.skipBlanks();
        }
        return sum;
    }

    private static Length term(Cursor cursor, Scale scale) throws SyntaxException {
        double number = number(cursor);
        if (cursor.take("%")) {
            return new Length(0, number * PERCENT);
        }
        String unit = cursor.takeWhile(Character::isLetter);
        double pixels = scale.pixelsPer(unit);
        if (Double.isNaN(pixels)) {
            throw cursor.fault("unknown unit " + unit);
        }
        return Length.pixels(number * pixels);
    }
}
