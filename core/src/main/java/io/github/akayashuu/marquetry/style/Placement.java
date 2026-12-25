package io.github.akayashuu.marquetry.style;

/** Where a grid item starts, counted from 1 or 0 when free, and how many tracks it covers. */
public record Placement(int line, int span) implements Value {
    /** One track, wherever there is room. */
    public static final Placement FREE = new Placement(0, 1);
}
