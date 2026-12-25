package dev.vsk.vitrail.style;

/** The width of one grid column. */
public sealed interface Track {
    /** A width known in advance, or as wide as its content when automatic. */
    record Sized(Length width) implements Track {}

    /** A part of what the other columns leave. */
    record Part(double weight) implements Track {}
}
