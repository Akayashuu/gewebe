package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.style.Colour;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

final class Colours {
    private static final int HEXADECIMAL = 16;
    private static final int SHORT = 3;
    private static final int SHORT_CLEAR = 4;
    private static final int LONG = 6;
    private static final int LONG_CLEAR = 8;
    private static final int OPAQUE = 255;
    private static final double CIRCLE = 360;
    private static final double SIXTH = 60;
    private static final int SLICES = 6;
    private static final double PERCENT = 0.01;
    private static final String FULL = "ff";
    private static final Pattern DIGITS = Pattern.compile("[0-9a-fA-F]+");

    private record Channel(double number, Unit unit) {
        enum Unit {
            PLAIN,
            PERCENT
        }

        double of(double whole) {
            return unit == Unit.PERCENT ? number * PERCENT * whole : number;
        }
    }

    private Colours() {}

    static Colour read(Cursor cursor) throws SyntaxException {
        if (cursor.take("#")) {
            return hexadecimal(cursor, cursor.name());
        }
        String name = cursor.name().toLowerCase(Locale.ROOT);
        return switch (name) {
            case "rgb", "rgba" -> rgb(channels(cursor));
            case "hsl", "hsla" -> hsl(channels(cursor));
            default ->
                    hexadecimal(
                            cursor,
                            ColourNames.digits(name)
                                    .orElseThrow(
                                            () -> cursor.fault("unknown colour \"" + name + "\"")));
        };
    }

    private static Colour hexadecimal(Cursor cursor, String digits) throws SyntaxException {
        if (!DIGITS.matcher(digits).matches()) {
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

    private static List<Channel> channels(Cursor cursor) throws SyntaxException {
        cursor.expect("(");
        List<Channel> channels = new ArrayList<>();
        cursor.skipBlanks();
        while (!cursor.sees(")")) {
            double number = Lengths.number(cursor);
            boolean percent = cursor.take("%");
            cursor.take("deg");
            channels.add(new Channel(number, percent ? Channel.Unit.PERCENT : Channel.Unit.PLAIN));
            cursor.takeWhile(letter -> Character.isWhitespace(letter) || ",/".indexOf(letter) >= 0);
        }
        if (channels.size() != SHORT && channels.size() != SHORT_CLEAR) {
            throw cursor.fault("a colour has 3 parts and maybe an opacity");
        }
        cursor.expect(")");
        return channels;
    }

    private static Colour rgb(List<Channel> channels) {
        return new Colour(
                part(channels.getFirst().of(OPAQUE)),
                part(channels.get(1).of(OPAQUE)),
                part(channels.get(2).of(OPAQUE)),
                alpha(channels));
    }

    private static Colour hsl(List<Channel> channels) {
        double hue = ((channels.getFirst().number % CIRCLE) + CIRCLE) % CIRCLE;
        double strength = Math.clamp(channels.get(1).number * PERCENT, 0, 1);
        double light = Math.clamp(channels.get(2).number * PERCENT, 0, 1);
        double spread = (1 - Math.abs(2 * light - 1)) * strength;
        double[] parts = new double[SHORT];
        for (int at = 0; at < SHORT; at++) {
            double turned = (hue / SIXTH + (SLICES - 2 * at)) % SLICES;
            double share = Math.clamp(Math.abs(turned - SHORT) - 1, 0, 1);
            parts[at] = (light - spread / 2 + spread * share) * OPAQUE;
        }
        return new Colour(part(parts[0]), part(parts[1]), part(parts[2]), alpha(channels));
    }

    private static int alpha(List<Channel> channels) {
        return channels.size() == SHORT ? OPAQUE : part(channels.getLast().of(1) * OPAQUE);
    }

    private static int part(double value) {
        return (int) Math.round(Math.clamp(value, 0, OPAQUE));
    }
}
