package dev.vsk.vitrail.style;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.source.Cursor;
import dev.vsk.vitrail.source.SyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** A way to point at elements, written as in a style sheet. */
public final class Selector {
    private final List<Chain> chains;

    private Selector(List<Chain> chains) {
        this.chains = chains;
    }

    /** Reads one selector, or several separated by commas. */
    public static Selector parse(String text) throws SyntaxException {
        Cursor cursor = Cursor.over(text);
        List<Chain> chains = new ArrayList<>();
        do {
            cursor.skipBlanks();
            chains.add(Chain.read(cursor));
        } while (cursor.take(","));
        return new Selector(List.copyOf(chains));
    }

    /** Whether the selector points at this element. */
    public boolean matches(Element element) {
        return chains.stream().anyMatch(chain -> chain.matches(element));
    }

    /** The first element it points at, in reading order. */
    public Optional<Element> first(Element root) {
        if (matches(root)) {
            return Optional.of(root);
        }
        return root.elements().stream().flatMap(child -> first(child).stream()).findFirst();
    }

    List<Chain> chains() {
        return chains;
    }
}
