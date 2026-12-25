package io.github.akayashuu.gewebe.source;

import java.util.function.IntPredicate;

/** A position moving forward through a text. */
public final class Cursor {
    private static final String QUOTES = "\"'";
    private static final String OPENING = "([";
    private static final String CLOSING = ")]";

    private final String text;
    private int at;

    private Cursor(String text) {
        this.text = text;
    }

    /** A cursor at the start of the text. */
    public static Cursor over(String text) {
        return new Cursor(text);
    }

    /** Another cursor on the same text, which stays here when this one moves. */
    public Cursor mark() {
        Cursor mark = new Cursor(text);
        mark.at = at;
        return mark;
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

    /** The character that comes after some others, or nothing past the end. */
    public String peek(int ahead) {
        int there = at + ahead;
        return there < text.length() ? text.substring(there, there + 1) : "";
    }

    /** Goes back to where a mark was left. */
    public void back(Cursor mark) {
        at = mark.at;
    }

    /** Moves past the word if the text continues with it. */
    public boolean take(String word) {
        if (!sees(word)) {
            return false;
        }
        at += word.length();
        return true;
    }

    /** Moves past the word if the text continues with it and not with a longer word. */
    public boolean takeWord(String word) {
        String next = peek(word.length());
        return (next.isEmpty() || !named(next.charAt(0))) && take(word);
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
            throw fault("expected \"" + end + "\"");
        }
        String before = text.substring(at, found);
        at = found + end.length();
        return before;
    }

    /** Returns what stands before one of these letters, skipping quotes and brackets. */
    public String takeOutside(String ends) {
        int start = at;
        int depth = 0;
        while (!done() && (depth > 0 || ends.indexOf(text.charAt(at)) < 0)) {
            char letter = text.charAt(at);
            if (QUOTES.indexOf(letter) >= 0) {
                int close = text.indexOf(letter, at + 1);
                at = close < 0 ? text.length() - 1 : close;
            }
            depth += OPENING.indexOf(letter) >= 0 ? 1 : 0;
            depth -= CLOSING.indexOf(letter) >= 0 ? 1 : 0;
            at++;
        }
        return text.substring(start, at);
    }

    /** Moves past the word, which must come next. */
    public void expect(String word) throws SyntaxException {
        if (!take(word)) {
            throw fault("expected \"" + word + "\"");
        }
    }

    /** Moves past a name made of letters, digits, hyphens and underscores. */
    public String name() throws SyntaxException {
        String name = takeWhile(Cursor::named);
        if (name.isEmpty()) {
            throw fault("expected a name");
        }
        return name;
    }

    /** Moves past blanks. */
    public void skipBlanks() {
        takeWhile(Character::isWhitespace);
    }

    /** The line of the current place, counted from 1. */
    public int line() {
        return 1 + (int) before().chars().filter(letter -> letter == '\n').count();
    }

    /** A mistake at the current place. */
    public SyntaxException fault(String problem) {
        String before = before();
        return new SyntaxException(problem, line(), before.length() - before.lastIndexOf('\n'));
    }

    /** A mistake found while reading a part of the text apart, brought back to this place. */
    public SyntaxException fault(SyntaxException inside) {
        SyntaxException here = fault(inside.problem());
        here.initCause(inside);
        return here;
    }

    private String before() {
        return text.substring(0, Math.min(at, text.length()));
    }

    private static boolean named(int letter) {
        return Character.isLetterOrDigit(letter) || letter == '-' || letter == '_';
    }
}
