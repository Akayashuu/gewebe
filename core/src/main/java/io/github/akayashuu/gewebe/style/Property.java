package io.github.akayashuu.gewebe.style;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Everything a style sheet can decide about an element. */
public enum Property {
    /** How the element lays its children and sits among its siblings. */
    DISPLAY(
            "inline block flex grid table table-row-group table-row table-cell list-item"
                    + " inline-block inline-flex inline-grid none"),
    /** Whether the element leaves the flow. */
    POSITION("static relative absolute fixed sticky"),
    /** The distance from the top edge of the parent. */
    TOP(Syntax.LENGTH, "auto"),
    /** The distance from the right edge of the parent. */
    RIGHT(Syntax.LENGTH, "auto"),
    /** The distance from the bottom edge of the parent. */
    BOTTOM(Syntax.LENGTH, "auto"),
    /** The distance from the left edge of the parent. */
    LEFT(Syntax.LENGTH, "auto"),
    /** The width. */
    WIDTH(Syntax.LENGTH, "auto"),
    /** The height. */
    HEIGHT(Syntax.LENGTH, "auto"),
    /** Whether the written sizes count the padding and the border. */
    BOX_SIZING("content-box border-box"),
    /** The smallest width. */
    MIN_WIDTH(Syntax.LENGTH, "auto"),
    /** The smallest height. */
    MIN_HEIGHT(Syntax.LENGTH, "auto"),
    /** The largest width. */
    MAX_WIDTH(Syntax.LENGTH, "auto"),
    /** The largest height. */
    MAX_HEIGHT(Syntax.LENGTH, "auto"),
    /** The width divided by the height, or 0 when free. */
    ASPECT_RATIO(Syntax.RATIO, "auto"),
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
    /** The thickness of the top border. */
    BORDER_TOP_WIDTH(Syntax.LENGTH, "3px"),
    /** The thickness of the right border. */
    BORDER_RIGHT_WIDTH(Syntax.LENGTH, "3px"),
    /** The thickness of the bottom border. */
    BORDER_BOTTOM_WIDTH(Syntax.LENGTH, "3px"),
    /** The thickness of the left border. */
    BORDER_LEFT_WIDTH(Syntax.LENGTH, "3px"),
    /** The kind of line of the top border. */
    BORDER_TOP_STYLE("none hidden solid dashed dotted double groove ridge inset outset"),
    /** The kind of line of the right border. */
    BORDER_RIGHT_STYLE("none hidden solid dashed dotted double groove ridge inset outset"),
    /** The kind of line of the bottom border. */
    BORDER_BOTTOM_STYLE("none hidden solid dashed dotted double groove ridge inset outset"),
    /** The kind of line of the left border. */
    BORDER_LEFT_STYLE("none hidden solid dashed dotted double groove ridge inset outset"),
    /** The colour of the top border. */
    BORDER_TOP_COLOR(Syntax.COLOUR, "currentcolor"),
    /** The colour of the right border. */
    BORDER_RIGHT_COLOR(Syntax.COLOUR, "currentcolor"),
    /** The colour of the bottom border. */
    BORDER_BOTTOM_COLOR(Syntax.COLOUR, "currentcolor"),
    /** The colour of the left border. */
    BORDER_LEFT_COLOR(Syntax.COLOUR, "currentcolor"),
    /** How round the top left corner is. */
    BORDER_TOP_LEFT_RADIUS(Syntax.LENGTH, "0"),
    /** How round the top right corner is. */
    BORDER_TOP_RIGHT_RADIUS(Syntax.LENGTH, "0"),
    /** How round the bottom right corner is. */
    BORDER_BOTTOM_RIGHT_RADIUS(Syntax.LENGTH, "0"),
    /** How round the bottom left corner is. */
    BORDER_BOTTOM_LEFT_RADIUS(Syntax.LENGTH, "0"),
    /** The thickness of the line around the border. */
    OUTLINE_WIDTH(Syntax.LENGTH, "3px"),
    /** The kind of line around the border. */
    OUTLINE_STYLE("none solid dashed dotted double groove ridge inset outset auto"),
    /** The colour of the line around the border. */
    OUTLINE_COLOR(Syntax.COLOUR, "currentcolor"),
    /** The space between the border and the line around it. */
    OUTLINE_OFFSET(Syntax.LENGTH, "0"),
    /** The axis of a flexible box. */
    FLEX_DIRECTION("row column row-reverse column-reverse"),
    /** Whether a flexible box uses several lines. */
    FLEX_WRAP("nowrap wrap"),
    /** The share of the free space the item takes. */
    FLEX_GROW(Syntax.AMOUNT, "0"),
    /** The share of the missing space the item gives back. */
    FLEX_SHRINK(Syntax.AMOUNT, "1"),
    /** The size of the item before sharing. */
    FLEX_BASIS(Syntax.LENGTH, "auto"),
    /** The rank of the item among its siblings. */
    ORDER(Syntax.AMOUNT, "0"),
    /** Where the items go along the axis. */
    JUSTIFY_CONTENT("normal start center end left right space-between space-around space-evenly"),
    /** Where the lines go across the axis. */
    ALIGN_CONTENT("normal stretch start center end space-between space-around space-evenly"),
    /** Where the items go across the axis. */
    ALIGN_ITEMS("stretch normal start center end baseline"),
    /** Where this item goes across the axis. */
    ALIGN_SELF("auto stretch normal start center end baseline"),
    /** Where grid items go in their columns. */
    JUSTIFY_ITEMS("stretch normal start center end"),
    /** Where this grid item goes in its columns. */
    JUSTIFY_SELF("auto stretch normal start center end"),
    /** The space between rows. */
    ROW_GAP(Syntax.LENGTH, "0"),
    /** The space between columns. */
    COLUMN_GAP(Syntax.LENGTH, "0"),
    /** The columns of a grid. */
    GRID_TEMPLATE_COLUMNS(Syntax.TRACKS, "none"),
    /** The rows of a grid. */
    GRID_TEMPLATE_ROWS(Syntax.TRACKS, "none"),
    /** The rows of a grid nothing was written about. */
    GRID_AUTO_ROWS(Syntax.TRACKS, "auto"),
    /** The columns of a grid nothing was written about. */
    GRID_AUTO_COLUMNS(Syntax.TRACKS, "auto"),
    /** The names of the parts of a grid. */
    GRID_TEMPLATE_AREAS(Syntax.AREAS, "none"),
    /** Which way the items of a grid follow each other. */
    GRID_AUTO_FLOW("row column row-dense column-dense"),
    /** The column line the item starts from. */
    GRID_COLUMN_START(Syntax.PLACEMENT, "auto"),
    /** The column line the item goes to. */
    GRID_COLUMN_END(Syntax.PLACEMENT, "auto"),
    /** The row line the item starts from. */
    GRID_ROW_START(Syntax.PLACEMENT, "auto"),
    /** The row line the item goes to. */
    GRID_ROW_END(Syntax.PLACEMENT, "auto"),
    /** What happens to content too wide for the box. */
    OVERFLOW_X("visible hidden scroll auto clip"),
    /** What happens to content too tall for the box. */
    OVERFLOW_Y("visible hidden scroll auto clip"),
    /** The colour that fills the box. */
    BACKGROUND_COLOR(Syntax.COLOUR, "transparent"),
    /** The gradients and the images behind the content. */
    BACKGROUND_IMAGE(Syntax.IMAGES, "none"),
    /** How large each image is. */
    BACKGROUND_SIZE(Syntax.SIZES, "auto"),
    /** Where each image starts. */
    BACKGROUND_POSITION(Syntax.PLACES, "0% 0%"),
    /** Whether each image is laid again and again. */
    BACKGROUND_REPEAT(Syntax.REPEATS, "repeat"),
    /** How an image fills its own box. */
    OBJECT_FIT("fill contain cover none"),
    /** The colour of the words. */
    COLOR(Syntax.COLOUR, "black", Reach.CHILDREN),
    /** The name of the letters. */
    FONT_FAMILY(Syntax.FAMILY, "default", Reach.CHILDREN),
    /** The height of the letters. */
    FONT_SIZE(Syntax.LENGTH, "9px", Reach.CHILDREN),
    /** The thickness of the letters. */
    FONT_WEIGHT(Syntax.WEIGHT, "normal", Reach.CHILDREN),
    /** Whether the letters lean. */
    FONT_STYLE("normal italic", Reach.CHILDREN),
    /** The height of a line, a plain number counting in letters. */
    LINE_HEIGHT(Syntax.LINE, "normal", Reach.CHILDREN),
    /** The space added between letters. */
    LETTER_SPACING(Syntax.LENGTH, "0", Reach.CHILDREN),
    /** Where the words go in their line. */
    TEXT_ALIGN("left start center right end", Reach.CHILDREN),
    /** Whether the words change case. */
    TEXT_TRANSFORM("none uppercase lowercase capitalize", Reach.CHILDREN),
    /** The line drawn with the words. */
    TEXT_DECORATION("none underline line-through", Reach.CHILDREN),
    /** The shadows of the words. */
    TEXT_SHADOW(Syntax.SHADOW, "none", Reach.CHILDREN),
    /** How words that do not fit are cut. */
    TEXT_OVERFLOW("clip ellipsis", Reach.CHILDREN),
    /** What happens to blanks and ends of lines. */
    WHITE_SPACE("normal nowrap pre pre-wrap pre-line", Reach.CHILDREN),
    /** Whether a word too long for its line is cut. */
    OVERFLOW_WRAP("normal break-word break-all", Reach.CHILDREN),
    /** Where a box goes in its line. */
    VERTICAL_ALIGN("baseline middle top bottom"),
    /** Whether the cells of a table share their borders. */
    BORDER_COLLAPSE("separate collapse", Reach.CHILDREN),
    /** Whether the content decides the width of the columns of a table. */
    TABLE_LAYOUT("auto fixed"),
    /** The mark before a list item. */
    LIST_STYLE_TYPE("disc decimal none", Reach.CHILDREN),
    /** The shadows behind the box. */
    BOX_SHADOW(Syntax.SHADOW, "none"),
    /** How much of the element shows, from 0 to 1. */
    OPACITY(Syntax.AMOUNT, "1"),
    /** Whether the element is drawn, its place kept. */
    VISIBILITY("visible hidden", Reach.CHILDREN),
    /** Whether the pointer sees the element. */
    POINTER_EVENTS("auto none", Reach.CHILDREN),
    /** What fills a shape. */
    FILL(Syntax.INK, "black", Reach.CHILDREN),
    /** How strong the inside of a shape is. */
    FILL_OPACITY(Syntax.AMOUNT, "1", Reach.CHILDREN),
    /** Which parts of a shape are inside. */
    FILL_RULE("nonzero evenodd", Reach.CHILDREN),
    /** Which parts of a cutting shape are inside. */
    CLIP_RULE("nonzero evenodd", Reach.CHILDREN),
    /** What draws the line around a shape. */
    STROKE(Syntax.INK, "none", Reach.CHILDREN),
    /** How thick this line is. */
    STROKE_WIDTH(Syntax.MEASURE, "1", Reach.CHILDREN),
    /** How strong this line is. */
    STROKE_OPACITY(Syntax.AMOUNT, "1", Reach.CHILDREN),
    /** How this line ends. */
    STROKE_LINECAP("butt round square", Reach.CHILDREN),
    /** How this line turns. */
    STROKE_LINEJOIN("miter round bevel", Reach.CHILDREN),
    /** How far a sharp corner can go. */
    STROKE_MITERLIMIT(Syntax.AMOUNT, "4", Reach.CHILDREN),
    /** The dashes of this line. */
    STROKE_DASHARRAY(Syntax.DASHES, "none", Reach.CHILDREN),
    /** Where in the dashes the line starts. */
    STROKE_DASHOFFSET(Syntax.MEASURE, "0", Reach.CHILDREN),
    /** The colour of a gradient at a place. */
    STOP_COLOR(Syntax.COLOUR, "black"),
    /** How strong this colour is. */
    STOP_OPACITY(Syntax.AMOUNT, "1"),
    /** The shape that cuts another one. */
    CLIP_PATH(Syntax.INK, "none"),
    /** Which part of the words is at their place. */
    TEXT_ANCHOR("start middle end", Reach.CHILDREN),
    /** The look of the pointer over the element. */
    CURSOR("auto default pointer text not-allowed grab", Reach.CHILDREN),
    /** Whether the words can be selected. */
    USER_SELECT("auto text none all contain", Reach.CHILDREN),
    /** The colour of the mark where typed letters go. */
    CARET_COLOR(Syntax.COLOUR, "currentcolor", Reach.CHILDREN),
    /** The colour of ticks, sliders and progress. */
    ACCENT_COLOR(Syntax.COLOUR, "#4a90ff", Reach.CHILDREN),
    /** Which sibling is drawn over the others. */
    Z_INDEX(Syntax.AMOUNT, "0"),
    /** Moves, turns and scales the box once placed. */
    TRANSFORM(Syntax.TRANSFORM, "none"),
    /** The point a transformation leaves in place, across. */
    TRANSFORM_ORIGIN(Syntax.LENGTH, "50%"),
    /** The point a transformation leaves in place, down. */
    TRANSFORM_ORIGIN_Y(Syntax.LENGTH, "50%"),
    /** Which changes of style take time. */
    TRANSITION(Syntax.TRANSITION, "none"),
    /** The key frames the element plays. */
    ANIMATION(Syntax.ANIMATION, "none"),
    /** The words written before or after the element. */
    CONTENT(Syntax.CONTENT, "none");

