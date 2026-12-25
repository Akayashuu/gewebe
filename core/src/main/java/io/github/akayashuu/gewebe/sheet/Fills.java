package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Shadows;
import java.util.ArrayList;
import java.util.List;

final class Fills {
    private Fills() {}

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
}
