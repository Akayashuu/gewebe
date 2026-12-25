package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.dom.Control;
import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.State;
import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.Map;
import java.util.function.Predicate;

final class Pseudo {
    private static final Map<String, Predicate<Element>> KNOWN =
            Map.ofEntries(
                    Map.entry("hover", element -> element.is(State.HOVER)),
                    Map.entry("active", element -> element.is(State.ACTIVE)),
                    Map.entry("focus", element -> element.is(State.FOCUS)),
                    Map.entry("focus-visible", element -> element.is(State.FOCUS_VISIBLE)),
                    Map.entry("focus-within", Pseudo::holdsFocus),
                    Map.entry("open", element -> element.is(State.OPEN) || element.has("open")),
                    Map.entry("disabled", element -> new Control(element).disabled()),
                    Map.entry("enabled", Pseudo::enabled),
                    Map.entry("checked", Pseudo::checked),
                    Map.entry("placeholder-shown", element -> new Control(element).hinting()),
                    Map.entry("root", element -> element.parent().isEmpty()),
                    Map.entry("empty", element -> element.children().isEmpty()),
                    Map.entry("link", element -> element.has("href")),
                    Map.entry(
                            "first-child",
                            one -> Ranks.at(Ranks.End.FIRST, Ranks.siblings(one), one)),
                    Map.entry(
                            "last-child",
                            one -> Ranks.at(Ranks.End.LAST, Ranks.siblings(one), one)),
                    Map.entry("only-child", element -> Ranks.siblings(element).size() == 1),
                    Map.entry(
                            "first-of-type",
                            one -> Ranks.at(Ranks.End.FIRST, Ranks.alike(one), one)),
                    Map.entry(
                            "last-of-type",
                            one -> Ranks.at(Ranks.End.LAST, Ranks.alike(one), one)));

    private Pseudo() {}

    static Weighed read(Cursor cursor) throws SyntaxException {
        String name = cursor.name();
        if (!cursor.take("(")) {
            Predicate<Element> test = KNOWN.get(name);
            if (test == null) {
                throw cursor.fault("unknown pseudo-class \"" + name + "\"");
            }
            return new Weighed(test, Weighed.CLASS);
        }
        String written = cursor.takeOutside(")").strip();
        cursor.expect(")");
        try {
            return called(cursor, name, written);
        } catch (SyntaxException inside) {
            throw cursor.fault(inside);
        }
    }

    private static Weighed called(Cursor cursor, String name, String written)
            throws SyntaxException {
        return switch (name) {
            case "not" -> {
                Selector inside = Selector.parse(written);
                yield new Weighed(element -> !inside.matches(element), inside.weight());
            }
            case "is", "matches" -> {
                Selector inside = Selector.parse(written);
                yield new Weighed(inside::matches, inside.weight());
            }
            case "where" -> new Weighed(Selector.parse(written)::matches, 0);
            case "has" -> {
                Selector inside = Selector.parse(written);
                yield new Weighed(
                        element -> element.descendants().stream().anyMatch(inside::matches),
                        inside.weight());
            }
            default ->
                    new Weighed(
                            Ranks.nth(name, written)
                                    .orElseThrow(() ->
                                            cursor.fault("unknown pseudo-class \"" + name + "\"")),
                            Weighed.CLASS);
        };
    }

    private static boolean holdsFocus(Element element) {
        return element.is(State.FOCUS)
                || element.descendants().stream().anyMatch(one -> one.is(State.FOCUS));
    }

    private static boolean enabled(Element element) {
        return element.role().interactive() && !new Control(element).disabled();
    }

    private static boolean checked(Element element) {
        return element.has("checked") || element.has("selected");
    }
}
