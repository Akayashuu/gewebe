package io.github.akayashuu.marquetry.style;

import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.geometry.Size;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** The value of every property of one element. */
public final class Style {
    private static final double NORMAL_LINE = 1.25;
    private static final List<Property> MARGIN =
            List.of(
                    Property.MARGIN_TOP,
                    Property.MARGIN_RIGHT,
                    Property.MARGIN_BOTTOM,
                    Property.MARGIN_LEFT);
    private static final List<Property> PADDING =
            List.of(
                    Property.PADDING_TOP,
                    Property.PADDING_RIGHT,
                    Property.PADDING_BOTTOM,
                    Property.PADDING_LEFT);
    private static final List<Property> BORDER =
            List.of(
                    Property.BORDER_TOP_WIDTH,
                    Property.BORDER_RIGHT_WIDTH,
                    Property.BORDER_BOTTOM_WIDTH,
                    Property.BORDER_LEFT_WIDTH);

    private final Map<Property, Value> values;

    private Style(Map<Property, Value> values) {
        this.values = values;
    }

    /** A style with these values, one for each property. */
    public static Style of(Map<Property, Value> values) {
        return new Style(new EnumMap<>(values));
    }

    /** The value of a property, as it was read. */
    public Value value(Property property) {
        return Objects.requireNonNull(values.get(property));
    }

    /** The value of a property that holds a distance. */
    public Length length(Property property) {
        return as(Length.class, property);
    }

    /** The value of a property that holds a number. */
    public double amount(Property property) {
        return as(Amount.class, property).value();
    }

    /** The value of a property that holds a colour, the one of the words when none is written. */
    public Colour colour(Property property) {
        return value(property) instanceof Colour colour ? colour : as(Colour.class, Property.COLOR);
    }

    /** The value of a property that holds a word. */
    public Keyword keyword(Property property) {
        return as(Keyword.class, property);
    }

    /** The value of a property, which must be of this kind. */
    public <T extends Value> T as(Class<T> kind, Property property) {
        return kind.cast(value(property));
    }

    /** The letters the words are written with. */
    public Font font() {
        return new Font(
                as(Words.class, Property.FONT_FAMILY).text(),
                length(Property.FONT_SIZE).within(0),
                keyword(Property.FONT_WEIGHT) == Keyword.BOLD
                        ? Font.Weight.BOLD
                        : Font.Weight.NORMAL,
                keyword(Property.FONT_STYLE) == Keyword.ITALIC
                        ? Font.Slant.ITALIC
                        : Font.Slant.UPRIGHT);
    }

    /** The height of a line of words. */
    public double lineHeight() {
        double letters = length(Property.FONT_SIZE).within(0);
        return switch (value(Property.LINE_HEIGHT)) {
            case Amount times -> times.value() * letters;
            case Length height -> height.within(letters);
            default -> NORMAL_LINE * letters;
        };
    }

    /** The margins, an automatic one counting for nothing. */
    public Edges margin(double space) {
        return edges(space, MARGIN);
    }

    /** The space between the border and the content. */
    public Edges padding(double space) {
        return edges(space, PADDING);
    }

    /** The thickness of the border on each side. */
    public Edges border() {
        return edges(0, BORDER);
    }

    /** The border and the padding together. */
    public Edges inset(double space) {
        return padding(space).plus(border());
    }

    /** How round the corners are for a box of this size. */
    public Corners corners(Size size) {
        double width = size.width();
        return new Corners(
                        length(Property.BORDER_TOP_LEFT_RADIUS).within(width, 0),
                        length(Property.BORDER_TOP_RIGHT_RADIUS).within(width, 0),
                        length(Property.BORDER_BOTTOM_RIGHT_RADIUS).within(width, 0),
                        length(Property.BORDER_BOTTOM_LEFT_RADIUS).within(width, 0))
                .fitting(width, size.height());
    }

    /** Whether what goes past the box is hidden. */
    public boolean cuts() {
        return keyword(Property.OVERFLOW_X) != Keyword.VISIBLE
                || keyword(Property.OVERFLOW_Y) != Keyword.VISIBLE;
    }

    /** Whether the element leaves the flow of its siblings. */
    public boolean leaves() {
        Keyword position = keyword(Property.POSITION);
        return position == Keyword.ABSOLUTE || position == Keyword.FIXED;
    }

    /** The same style with some values replaced. */
    public Style with(Map<Property, Value> changes) {
        if (changes.isEmpty()) {
            return this;
        }
        Map<Property, Value> changed = new EnumMap<>(values);
        changed.putAll(changes);
        return new Style(changed);
    }

    private Edges edges(double space, List<Property> sides) {
        double[] sizes =
                sides.stream().mapToDouble(side -> length(side).within(space, 0)).toArray();
        int side = 0;
        return new Edges(sizes[side++], sizes[side++], sizes[side++], sizes[side]);
    }
}
