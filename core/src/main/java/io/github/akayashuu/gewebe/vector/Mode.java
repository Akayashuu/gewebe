package io.github.akayashuu.gewebe.vector;

/** How a colour meets the one already there. */
public enum Mode {
    /** It covers it. */
    OVER("source-over"),
    /** It goes behind it. */
    UNDER("destination-over"),
    /** It shows only where something was. */
    INSIDE("source-in"),
    /** It shows only where nothing was. */
    OUTSIDE("source-out"),
    /** It covers only what was there. */
    ATOP("source-atop"),
    /** It keeps only what it covers. */
    KEEP("destination-in"),
    /** It wipes what it covers. */
    WIPE("destination-out"),
    /** It keeps what it covers and goes behind it. */
    BENEATH("destination-atop"),
    /** Both show where they do not meet. */
    EITHER("xor"),
    /** It replaces everything. */
    COPY("copy"),
    /** Both lights are added. */
    LIGHTER("lighter"),
    /** Both darken each other. */
    MULTIPLY("multiply"),
    /** Both lighten each other. */
    SCREEN("screen");

    private static final int ALPHA = 24;
    private static final int BYTE = 8;
    private static final int MASK = 0xFF;

    private final String word;

    Mode(String word) {
        this.word = word;
    }

    /** The mode written this way, or the usual one. */
    public static Mode named(String word) {
        for (Mode mode : values()) {
            if (mode.word.equals(word)) {
                return mode;
            }
        }
        return OVER;
    }

    boolean everywhere() {
        return this == INSIDE || this == OUTSIDE || this == KEEP || this == BENEATH || this == COPY;
    }

    int met(int under, int over, double cover) {
        double above = (over >>> ALPHA) * cover / MASK;
        double below = (double) (under >>> ALPHA) / MASK;
        double keepOver = keepOver(below);
        double keepUnder = keepUnder(above);
        double whole = Math.min(1, above * keepOver + below * keepUnder);
        if (whole <= 0) {
            return 0;
        }
        int packed = (int) Math.round(whole * MASK) << ALPHA;
        for (int shift = 0; shift < ALPHA; shift += BYTE) {
            double one = ((over >>> shift) & MASK) * above;
            double two = ((under >>> shift) & MASK) * below;
            double both =
                    switch (this) {
                        case MULTIPLY -> one * (1 - below) + two * (1 - above) + one * two / MASK;
                        case SCREEN -> one + two - one * two / MASK;
                        default -> one * keepOver + two * keepUnder;
                    };
            packed |= Math.clamp(Math.round(both / whole), 0, MASK) << shift;
        }
        return packed;
    }

    private double keepOver(double below) {
        return switch (this) {
            case OVER, COPY, LIGHTER, MULTIPLY, SCREEN -> 1;
            case UNDER, OUTSIDE, BENEATH, EITHER -> 1 - below;
            case INSIDE, ATOP -> below;
            case KEEP, WIPE -> 0;
        };
    }

    private double keepUnder(double above) {
        return switch (this) {
            case OVER, ATOP, WIPE, EITHER, MULTIPLY, SCREEN -> 1 - above;
            case UNDER, LIGHTER -> 1;
            case KEEP, BENEATH -> above;
            case INSIDE, OUTSIDE, COPY -> 0;
        };
    }
}
