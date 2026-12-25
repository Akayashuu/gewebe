package io.github.akayashuu.gewebe.dom;

import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.source.SyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Reads markup into elements. */
public final class Markup {
    private static final String PAGE = "html";
    private static final Set<String> EMPTY =
            Set.of(
                    "img", "input", "br", "hr", "link", "meta", "base", "col", "source", "track",
                    "wbr", "area", "embed", "param");
    private static final Set<String> RAW = Set.of("script", "style");
    private static final Set<String> WORDS = Set.of("textarea", "title");
    private static final Set<String> CELLS = Set.of("td", "th");
    private static final Set<String> ROWS = Set.of("td", "th", "tr");
    private static final Set<String> GROUPS = Set.of("td", "th", "tr", "thead", "tbody", "tfoot");
    private static final Set<String> TERMS = Set.of("dt", "dd");
    private static final Set<String> PARAGRAPH = Set.of("p");
    private static final Map<String, Set<String>> CLOSES =
            Map.ofEntries(
                    Map.entry("li", Set.of("li")),
                    Map.entry("option", Set.of("option")),
                    Map.entry("optgroup", Set.of("option", "optgroup")),
                    Map.entry("dt", TERMS),
                    Map.entry("dd", TERMS),
                    Map.entry("td", CELLS),
                    Map.entry("th", CELLS),
                    Map.entry("tr", ROWS),
                    Map.entry("thead", GROUPS),
                    Map.entry("tbody", GROUPS),
                    Map.entry("tfoot", GROUPS),
                    Map.entry("body", Set.of("head")),
                    Map.entry("p", PARAGRAPH),
                    Map.entry("div", PARAGRAPH),
                    Map.entry("ul", PARAGRAPH),
                    Map.entry("ol", PARAGRAPH),
                    Map.entry("table", PARAGRAPH),
                    Map.entry("form", PARAGRAPH),
                    Map.entry("section", PARAGRAPH),
                    Map.entry("h1", PARAGRAPH),
                    Map.entry("h2", PARAGRAPH),
                    Map.entry("h3", PARAGRAPH),
                    Map.entry("hr", PARAGRAPH));
    private static final Set<String> OPTIONAL =
            Set.of(
                    "li",
                    "option",
                    "optgroup",
                    "dt",
                    "dd",
                    "td",
                    "th",
                    "tr",
                    "thead",
                    "tbody",
                    "tfoot",
                    "p",
                    "head",
                    "body",
                    PAGE);

    private final Cursor cursor;
    private final Element root;
    private Element open;

    private Markup(Cursor cursor, String tag) {
        this.cursor = cursor;
        this.root = Element.of(tag);
        this.open = root;
    }

    /** A whole page: an element named html that holds a head and a body, written or not. */
    public static Element parse(String text) throws SyntaxException {
        Markup markup = new Markup(Cursor.over(text), PAGE);
        markup.read();
        return whole(markup.root);
    }

    /** The nodes of a piece of markup, without anything around them. */
    public static List<Node> fragment(String text) throws SyntaxException {
        Markup markup = new Markup(Cursor.over(text), "template");
        markup.read();
        List<Node> nodes = List.copyOf(markup.root.children());
        markup.root.clear();
        return nodes;
    }

    /** The markup of a node and of everything inside it. */
    public static String write(Node node) {
        return switch (node) {
            case Text text ->
                    text.parent().filter(Markup::raw).isPresent()
                            ? text.words()
                            : Entities.write(text.words());
            case Element element -> {
                StringBuilder tag = new StringBuilder("<").append(element.tag());
                element.attributes()
                        .forEach((name, value) ->
                                tag.append(' ')
                                        .append(name)
                                        .append("=\"")
                                        .append(Entities.quoted(value))
                                        .append('"'));
                tag.append('>');
                yield EMPTY.contains(element.tag())
                        ? tag.toString()
                        : tag + inside(element) + "</" + element.tag() + ">";
            }
        };
    }

    /** The markup of everything inside an element. */
    public static String inside(Element element) {
        return String.join("", element.children().stream().map(Markup::write).toList());
    }

    private static Element whole(Element page) {
        Element head = child(page, "head");
        Element body = child(page, "body");
        List<Node> loose =
                page.children().stream().filter(node -> node != head && node != body).toList();
        for (Node node : loose) {
            boolean blank = node instanceof Text text && text.words().isBlank();
            if (blank) {
                node.detach();
            } else {
                body.append(node);
            }
        }
        page.append(head);
        page.append(body);
        return page;
    }

