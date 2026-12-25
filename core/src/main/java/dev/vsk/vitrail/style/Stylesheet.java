package dev.vsk.vitrail.style;

import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.source.Cursor;
import dev.vsk.vitrail.source.SyntaxException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** The rules of a style sheet, checked when read. */
public final class Stylesheet {
    private static final Pattern COMMENT = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);
    private static final Pattern RELATIVE = Pattern.compile("var\\(|\\d(em|vw|vh)");
    private static final Scale ANY = new Scale(1, new Size(1, 1));

    record Rule(Chain chain, Media media, List<Declaration> declarations) {}

    private final List<Rule> rules;

    private Stylesheet(List<Rule> rules) {
        this.rules = List.copyOf(rules);
    }

    /** Reads a style sheet and refuses anything it does not know. */
    public static Stylesheet parse(String text) throws SyntaxException {
        String bare =
                COMMENT.matcher(text)
                        .replaceAll(comment -> comment.group().replaceAll("[^\n]", " "));
        Cursor cursor = Cursor.over(bare);
        List<Rule> rules = new ArrayList<>();
        cursor.skipBlanks();
        while (!cursor.done()) {
            if (cursor.take("@media")) {
                Media media = Media.read(cursor);
                rules.addAll(block(cursor, media));
                cursor.expect("}");
            } else {
                rules.addAll(rule(cursor, Media.ANY));
            }
            cursor.skipBlanks();
        }
        return new Stylesheet(rules);
    }

    /** These rules followed by the other ones, which win when both are as precise. */
    public Stylesheet then(Stylesheet other) {
        List<Rule> all = new ArrayList<>(rules);
        all.addAll(other.rules);
        return new Stylesheet(all);
    }

    List<Rule> rules() {
        return rules;
    }

    static List<Declaration> declarations(Cursor cursor) throws SyntaxException {
        List<Declaration> declarations = new ArrayList<>();
        cursor.skipBlanks();
        while (!cursor.done() && !cursor.sees("}")) {
            String name = cursor.name();
            cursor.skipBlanks();
            cursor.expect(":");
            String written = cursor.takeWhile(letter -> letter != ';' && letter != '}').strip();
            declarations.addAll(declaration(cursor, name, written));
            cursor.take(";");
            cursor.skipBlanks();
        }
        return declarations;
    }

    static Value value(Property property, String written, Scale scale) throws SyntaxException {
        Cursor cursor = Cursor.over(written);
        Value value = property.syntax().read(cursor, scale);
        if (!cursor.done()) {
            throw cursor.fault("nothing more was expected in \"" + written + "\"");
        }
        if (!property.accepts(value)) {
            throw cursor.fault("\"" + written + "\" means nothing here");
        }
        return value;
    }

    private static List<Rule> block(Cursor cursor, Media media) throws SyntaxException {
        List<Rule> rules = new ArrayList<>();
        cursor.skipBlanks();
        while (!cursor.done() && !cursor.sees("}")) {
            rules.addAll(rule(cursor, media));
            cursor.skipBlanks();
        }
        return rules;
    }

    private static List<Rule> rule(Cursor cursor, Media media) throws SyntaxException {
        Selector selector = selector(cursor);
        List<Declaration> declarations = declarations(cursor);
        cursor.expect("}");
        return selector.chains().stream()
                .map(chain -> new Rule(chain, media, declarations))
                .toList();
    }

    private static Selector selector(Cursor cursor) throws SyntaxException {
        String written = cursor.takeUntil("{").strip();
        try {
            return Selector.parse(written);
        } catch (SyntaxException inside) {
            throw cursor.fault(inside);
        }
    }

    private static List<Declaration> declaration(Cursor cursor, String name, String written)
            throws SyntaxException {
        if (name.startsWith("--")) {
            return List.of(new Declaration.Variable(name, written));
        }
        if (written.isEmpty()) {
            throw cursor.fault("expected a value for " + name);
        }
        Map<Property, String> parts = new EnumMap<>(Property.class);
        parts.putAll(Shorthand.expand(name, written));
        if (parts.isEmpty()) {
            Property.named(name).ifPresent(property -> parts.put(property, written));
        }
        if (parts.isEmpty()) {
            throw cursor.fault("unknown property " + name);
        }
        List<Declaration> declarations = new ArrayList<>();
        for (Map.Entry<Property, String> part : parts.entrySet()) {
            declarations.add(declaration(cursor, part.getKey(), part.getValue()));
        }
        return declarations;
    }

    private static Declaration declaration(Cursor cursor, Property property, String written)
            throws SyntaxException {
        boolean relative = RELATIVE.matcher(written).find();
        if (written.contains("var(")) {
            return new Declaration.Relative(property, written);
        }
        try {
            Value value = value(property, written, ANY);
            return relative
                    ? new Declaration.Relative(property, written)
                    : new Declaration.Known(property, value);
        } catch (SyntaxException inside) {
            throw cursor.fault(inside);
        }
    }
}
