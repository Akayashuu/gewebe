package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.source.SyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.regex.Pattern;

final class Compound {
    private static final Pattern BLANKS = Pattern.compile("\\s+");

    private Compound() {}

    static boolean starts(Cursor cursor) {
        return cursor.sees(letter -> Character.isLetter(letter) || "*#.[:".indexOf(letter) >= 0);
    }

    static Weighed read(Cursor cursor) throws SyntaxException {
        if (!starts(cursor)) {
            throw cursor.fault("expected a selector");
        }
        Weighed all = new Weighed(element -> element.generated().isEmpty(), 0);
        cursor.take("*");
        if (cursor.sees(Character::isLetter)) {
            String tag = cursor.name().toLowerCase(Locale.ROOT);
            all =
                    new Weighed(
                            element -> element.tag().equals(tag),
                            sign -> sign.tag().equals(tag),
                            Weighed.TAG);
        }
        while (cursor.sees(letter -> "#.:[".indexOf(letter) >= 0) && !cursor.sees("::")) {
            all = all.and(simple(cursor));
        }
        return all;
    }

    private static Weighed simple(Cursor cursor) throws SyntaxException {
        if (cursor.take("#")) {
            String id = cursor.name();
            return new Weighed(
                    element -> element.attribute("id").filter(id::equals).isPresent(),
                    sign -> sign.id().equals(id),
                    Weighed.ID);
        }
        if (cursor.take(".")) {
            String name = cursor.name();
            return new Weighed(
                    element -> element.classes().contains(name),
                    sign -> sign.classes().contains(name),
                    Weighed.CLASS);
        }
        if (cursor.take("[")) {
            return new Weighed(attribute(cursor), Weighed.CLASS);
        }
        cursor.expect(":");
        return Pseudo.read(cursor);
    }

    private static Predicate<Element> attribute(Cursor cursor) throws SyntaxException {
        cursor.skipBlanks();
        String name = cursor.name().toLowerCase(Locale.ROOT);
        cursor.skipBlanks();
        if (cursor.take("]")) {
            return element -> element.has(name);
        }
        String operator = cursor.takeWhile(letter -> "~|^$*=".indexOf(letter) >= 0);
        BiPredicate<String, String> test = test(cursor, operator);
        String wanted = Fills.bare(cursor.takeOutside("]"));
        cursor.expect("]");
        return element -> element.attribute(name).filter(at -> test.test(at, wanted)).isPresent();
    }

    private static BiPredicate<String, String> test(Cursor cursor, String operator)
            throws SyntaxException {
        return switch (operator) {
            case "=" -> String::equals;
            case "^=" -> String::startsWith;
            case "$=" -> String::endsWith;
            case "*=" -> String::contains;
            case "~=" -> (written, wanted) -> List.of(BLANKS.split(written)).contains(wanted);
            case "|=" ->
                    (written, wanted) -> written.equals(wanted) || written.startsWith(wanted + "-");
            default -> throw cursor.fault("unknown comparison \"" + operator + "\"");
        };
    }
}
