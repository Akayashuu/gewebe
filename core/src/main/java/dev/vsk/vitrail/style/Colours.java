package dev.vsk.vitrail.style;

import dev.vsk.vitrail.source.Cursor;
import dev.vsk.vitrail.source.SyntaxException;
import java.util.Map;

final class Colours {
    private static final int HEXADECIMAL = 16;
    private static final int SHORT = 3;
    private static final int SHORT_CLEAR = 4;
    private static final int LONG = 6;
    private static final int LONG_CLEAR = 8;
    private static final int OPAQUE = 255;
    private static final String FULL = "ff";
    private static final Map<String, String> NAMES =
            Map.of(
                    "white", "ffffff",
                    "black", "000000",
                    "red", "ff0000",
                    "green", "008000",
                    "blue", "0000ff",
                    "yellow", "ffff00",
                    "orange", "ffa500",
                    "gray", "808080",
                    "transparent", "00000000");

    private Colours() {}

    static Colour read(Cursor cursor) throws SyntaxException {
        if (cursor.take("#")) {
            return hexadecimal(cursor, cursor.name());
        }
        String name = cursor.name();
        if (name.equals("rgb") || name.equals("rgba")) {
            return parts(cursor);
        }
        String known = NAMES.get(name);
        if (known == null) {
            throw cursor.fault("unknown colour " + name);
        }
        return hexadecimal(cursor, known);
    }

    private static Colour hexadecimal(Cursor cursor, String digits) throws SyntaxException {
        if (!digits.matches("[0-9a-fA-F]+")) {
            throw cursor.fault("a colour holds only hexadecimal digits");
        }
        String full =
                switch (digits.length()) {
                    case SHORT -> doubled(digits) + FULL;
                    case SHORT_CLEAR -> doubled(digits);
                    case LONG -> digits + FULL;
                    case LONG_CLEAR -> digits;
                    default -> throw cursor.fault("a colour has 3, 4, 6 or 8 digits");
                };
        int packed = Integer.parseUnsignedInt(full.substring(0, LONG), HEXADECIMAL);
        int alpha = Integer.parseUnsignedInt(full.substring(LONG), HEXADECIMAL);
        Colour opaque = Colour.unpacked(packed);
        return new Colour(opaque.red(), opaque.green(), opaque.blue(), alpha);
    }

    private static String doubled(String digits) {
        StringBuilder doubled = new StringBuilder();
        for (int at = 0; at < digits.length(); at++) {
            doubled.append(digits.charAt(at)).append(digits.charAt(at));
        }
        return doubled.toString();
    }

    private static Colour parts(Cursor cursor) throws SyntaxException {
        cursor.expect("(");
        int red = part(cursor, 1);
        int green = part(cursor, 1);
        int blue = part(cursor, 1);
        int alpha = cursor.sees(")") ? OPAQUE : part(cursor, OPAQUE);
        cursor.expect(")");
        return new Colour(red, green, blue, alpha);
    }

    private static int part(Cursor cursor, double unit) throws SyntaxException {
        cursor.skipBlanks();
        double number = Lengths.number(cursor);
        cursor.skipBlanks();
        cursor.take(",");
        cursor.skipBlanks();
        return (int) Math.round(Math.clamp(number * unit, 0, OPAQUE));
    }
}
