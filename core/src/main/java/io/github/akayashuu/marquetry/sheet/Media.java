package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.function.Predicate;

/** A condition on the size of the interface, written as after media in a style sheet. */
public final class Media {
    private Media() {}

    /** Reads conditions joined by and, several of which can be separated by commas. */
    public static Predicate<Size> parse(String text) throws SyntaxException {
        Cursor cursor = Cursor.over(text);
        Predicate<Size> any = size -> false;
        do {
            any = any.or(all(cursor));
            cursor.skipBlanks();
        } while (cursor.take(","));
        if (!cursor.done()) {
            throw cursor.fault("expected \"and\" or \",\"");
        }
        return any;
    }

    private static Predicate<Size> all(Cursor cursor) throws SyntaxException {
        Predicate<Size> all = size -> true;
        do {
            cursor.skipBlanks();
            cursor.takeWord("only");
            cursor.skipBlanks();
            all = all.and(cursor.sees("(") || cursor.sees("not") ? feature(cursor) : kind(cursor));
            cursor.skipBlanks();
        } while (cursor.takeWord("and"));
        return all;
    }

    private static Predicate<Size> kind(Cursor cursor) throws SyntaxException {
        boolean shown =
                switch (cursor.name()) {
                    case "screen", "all" -> true;
                    default -> false;
                };
        return size -> shown;
    }

    private static Predicate<Size> feature(Cursor cursor) throws SyntaxException {
        if (cursor.takeWord("not")) {
            cursor.skipBlanks();
            return feature(cursor).negate();
        }
        cursor.expect("(");
        cursor.skipBlanks();
        String name = cursor.name();
        cursor.skipBlanks();
        if (cursor.sees("<") || cursor.sees(">")) {
            return compared(cursor, name);
        }
        cursor.expect(":");
        String written = cursor.takeUntil(")").strip();
        return switch (name) {
            case "min-width" -> least(name, written);
            case "max-width" -> most(name, written);
            case "min-height" -> least(name, written);
            case "max-height" -> most(name, written);
            case "orientation" ->
                    size -> size.width() >= size.height() == written.equals("landscape");
            case "hover" -> size -> written.equals("hover");
            case "pointer" -> size -> written.equals("fine");
            case "prefers-color-scheme" -> size -> written.equals("dark");
            case "prefers-reduced-motion" -> size -> written.equals("no-preference");
            default -> throw cursor.fault("unknown condition \"" + name + "\"");
        };
    }

    private static Predicate<Size> compared(Cursor cursor, String name) throws SyntaxException {
        boolean above = cursor.sees(">");
        cursor.expect(above ? ">" : "<");
        boolean equal = cursor.take("=");
        String written = cursor.takeUntil(")").strip();
        Predicate<Size> inside = above ? least(name, written) : most(name, written);
        Predicate<Size> outside = above ? most(name, written) : least(name, written);
        return equal ? inside : outside.negate();
    }

    private static Predicate<Size> least(String name, String written) throws SyntaxException {
        double least = distance(written);
        return size -> side(name, size) >= least;
    }

    private static Predicate<Size> most(String name, String written) throws SyntaxException {
        double most = distance(written);
        return size -> side(name, size) <= most;
    }

    private static double side(String name, Size size) {
        return name.endsWith("width") ? size.width() : size.height();
    }

    private static double distance(String written) throws SyntaxException {
        Scale usual = new Scale(Values.ROOT_LETTERS, Values.ROOT_LETTERS, new Size(1, 1));
        return Lengths.read(Cursor.over(written), usual).within(0, 0);
    }
}
