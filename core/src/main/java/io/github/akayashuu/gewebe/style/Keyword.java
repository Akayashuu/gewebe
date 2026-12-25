package io.github.akayashuu.gewebe.style;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** A word with a meaning of its own. */
public enum Keyword implements Value {
    /** Takes a whole line. */
    BLOCK,
    /** Lays its children along one axis. */
    FLEX,
    /** Lays its children in columns. */
    GRID,
    /** Lays its rows so that their cells line up. */
    TABLE,
    /** Several rows of a table. */
    TABLE_ROW_GROUP,
    /** One row of a table. */
    TABLE_ROW,
    /** One cell of a row. */
    TABLE_CELL,
    /** Borders of their own, with some space between the cells. */
    SEPARATE,
    /** One border shared by the cells on both sides. */
    COLLAPSE,
    /** Takes a whole line, with a mark before it. */
    LIST_ITEM,
    /** Flows with the words around it. */
    INLINE,
    /** A box that flows with the words around it. */
    INLINE_BLOCK,
    /** A flexible box that flows with the words around it. */
    INLINE_FLEX,
    /** A grid that flows with the words around it. */
    INLINE_GRID,
    /** Nothing. */
    NONE,
    /** Where the layout puts it. */
    STATIC,
    /** Moved from where the layout puts it. */
    RELATIVE,
    /** Placed from the edges of the nearest positioned parent. */
    ABSOLUTE,
    /** Placed from the edges of the interface. */
    FIXED,
    /** Kept in sight while its parent scrolls. */
    STICKY,
    /** From left to right. */
    ROW,
    /** From top to bottom. */
    COLUMN,
    /** From right to left. */
    ROW_REVERSE,
    /** From bottom to top. */
    COLUMN_REVERSE,
    /** On one line. */
    NOWRAP,
    /** On as many lines as needed. */
    WRAP,
    /** Right where the line stops. */
    BUTT,
    /** Round. */
    ROUND,
    /** Square. */
    SQUARE,
    /** With a sharp corner. */
    MITER,
    /** With a cut corner. */
    BEVEL,
    /** Everything the line goes around. */
    NONZERO,
    /** Every other part. */
    EVENODD,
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
    /** On the line the letters stand on. */
    BASELINE,
    /** With the free space between the items. */
    SPACE_BETWEEN,
    /** With the free space around the items. */
    SPACE_AROUND,
    /** With the same free space everywhere. */
    SPACE_EVENLY,
    /** As the layout or the parent decides. */
    AUTO,
    /** Everything at once. */
    ALL,
    /** Shown even outside the box. */
    VISIBLE,
    /** Not shown, or cut at the edge of the box. */
    HIDDEN,
    /** Cut at the edge of the box, and moved by the wheel. */
    SCROLL,
    /** The usual way. */
    NORMAL,
    /** Thicker letters. */
    BOLD,
    /** Leaning letters. */
    ITALIC,
    /** With a line under the words. */
    UNDERLINE,
    /** With a line through the words. */
    LINE_THROUGH,
    /** In capital letters. */
    UPPERCASE,
    /** In small letters. */
    LOWERCASE,
    /** With a capital letter at the start of each word. */
    CAPITALIZE,
    /** Cut where the space ends. */
    CLIP,
    /** Ended by three dots where the space ends. */
    ELLIPSIS,
    /** With its blanks and its lines kept. */
    PRE,
    /** With its blanks and its lines kept, and more lines where the space ends. */
    PRE_WRAP,
    /** With its lines kept. */
    PRE_LINE,
    /** Long words may be cut. */
    BREAK_WORD,
    /** Any word may be cut. */
    BREAK_ALL,
    /** At the top. */
    TOP,
    /** Half way down. */
    MIDDLE,
    /** At the bottom. */
    BOTTOM,
    /** A plain line. */
    SOLID,
    /** As large as the box. */
    FILL,
    /** As large as the box allows without cutting. */
    CONTAIN,
    /** Large enough to cover the box. */
    COVER,
    /** Again and again. */
    REPEAT,
    /** Once. */
    NO_REPEAT,
    /** Again and again across. */
    REPEAT_X,
    /** Again and again down. */
    REPEAT_Y,
    /** A dot. */
    DISC,
    /** A number. */
    DECIMAL,
    /** For writing. */
    TEXT,
    /** For clicking. */
    POINTER,
    /** The usual pointer. */
    DEFAULT,
    /** For refusing. */
    NOT_ALLOWED,
    /** For holding. */
    GRAB,
    /** Backwards. */
    REVERSE,
    /** Forwards then backwards. */
    ALTERNATE,
    /** Backwards then forwards. */
    ALTERNATE_REVERSE,
    /** Stays as it ends. */
    FORWARDS,
    /** Starts early. */
    BACKWARDS,
    /** Starts early and stays as it ends. */
    BOTH,
    /** Time passes. */
    RUNNING,
    /** Time stands still. */
    PAUSED,
    /** Counting the content only. */
    CONTENT_BOX,
    /** Counting the padding and the border. */
    BORDER_BOX,
    /** Small strokes. */
    DASHED,
    /** Small dots. */
    DOTTED,
    /** Two plain lines. */
    DOUBLE,
    /** Dug in the page. */
    GROOVE,
    /** Out of the page. */
    RIDGE,
    /** With the box dug in the page. */
    INSET,
    /** With the box out of the page. */
    OUTSET,
    /** Row by row, filling the holes. */
    ROW_DENSE,
    /** Column by column, filling the holes. */
    COLUMN_DENSE;

    private static final Map<String, Keyword> NAMES = names();

    /** The keyword written this way. */
    public static Optional<Keyword> named(String word) {
        return Optional.ofNullable(NAMES.get(word));
    }

    /** The word as a style sheet writes it. */
    public String word() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static Map<String, Keyword> names() {
        Map<String, Keyword> names = new HashMap<>();
        for (Keyword keyword : values()) {
            names.put(keyword.word(), keyword);
        }
        names.put("flex-start", START);
        names.put("flex-end", END);
        names.put("break-spaces", PRE_WRAP);
        names.put("anywhere", BREAK_WORD);
        return Map.copyOf(names);
    }
}
