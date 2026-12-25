package dev.vsk.vitrail.source;

import java.util.function.IntPredicate;

/** A position moving forward through a text. */
public final class Cursor {
    private final String text;
    private int at;

    private Cursor(String text) {
        this.text = text;
    }

    /** A cursor at the start of the text. */
    public static Cursor over(String text) {
        return new Cursor(text);
    }

    /** Whether the whole text was read. */
    public boolean done() {
        return at >= text.length();
    }

    /** Whether the text continues with this word. */
    public boolean sees(String word) {
        return text.startsWith(word, at);
    }

    /** Whether the next character passes the test. */
    public boolean sees(IntPredicate wanted) {
        return !done() && wanted.test(text.charAt(at));
    }

    /** Moves past the word if the text continues with it. */
    public boolean take(String word) {
        if (!sees(word)) {
            return false;
        }
        at += word.length();
        return true;
    }

    /** Moves past every character that passes the test and returns them. */
    public String takeWhile(IntPredicate wanted) {
        int start = at;
        while (sees(wanted)) {
            at++;
        }
        return text.substring(start, at);
    }

    /** Moves past the end word and returns what stood before it. */
    public String takeUntil(String end) throws SyntaxException {
        int found = text.indexOf(end, at);
        if (found < 0) {
            throw fault("expected " + end);
        }
        String before = text.substring(at, found);
        at = found + end.length();
        return before;
    }

    /** Moves past the word, which must come next. */
    public void expect(String word) throws SyntaxException {
        if (!take(word)) {
            throw fault("expected " + word);
        }
    }

    /** Moves past a name made of letters, digits, hyphens and underscores. */
    public String name() throws SyntaxException {
        String name =
                takeWhile(letter -> Character.isLetterOrDigit(letter) || "-_".indexOf(letter) >= 0);
        if (name.isEmpty()) {
            throw fault("expected a name");
        }
        return name;
    }

    /** Moves past blanks. */
    public void skipBlanks() {
        takeWhile(Character::isWhitespace);
    }

    /** A mistake at the current place. */
    public SyntaxException fault(String problem) {
        String before = text.substring(0, Math.min(at, text.length()));
        int line = 1 + (int) before.chars().filter(letter -> letter == '\n').count();
        return new SyntaxException(problem, line, before.length() - before.lastIndexOf('\n'));
    }

    /** A mistake found while reading a part of the text apart, brought back to this place. */
    public SyntaxException fault(SyntaxException inside) {
        SyntaxException here = fault(inside.problem());
        here.initCause(inside);
        return here;
    }
}
