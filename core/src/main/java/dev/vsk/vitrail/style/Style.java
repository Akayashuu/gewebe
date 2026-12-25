package dev.vsk.vitrail.style;

import dev.vsk.vitrail.geometry.Edges;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.source.SyntaxException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** The value of every property of one element. */
public final class Style {
    private static final Map<Property, Value> INITIAL = initials();

    private final Map<Property, Value> values;

    private Style(Map<Property, Value> values) {
        this.values = values;
    }

    static Style of(Map<Property, Value> values) {
        return new Style(new EnumMap<>(values));
    }

    /** The style of an element nothing was written about. */
    public static Style initial() {
        return new Style(new EnumMap<>(Property.class));
    }

    /** The value of a property, as it was read. */
    public Value value(Property property) {
        Value own = values.get(property);
        return own == null ? Objects.requireNonNull(INITIAL.get(property)) : own;
    }

    /** The value of a property that holds a distance. */
    public Length length(Property property) {
        return as(Length.class, property);
    }

    /** The value of a property that holds a number. */
    public double amount(Property property) {
        return as(Amount.class, property).value();
    }

    /** The value of a property that holds a colour. */
    public Colour colour(Property property) {
        return as(Colour.class, property);
    }

    /** The value of a property that holds a word. */
    public Keyword keyword(Property property) {
        return as(Keyword.class, property);
    }

    /** The shadow behind the box. */
    public Shadow shadow() {
        return as(Shadow.class, Property.BOX_SHADOW);
    }

    /** The columns of a grid. */
    public Tracks tracks() {
        return as(Tracks.class, Property.GRID_TEMPLATE_COLUMNS);
    }

    /** The letters the words are written with. */
    public Font font() {
        return new Font(length(Property.FONT_SIZE).pixels(), keyword(Property.FONT_WEIGHT));
    }

    /** The margins, an automatic one counting for nothing. */
    public Edges margin(double space) {
        return new Edges(
                length(Property.MARGIN_TOP).within(space, 0),
                length(Property.MARGIN_RIGHT).within(space, 0),
                length(Property.MARGIN_BOTTOM).within(space, 0),
                length(Property.MARGIN_LEFT).within(space, 0));
    }

    /** The border and the padding together. */
    public Edges inset(double space) {
        Edges padding =
                new Edges(
                        length(Property.PADDING_TOP).within(space, 0),
                        length(Property.PADDING_RIGHT).within(space, 0),
                        length(Property.PADDING_BOTTOM).within(space, 0),
                        length(Property.PADDING_LEFT).within(space, 0));
        return padding.plus(border());
    }

    /** The thickness of the border on each side. */
    public Edges border() {
        return Edges.all(length(Property.BORDER_WIDTH).within(0, 0));
    }

    /** The style part of the way to another one. */
    public Style toward(Style goal, double progress) {
        Map<Property, Value> between = new EnumMap<>(goal.values);
        for (Property property : Property.values()) {
            Value from = value(property);
            Value to = goal.value(property);
            if (!from.equals(to)) {
                between.put(property, from.toward(to, progress));
            }
        }
        return new Style(between);
    }

    /** Whether both styles look the same. */
    public boolean same(Style other) {
        for (Property property : Property.values()) {
            if (!value(property).equals(other.value(property))) {
                return false;
            }
        }
        return true;
    }

    private <T extends Value> T as(Class<T> kind, Property property) {
        return kind.cast(value(property));
    }

    private static Map<Property, Value> initials() {
        Scale plain = new Scale(1, new Size(0, 0));
        Map<Property, Value> initials = new EnumMap<>(Property.class);
        for (Property property : Property.values()) {
            try {
                initials.put(property, Stylesheet.value(property, property.initial(), plain));
            } catch (SyntaxException wrong) {
                throw new IllegalStateException(property.name(), wrong);
            }
        }
        return initials;
    }
}
