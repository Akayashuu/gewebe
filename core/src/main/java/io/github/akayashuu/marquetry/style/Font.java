package io.github.akayashuu.marquetry.style;

/** The letters some words are written with. */
public record Font(String family, double size, Weight weight, Slant slant) {
    /** The thickness of the letters. */
    public enum Weight {
        /** The usual one. */
        NORMAL,
        /** Thicker. */
        BOLD
    }

    /** Whether the letters lean. */
    public enum Slant {
        /** They stand. */
        UPRIGHT,
        /** They lean. */
        ITALIC
    }
}
