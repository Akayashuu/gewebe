package io.github.akayashuu.marquetry.source;

/** Markup or a style sheet that cannot be read, with the place of the mistake. */
public final class SyntaxException extends Exception {
    private final String problem;
    private final int line;
    private final int column;

    SyntaxException(String problem, int line, int column) {
        super("line " + line + ", column " + column + ": " + problem);
        this.problem = problem;
        this.line = line;
        this.column = column;
    }

    /** What is wrong, without the place. */
    public String problem() {
        return problem;
    }

    /** The same place with another problem. */
    public SyntaxException because(String other) {
        return new SyntaxException(other, line, column);
    }

    /** The line of the mistake, counted from 1. */
    public int line() {
        return line;
    }

    /** The column of the mistake, counted from 1. */
    public int column() {
        return column;
    }
}
