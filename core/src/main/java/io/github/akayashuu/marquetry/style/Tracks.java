package io.github.akayashuu.marquetry.style;

import java.util.List;

/** The columns or the rows of a grid. */
public record Tracks(List<Track> all, Repeat repeat) implements Value {
    /** How often the tracks are laid. */
    public enum Repeat {
        /** Exactly as written. */
        ONCE,
        /** As many times as the space allows. */
        FILL,
        /** As many times as the space allows, without keeping empty ones. */
        FIT
    }

    /** No track written. */
    public static final Tracks NONE = new Tracks(List.of(), Repeat.ONCE);

    /** Copies the tracks. */
    public Tracks {
        all = List.copyOf(all);
    }
}
