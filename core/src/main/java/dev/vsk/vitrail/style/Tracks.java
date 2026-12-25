package dev.vsk.vitrail.style;

import java.util.List;

/** The columns of a grid, or one column repeated as often as it fits. */
public record Tracks(List<Track> columns, Repeat repeat) implements Value {
    /** How often the columns are laid. */
    public enum Repeat {
        /** Exactly as written. */
        ONCE,
        /** As many times as the width allows. */
        FILL
    }

    /** One column taking the whole width. */
    public static final Tracks SINGLE = new Tracks(List.of(new Track.Part(1)), Repeat.ONCE);

    /** Copies the columns. */
    public Tracks {
        columns = List.copyOf(columns);
    }
}
