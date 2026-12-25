package io.github.akayashuu.gewebe.style;

import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Size;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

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

    private static final List<Property> LINES =
            List.of(
                    Property.BORDER_TOP_STYLE,
                    Property.BORDER_RIGHT_STYLE,
                    Property.BORDER_BOTTOM_STYLE,
                    Property.BORDER_LEFT_STYLE);

    private final Map<Property, Value> values;
    private @Nullable Sides margin;
    private @Nullable Sides padding;
    private @Nullable Edges border;
    private @Nullable Font font;
    private double line = Double.NaN;

    private Style(Map<Property, Value> values) {
        this.values = values;
    }

    private record Sides(List<Length> lengths, Edges fixed, boolean loose) {
        static Sides of(List<Length> lengths) {
            return new Sides(lengths, at(lengths, 0), lengths.stream().anyMatch(Length::relative));
        }

        Edges in(double space) {
            return loose ? at(lengths, space) : fixed;
        }

        private static Edges at(List<Length> lengths, double space) {
            int side = 0;
            return new Edges(
                    lengths.get(side++).within(space, 0),
                    lengths.get(side++).within(space, 0),
                    lengths.get(side++).within(space, 0),
                    lengths.get(side).within(space, 0));
        }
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
        Font known = font;
        if (known == null) {
            known = letters();
            font = known;
        }
        return known;
    }

    private Font letters() {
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
        double known = line;
        if (Double.isNaN(known)) {
            known = tallness();
            line = known;
        }
        return known;
    }

    private double tallness() {
        double letters = length(Property.FONT_SIZE).within(0);
        return switch (value(Property.LINE_HEIGHT)) {
            case Amount times -> times.value() * letters;
            case Length height -> height.within(letters);
            default -> NORMAL_LINE * letters;
        };
    }

    /** The margins, an automatic one counting for nothing. */
    public Edges margin(double space) {
        return margins().in(space);
    }

    /** The space between the border and the content. */
    public Edges padding(double space) {
        return paddings().in(space);
    }

    /** The thickness of the border on each side. */
    public Edges border() {
        Edges known = border;
        if (known == null) {
            known = new Edges(lined(0), lined(1), lined(2), lined(LINES.size() - 1));
            border = known;
        }
        return known;
    }

    private double lined(int side) {
        Keyword line = keyword(LINES.get(side));
        boolean drawn = line != Keyword.NONE && line != Keyword.HIDDEN;
        return drawn ? length(BORDER.get(side)).within(0, 0) : 0;
    }

    /** The thickness of the line around the border. */
    public double outline() {
        return keyword(Property.OUTLINE_STYLE) == Keyword.NONE
                ? 0
                : length(Property.OUTLINE_WIDTH).within(0, 0);
    }

    /** Whether the written sizes count the padding and the border. */
    public boolean whole() {
        return keyword(Property.BOX_SIZING) == Keyword.BORDER_BOX;
    }

    /** The border and the padding together. */
    public Edges inset(double space) {
        return padding(space).plus(border());
    }

    /** Whether the margins or the padding change with the space around. */
    public boolean stretchy() {
        return elastic() || margins().loose;
    }

    /** Whether the padding changes with the space around. */
    public boolean elastic() {
        return paddings().loose;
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

    private Sides margins() {
        Sides known = margin;
        if (known == null) {
            known = sides(MARGIN);
            margin = known;
        }
        return known;
    }

    private Sides paddings() {
        Sides known = padding;
        if (known == null) {
            known = sides(PADDING);
            padding = known;
        }
        return known;
    }

    private Sides sides(List<Property> sides) {
        return Sides.of(sides.stream().map(this::length).toList());
    }
}