    private static final Map<String, Property> NAMES = names();

    private enum Reach {
        ELEMENT,
        CHILDREN
    }

    private final Syntax syntax;
    private final String words;
    private final Reach reach;

    Property(String words) {
        this(Syntax.KEYWORD, words, Reach.ELEMENT);
    }

    Property(String words, Reach reach) {
        this(Syntax.KEYWORD, words, reach);
    }

    Property(Syntax syntax, String initial) {
        this(syntax, initial, Reach.ELEMENT);
    }

    Property(Syntax syntax, String words, Reach reach) {
        this.syntax = syntax;
        this.words = words;
        this.reach = reach;
    }

    /** The property written this way. */
    public static Optional<Property> named(String name) {
        return Optional.ofNullable(NAMES.get(name));
    }

    /** The property as a style sheet writes it. */
    public String word() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /** How the value is written. */
    public Syntax syntax() {
        return syntax;
    }

    /** The value of an element nothing was written about, as a style sheet writes it. */
    public String initial() {
        return syntax == Syntax.KEYWORD ? choices().getFirst() : words;
    }

    /** Whether children receive the value when nothing was written about them. */
    public boolean inherited() {
        return reach == Reach.CHILDREN;
    }

    /** Whether the value means something for this property. */
    public boolean accepts(Value value) {
        return syntax != Syntax.KEYWORD
                || (value instanceof Keyword keyword && choices().contains(keyword.word()));
    }

    private List<String> choices() {
        return List.of(words.split(" ", -1));
    }

    private static Map<String, Property> names() {
        Map<String, Property> names = new HashMap<>();
        for (Property property : values()) {
            names.put(property.word(), property);
        }
        names.put("word-wrap", OVERFLOW_WRAP);
        names.put("word-break", OVERFLOW_WRAP);
        names.put("text-decoration-line", TEXT_DECORATION);
        return Map.copyOf(names);
    }
}
