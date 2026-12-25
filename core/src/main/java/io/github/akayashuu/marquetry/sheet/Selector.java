package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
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
        if (!cursor.done()) {
            throw cursor.fault("nothing more was expected in \"" + text + "\"");
        }
        return new Selector(List.copyOf(chains));
    }

    /** Whether the selector points at this element. */
    public boolean matches(Element element) {
        return chains.stream().anyMatch(chain -> chain.goal().whole() && chain.matches(element));
    }

    /** The first element it points at inside another one, in reading order. */
    public Optional<Element> first(Element root) {
        return root.descendants().stream().filter(this::matches).findFirst();
    }

    /** Every element it points at inside another one, in reading order. */
    public List<Element> all(Element root) {
        return root.descendants().stream().filter(this::matches).toList();
    }

    int weight() {
        return chains.stream().mapToInt(Chain::weight).max().orElse(0);
    }

    List<Chain> chains() {
        return chains;
    }
}
