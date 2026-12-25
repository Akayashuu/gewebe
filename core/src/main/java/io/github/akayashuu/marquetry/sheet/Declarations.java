package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.style.Property;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Declarations {
    private static final Pattern IMPORTANT = Pattern.compile("\\s*!\\s*important\\s*$");
    private static final Pattern RELATIVE =
            Pattern.compile("\\d(em|ex|ch|rem|[ds]?vw|[ds]?vh|vmin|vmax)\\b");
    private static final String VARIABLE = "var(";
    private static final Set<String> WIDE = Set.of("inherit", "initial", "unset", "revert");
    private static final Set<String> SILENT =
            Set.of(
                    "user-select",
                    "will-change",
                    "appearance",
                    "image-rendering",
                    "touch-action",
                    "scrollbar-width",
                    "scrollbar-color",
                    "scrollbar-gutter",
                    "color-scheme",
                    "border-style",
                    "border-collapse",
                    "outline-style",
                    "font-smooth",
                    "resize",
                    "text-rendering",
                    "scroll-behavior",
                    "overscroll-behavior",
                    "contain",
                    "isolation",
                    "tab-size",
                    "hyphens",
                    "text-wrap");

    private final Cursor cursor;
    private final Consumer<SyntaxException> problems;

    Declarations(Cursor cursor, Consumer<SyntaxException> problems) {
        this.cursor = cursor;
        this.problems = problems;
    }

    static boolean varies(String written) {
        return written.contains(VARIABLE);
    }

    Declaration.Block read() {
        List<Declaration> usual = new ArrayList<>();
        List<Declaration> important = new ArrayList<>();
        skip();
        while (!cursor.done() && !cursor.sees("}")) {
            try {
                String name = cursor.name();
                cursor.skipBlanks();
                cursor.expect(":");
                SyntaxException here = cursor.fault("");
                String written = cursor.takeOutside(";}").strip();
                Matcher forced = IMPORTANT.matcher(written);
                boolean strong = forced.find();
                (strong ? important : usual).addAll(placed(here, name, forced.replaceFirst("")));
            } catch (SyntaxException wrong) {
                problems.accept(wrong);
                cursor.takeOutside(";}");
            }
            skip();
        }
        return new Declaration.Block(usual, important);
    }

    private void skip() {
        cursor.takeWhile(letter -> Character.isWhitespace(letter) || letter == ';');
    }

    private static List<Declaration> placed(SyntaxException here, String name, String written)
            throws SyntaxException {
        try {
            return declared(name, written);
        } catch (SyntaxException inside) {
            throw here.because(name + ": " + inside.problem());
        }
    }

    private static List<Declaration> declared(String name, String written) throws SyntaxException {
        if (name.startsWith("--")) {
            return List.of(new Declaration.Variable(name, written));
        }
        String known = name.toLowerCase(Locale.ROOT);
        Optional<Longhand> longhand = Longhand.named(known);
        if (longhand.isPresent()) {
            return List.of(new Declaration.Adjustment(longhand.orElseThrow(), written));
        }
        Cursor cursor = Cursor.over(written);
        if (written.isEmpty()) {
            throw cursor.fault("expected a value");
        }
        Map<Property, String> parts = Shorthand.expand(known, written);
        if (parts.isEmpty() && !silent(known, written)) {
            throw cursor.fault("unknown property");
        }
        List<Declaration> declarations = new ArrayList<>();
        for (Map.Entry<Property, String> part : parts.entrySet()) {
            declarations.add(declared(part.getKey(), part.getValue()));
        }
        return List.copyOf(declarations);
    }

    private static boolean silent(String name, String written) {
        return SILENT.contains(name)
                || name.startsWith("-")
                || (name.equals("box-sizing") && written.equals("border-box"));
    }

    private static Declaration declared(Property property, String written) throws SyntaxException {
        if (varies(written) || WIDE.contains(written)) {
            return new Declaration.Relative(property, written);
        }
        var value = Values.read(property, written, Scale.ANY);
        boolean relative = property == Property.FONT_SIZE || RELATIVE.matcher(written).find();
        return relative
                ? new Declaration.Relative(property, written)
                : new Declaration.Known(property, value);
    }
}
