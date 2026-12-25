package dev.vsk.vitrail.style;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Everything a style sheet can decide about an element. */
public enum Property {
    /** How the element lays its children and sits among its siblings. */
    DISPLAY("inline block flex grid inline-block none"),
    /** Whether the element leaves the flow. */
    POSITION("static relative absolute"),
    /** The distance from the top edge of the parent. */
    TOP(Syntax.LENGTH, "auto"),
    /** The distance from the right edge of the parent. */
    RIGHT(Syntax.LENGTH, "auto"),
    /** The distance from the bottom edge of the parent. */
    BOTTOM(Syntax.LENGTH, "auto"),
    /** The distance from the left edge of the parent. */
    LEFT(Syntax.LENGTH, "auto"),
    /** The width, border included. */
    WIDTH(Syntax.LENGTH, "auto"),
    /** The height, border included. */
    HEIGHT(Syntax.LENGTH, "auto"),
    /** The smallest width. */
    MIN_WIDTH(Syntax.LENGTH, "auto"),
    /** The smallest height. */
    MIN_HEIGHT(Syntax.LENGTH, "auto"),
    /** The largest width. */
    MAX_WIDTH(Syntax.LENGTH, "auto"),
    /** The largest height. */
    MAX_HEIGHT(Syntax.LENGTH, "auto"),
    /** The space above the box. */
    MARGIN_TOP(Syntax.LENGTH, "0"),
    /** The space at the right of the box. */
    MARGIN_RIGHT(Syntax.LENGTH, "0"),
    /** The space under the box. */
    MARGIN_BOTTOM(Syntax.LENGTH, "0"),
    /** The space at the left of the box. */
    MARGIN_LEFT(Syntax.LENGTH, "0"),
    /** The space above the content. */
    PADDING_TOP(Syntax.LENGTH, "0"),
    /** The space at the right of the content. */
    PADDING_RIGHT(Syntax.LENGTH, "0"),
    /** The space under the content. */
    PADDING_BOTTOM(Syntax.LENGTH, "0"),
    /** The space at the left of the content. */
    PADDING_LEFT(Syntax.LENGTH, "0"),
    /** The thickness of the border. */
    BORDER_WIDTH(Syntax.LENGTH, "0"),
    /** The colour of the border. */
    BORDER_COLOR(Syntax.COLOUR, "#000"),
    /** How round the corners are. */
    BORDER_RADIUS(Syntax.LENGTH, "0"),
    /** The axis of a flexible box. */
    FLEX_DIRECTION("row column"),
    /** Whether a flexible box uses several lines. */
    FLEX_WRAP("nowrap wrap"),
    /** The share of the free space the item takes. */
    FLEX_GROW(Syntax.AMOUNT, "0"),
    /** The share of the missing space the item gives back. */
    FLEX_SHRINK(Syntax.AMOUNT, "1"),
    /** The size of the item before sharing. */
    FLEX_BASIS(Syntax.LENGTH, "auto"),
    /** Where the items go along the axis. */
    JUSTIFY_CONTENT("start center end space-between space-around space-evenly"),
    /** Where the items go across the axis. */
    ALIGN_ITEMS("stretch start center end"),
    /** Where this item goes across the axis. */
    ALIGN_SELF("auto stretch start center end"),
    /** The space between rows. */
    ROW_GAP(Syntax.LENGTH, "0"),
    /** The space between columns. */
    COLUMN_GAP(Syntax.LENGTH, "0"),
    /** The columns of a grid. */
    GRID_TEMPLATE_COLUMNS(Syntax.TRACKS, "1fr"),
    /** How many grid columns the item covers. */
    GRID_COLUMN(Syntax.SPAN, "span 1"),
    /** What happens to content larger than the box. */
    OVERFLOW("visible hidden scroll"),
    /** What fills the box. */
    BACKGROUND(Syntax.FILL, "none"),
    /** The colour of the words. */
    COLOR(Syntax.COLOUR, "#000", Reach.CHILDREN),
    /** The height of the letters. */
    FONT_SIZE(Syntax.LENGTH, "9px", Reach.CHILDREN),
    /** The thickness of the letters. */
    FONT_WEIGHT("normal bold", Reach.CHILDREN),
    /** The height of a line, in letters. */
    LINE_HEIGHT(Syntax.AMOUNT, "1.25", Reach.CHILDREN),
    /** Where the words go in their line. */
    TEXT_ALIGN("left center right", Reach.CHILDREN),
    /** Whether words may go to the next line. */
    WHITE_SPACE("normal nowrap", Reach.CHILDREN),
    /** How words that do not fit are cut. */
    TEXT_OVERFLOW("clip ellipsis", Reach.CHILDREN),
    /** The shadow behind the box. */
    BOX_SHADOW(Syntax.SHADOW, "none"),
    /** How much of the element shows, from 0 to 1. */
    OPACITY(Syntax.AMOUNT, "1"),
    /** Which sibling is drawn over the others. */
    Z_INDEX(Syntax.AMOUNT, "0"),
    /** How long a change of style takes, in milliseconds. */
    TRANSITION(Syntax.DURATION, "0ms");

    enum Reach {
        ELEMENT,
        CHILDREN
    }

    private final Syntax syntax;
    private final String words;
    private final Reach reach;

    Property(Syntax syntax, String initial) {
        this(syntax, initial, Reach.ELEMENT);
    }

    Property(Syntax syntax, String initial, Reach reach) {
        this.syntax = syntax;
        this.words = initial;
        this.reach = reach;
    }

    Property(String words) {
        this(Syntax.KEYWORD, words, Reach.ELEMENT);
    }

    Property(String words, Reach reach) {
        this(Syntax.KEYWORD, words, reach);
    }

    static Optional<Property> named(String name) {
        for (Property property : values()) {
            if (property.written().equals(name)) {
                return Optional.of(property);
            }
        }
        return Optional.empty();
    }

    Syntax syntax() {
        return syntax;
    }

    String initial() {
        return syntax == Syntax.KEYWORD ? List.of(words.split(" ")).getFirst() : words;
    }

    boolean inherited() {
        return reach == Reach.CHILDREN;
    }

    boolean accepts(Value value) {
        return !(value instanceof Keyword keyword)
                || List.of(words.split(" ")).contains(keyword.written());
    }

    private String written() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
