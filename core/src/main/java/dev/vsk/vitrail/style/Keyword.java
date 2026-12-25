package dev.vsk.vitrail.style;

import java.util.Locale;
import java.util.Optional;

/** A word with a meaning of its own. */
public enum Keyword implements Value {
    /** Takes a whole line. */
    BLOCK,
    /** Lays its children along one axis. */
    FLEX,
    /** Lays its children in columns. */
    GRID,
    /** Flows with the words around it. */
    INLINE,
    /** A box that flows with the words around it. */
    INLINE_BLOCK,
    /** Nothing. */
    NONE,
    /** Where the layout puts it. */
    STATIC,
    /** Moved from where the layout puts it. */
    RELATIVE,
    /** Placed from the edges of its parent. */
    ABSOLUTE,
    /** From left to right. */
    ROW,
    /** From top to bottom. */
    COLUMN,
    /** On one line. */
    NOWRAP,
    /** On as many lines as needed. */
    WRAP,
    /** At the start. */
    START,
    /** In the middle. */
    CENTER,
    /** At the end. */
    END,
    /** At the left. */
    LEFT,
    /** At the right. */
    RIGHT,
    /** As large as the space. */
    STRETCH,
    /** With the free space between the items. */
    SPACE_BETWEEN,
    /** With the free space around the items. */
    SPACE_AROUND,
    /** With the same free space everywhere. */
    SPACE_EVENLY,
    /** As the parent decides. */
    AUTO,
    /** Shown even outside the box. */
    VISIBLE,
    /** Cut at the edge of the box. */
    HIDDEN,
    /** Cut at the edge of the box, and moved by the wheel. */
    SCROLL,
    /** The usual way. */
    NORMAL,
    /** Thicker letters. */
    BOLD,
    /** Cut where the space ends. */
    CLIP,
    /** Ended by three dots where the space ends. */
    ELLIPSIS;

    static Optional<Keyword> named(String word) {
        String plain = word.startsWith("flex-") ? word.substring("flex-".length()) : word;
        for (Keyword keyword : values()) {
            if (keyword.written().equals(plain)) {
                return Optional.of(keyword);
            }
        }
        return Optional.empty();
    }

    String written() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