    private static Element child(Element page, String tag) {
        return page.elements().stream()
                .filter(one -> one.tag().equals(tag))
                .findFirst()
                .orElseGet(() -> Element.of(tag));
    }

    private static boolean raw(Element element) {
        return RAW.contains(element.tag());
    }

    private void read() throws SyntaxException {
        while (!cursor.done()) {
            if (cursor.take("<!--")) {
                cursor.takeUntil("-->");
            } else if (cursor.take("<!") || cursor.take("<?")) {
                cursor.takeUntil(">");
            } else {
                node();
            }
        }
        finish();
    }

    private void node() throws SyntaxException {
        if (cursor.sees("</")) {
            close();
        } else if (cursor.sees("<") && opens()) {
            cursor.expect("<");
            element();
        } else {
            words();
        }
    }

    private void finish() throws SyntaxException {
        while (open != root && OPTIONAL.contains(open.tag())) {
            leave();
        }
        if (open != root) {
            throw cursor.fault("expected \"</" + open.tag() + ">\"");
        }
    }

    private boolean opens() {
        String next = cursor.peek(1);
        return !next.isEmpty() && Character.isLetter(next.charAt(0));
    }

    private void words() {
        String start = cursor.take("<") ? "<" : "";
        open.append(Text.of(Entities.read(start + cursor.takeWhile(letter -> letter != '<'))));
    }

    private void element() throws SyntaxException {
        Element element = Element.of(cursor.name().toLowerCase(Locale.ROOT));
        attributes(element);
        boolean closed = cursor.take("/>");
        if (!closed) {
            cursor.expect(">");
        }
        if (element.tag().equals(PAGE) && open == root) {
            element.attributes().forEach(root::set);
        } else {
            place(element, closed || EMPTY.contains(element.tag()));
        }
    }

    private void attributes(Element element) throws SyntaxException {
        cursor.skipBlanks();
        while (cursor.sees(letter -> letter != '>') && !cursor.sees("/>")) {
            attribute(element);
            cursor.skipBlanks();
        }
    }

    private void place(Element element, boolean closed) throws SyntaxException {
        Set<String> closes = CLOSES.getOrDefault(element.tag(), Set.of());
        while (closes.contains(open.tag())) {
            leave();
        }
        if (element.tag().equals("tr") && open.tag().equals("table")) {
            Element group = Element.of("tbody");
            open.append(group);
            open = group;
        }
        open.append(element);
        if (!closed) {
            open = element;
            fill(element);
        }
    }

    private void fill(Element element) throws SyntaxException {
        boolean raw = raw(element);
        if (!raw && !WORDS.contains(element.tag())) {
            return;
        }
        int line = cursor.line();
        String inside = cursor.takeUntil("</" + element.tag());
        cursor.skipBlanks();
        cursor.expect(">");
        if (raw) {
            element.set("data-line", Integer.toString(line));
        }
        element.append(Text.of(raw ? inside : Entities.read(inside)));
        leave();
    }

    private void close() throws SyntaxException {
        Cursor start = cursor.mark();
        cursor.expect("</");
        String tag = cursor.name().toLowerCase(Locale.ROOT);
        cursor.skipBlanks();
        cursor.expect(">");
        if (tag.equals(PAGE) || EMPTY.contains(tag)) {
            return;
        }
        while (open != root && !open.tag().equals(tag) && OPTIONAL.contains(open.tag())) {
            leave();
        }
        if (!open.tag().equals(tag)) {
            String expected = open == root ? "nothing to close" : "\"</" + open.tag() + ">\"";
            throw start.fault("expected " + expected + " but found \"</" + tag + ">\"");
        }
        leave();
    }

    private void leave() {
        open = open.parent().orElse(root);
    }

    private void attribute(Element element) throws SyntaxException {
        String name =
                cursor.takeWhile(
                        letter -> !Character.isWhitespace(letter) && "=>/".indexOf(letter) < 0);
        if (name.isEmpty()) {
            throw cursor.fault("expected an attribute");
        }
        cursor.skipBlanks();
        String value = "";
        if (cursor.take("=")) {
            cursor.skipBlanks();
            value = value();
        }
        String key = name.toLowerCase(Locale.ROOT);
        if (!element.has(key)) {
            element.set(key, Entities.read(value));
        }
    }

    private String value() throws SyntaxException {
        if (cursor.take("\"")) {
            return cursor.takeUntil("\"");
        }
        return cursor.take("'")
                ? cursor.takeUntil("'")
                : cursor.takeWhile(letter -> !Character.isWhitespace(letter) && letter != '>');
    }
}
