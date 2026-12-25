package dev.vsk.vitrail.style;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.dom.State;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

final class Pseudo {
    private static final Map<String, Predicate<Element>> KNOWN =
            Map.of(
                    "hover", element -> element.is(State.HOVER),
                    "active", element -> element.is(State.ACTIVE),
                    "focus", element -> element.is(State.FOCUS),
                    "disabled", element -> element.has("disabled"),
                    "checked", element -> element.has("checked"),
                    "root", element -> element.parent().isEmpty(),
                    "first-child", element -> rank(element) == 0,
                    "last-child", element -> rank(element) == siblings(element).size() - 1,
                    "nth-child(even)", element -> rank(element) % 2 == 1,
                    "nth-child(odd)", element -> rank(element) % 2 == 0);

    private Pseudo() {}

    static @Nullable Predicate<Element> named(String name) {
        return KNOWN.get(name);
    }

    private static int rank(Element element) {
        return siblings(element).indexOf(element);
    }

    private static List<Element> siblings(Element element) {
        return element.parent().map(Element::elements).orElse(List.of(element));
    }
}
