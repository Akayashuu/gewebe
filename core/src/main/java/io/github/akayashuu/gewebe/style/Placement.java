package io.github.akayashuu.gewebe.style;

/** A grid line: its rank counted from 1 or from the end when negative, a distance, or a name. */
public record Placement(int line, int span, String name) implements Value {
    /** Wherever there is room. */
    public static final Placement FREE = new Placement(0, 0, "");
}
