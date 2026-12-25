package dev.vsk.vitrail.dom;

import dev.vsk.vitrail.source.Cursor;
import dev.vsk.vitrail.source.SyntaxException;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;

/** Reads markup into elements. */
public final class Markup {
    private static final Set<String> EMPTY_TAGS = Set.of("img", "input", "br", "hr");
    private static final Map<String, String> ENTITIES =
            Map.of("amp", "&", "lt", "<", "gt", ">", "quot", "\"", "apos", "'", "nbsp", "\u00a0");

    private final Cursor cursor;

    private Markup(Cursor cursor) {
        this.cursor = cursor;
    }

    /** The elements of the markup, gathered in one element named root. */
    public static Element parse(String text) throws SyntaxException {
        Markup markup = new Markup(Cursor.over(text));
        Element root = Element.of("root");
        markup.fill(root);
        if (!markup.cursor.done()) {
            throw markup.cursor.fault("this closing tag closes nothing");
        }
        return root;
    }

    private void fill(Element parent) throws SyntaxException {
        while (!cursor.done() && !cursor.sees("</")) {
            if (cursor.take("<!--")) {
                cursor.takeUntil("-->");
            } else if (cursor.take("<")) {
                parent.append(element());
            } else {
                parent.append(new Text(words(letter -> letter != '<')));
            }
        }
    }

    private Element element() throws SyntaxException {
        Element element = Element.of(cursor.name());
        cursor.skipBlanks();
        while (cursor.sees(letter -> letter != '>' && letter != '/')) {
            attribute(element);
            cursor.skipBlanks();
        }
        if (cursor.take("/>")) {
            return element;
        }
        cursor.expect(">");
        if (!EMPTY_TAGS.contains(element.tag())) {
            fill(element);
            cursor.expect("</" + element.tag());
            cursor.skipBlanks();
            cursor.expect(">");
        }
        return element;
    }

    private void attribute(Element element) throws SyntaxException {
        String name = cursor.name();
        if (!cursor.take("=")) {
            element.set(name, "");
            return;
        }
        String quote = cursor.sees("'") ? "'" : "\"";
        cursor.expect(quote);
        element.set(name, words(letter -> letter != quote.charAt(0)));
        cursor.expect(quote);
    }

    private String words(IntPredicate inside) throws SyntaxException {
        StringBuilder words = new StringBuilder();
        while (cursor.sees(inside)) {
            words.append(cursor.takeWhile(letter -> letter != '&' && inside.test(letter)));
            if (cursor.take("&")) {
                words.append(entity());
            }
        }
        return words.toString();
    }

    private String entity() throws SyntaxException {
        String name = cursor.takeUntil(";");
        String character = ENTITIES.get(name);
        if (character == null) {
            throw cursor.fault("unknown entity " + name);
        }
        return character;
    }
}
