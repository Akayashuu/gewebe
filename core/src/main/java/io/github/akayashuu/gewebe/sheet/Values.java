package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.style.Amount;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Many;
import io.github.akayashuu.gewebe.style.Picture;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Value;
import io.github.akayashuu.gewebe.style.Words;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Values {
    private static final double NORMAL_LINE = 1.25;
    private static final double BOLDEST_NORMAL = 550;
    static final double ROOT_LETTERS = 9;
    private static final int HEXADECIMAL = 16;
    private static final Pattern ESCAPE = Pattern.compile("\\\\([0-9a-fA-F]{1,6}) ?");
    private static final Map<Property, Value> INITIAL = initial();

    private Values() {}

    static Value initial(Property property) {
        return Objects.requireNonNull(INITIAL.get(property));
    }

    static Value read(Property property, String written, Scale scale) throws SyntaxException {
        Cursor cursor = Cursor.over(written.strip());
        Value value = value(property, cursor, scale);
        cursor.skipBlanks();
        if (!cursor.done()) {
            throw cursor.fault("nothing more was expected in \"" + written + "\"");
        }
        if (!property.accepts(value)) {
            throw cursor.fault("\"" + written + "\" means nothing here");
        }
        return value;
    }

    private static Value value(Property property, Cursor cursor, Scale scale)
            throws SyntaxException {
        return switch (property.syntax()) {
            case KEYWORD -> keyword(cursor);
            case LENGTH -> Lengths.read(cursor, scale);
            case RATIO -> ratio(cursor);
            case AMOUNT -> amount(cursor);
            case COLOUR -> colour(cursor);
            case INK -> ink(cursor);
            case MEASURE -> Lengths.loose(cursor, scale);
            case DASHES -> dashes(cursor, scale);
            case IMAGES -> Backdrops.images(cursor, scale);
            case SIZES -> Backdrops.sizes(cursor, scale);
            case PLACES -> Backdrops.places(cursor, scale);
            case REPEATS -> Backdrops.repeats(cursor);
            case SHADOW -> Fills.shadows(cursor, scale);
            case LINE -> line(cursor, scale);
            case WEIGHT -> weight(cursor);
            case FAMILY -> family(cursor);
            case TRACKS -> Columns.read(cursor, scale);
            case PLACEMENT -> Columns.placement(cursor);
            case AREAS -> Columns.areas(cursor);
            case TRANSFORM -> Transforms.read(cursor, scale);
            case TRANSITION -> Movements.transitions(cursor);
            case ANIMATION -> Movements.animations(cursor);
            case CONTENT -> content(cursor);
        };
    }

    private static Value keyword(Cursor cursor) throws SyntaxException {
        String word = cursor.name().toLowerCase(Locale.ROOT);
        return Keyword.named(word).orElseThrow(() -> cursor.fault("unknown word \"" + word + "\""));
    }

    private static Value amount(Cursor cursor) throws SyntaxException {
        return cursor.takeWord("auto") ? new Amount(0) : new Amount(Lengths.amount(cursor));
    }

    private static Value colour(Cursor cursor) throws SyntaxException {
        return cursor.takeWord("currentcolor") || cursor.takeWord("currentColor")
                ? Keyword.AUTO
                : Colours.read(cursor);
    }

    private static Value ink(Cursor cursor) throws SyntaxException {
        if (cursor.takeWord("none")) {
            return Keyword.NONE;
        }
        return cursor.take("url(")
                ? new Picture(Fills.bare(cursor.takeUntil(")")))
                : colour(cursor);
    }

    private static Value dashes(Cursor cursor, Scale scale) throws SyntaxException {
        if (cursor.takeWord("none")) {
            return Keyword.NONE;
        }
        List<Value> lengths = new ArrayList<>();
        while (!cursor.done()) {
            lengths.add(Lengths.loose(cursor, scale));
            cursor.takeWhile(letter -> letter == ',' || Character.isWhitespace(letter));
        }
        return new Many(lengths);
    }

    private static Value ratio(Cursor cursor) throws SyntaxException {
        if (cursor.takeWord("auto")) {
            return new Amount(0);
        }
        double width = Lengths.number(cursor);
        cursor.skipBlanks();
        if (!cursor.take("/")) {
            return new Amount(width);
        }
        cursor.skipBlanks();
        return new Amount(width / Lengths.number(cursor));
    }

    private static Value line(Cursor cursor, Scale scale) throws SyntaxException {
        if (cursor.takeWord("normal")) {
            return new Amount(NORMAL_LINE);
        }
        String written = cursor.takeOutside(" ");
        Cursor part = Cursor.over(written);
        double number = Lengths.number(part);
        return part.done() ? new Amount(number) : Lengths.read(Cursor.over(written), scale);
    }

    private static Value weight(Cursor cursor) throws SyntaxException {
        if (!cursor.sees(Character::isDigit)) {
            return cursor.name().startsWith("bold") ? Keyword.BOLD : Keyword.NORMAL;
        }
        return Lengths.number(cursor) > BOLDEST_NORMAL ? Keyword.BOLD : Keyword.NORMAL;
    }

    private static Value family(Cursor cursor) {
        String first = Fills.bare(cursor.takeOutside(",")).toLowerCase(Locale.ROOT);
        cursor.takeOutside("");
        return new Words(first);
    }

    private static Value content(Cursor cursor) throws SyntaxException {
        if (cursor.takeWord("none") || cursor.takeWord("normal")) {
            return Keyword.NONE;
        }
        StringBuilder words = new StringBuilder();
        while (!cursor.done()) {
            if (cursor.take("attr(")) {
                words.append("attr(").append(cursor.takeUntil(")")).append(')');
            } else {
                String quote = cursor.sees("'") ? "'" : "\"";
                cursor.expect(quote);
                words.append(escaped(cursor.takeUntil(quote)));
            }
            cursor.skipBlanks();
        }
        return new Words(words.toString());
    }

    private static String escaped(String written) {
        return ESCAPE.matcher(written)
                .replaceAll(found ->
                        Matcher.quoteReplacement(
                                Character.toString(Integer.parseInt(found.group(1), HEXADECIMAL))));
    }

    private static Map<Property, Value> initial() {
        Map<Property, Value> values = new EnumMap<>(Property.class);
        for (Property property : Property.values()) {
            try {
                values.put(property, read(property, property.initial(), Scale.ANY));
            } catch (SyntaxException wrong) {
                throw new IllegalStateException(property + ": " + wrong.getMessage(), wrong);
            }
        }
        values.put(Property.FONT_SIZE, Length.pixels(ROOT_LETTERS));
        return values;
    }
}
