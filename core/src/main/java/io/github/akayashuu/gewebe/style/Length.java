package io.github.akayashuu.gewebe.style;

import java.util.List;

/** A distance, some of which may depend on the space around. */
public sealed interface Length extends Value {

    /** Pixels and a share of the space around. */
    record Linear(double pixels, double share) implements Length {
        /** A distance the layout chooses. */
        public static final Length AUTO = new Linear(Double.NaN, 0);

        /** No distance. */
        public static final Length ZERO = new Linear(0, 0);
    }

    /** Several distances added together. */
    record Sum(List<Length> parts) implements Length {
        /** Copies the parts. */
        public Sum {
            parts = List.copyOf(parts);
        }
    }

    /** The smallest or the largest of several distances. */
    record Extreme(Pick pick, List<Length> choices) implements Length {
        /** Copies the choices. */
        public Extreme {
            choices = List.copyOf(choices);
        }
    }

    /** Which of several distances wins. */
    enum Pick {
        /** The smallest one. */
        SMALLEST,
        /** The largest one. */
        LARGEST
    }

    /** A distance in pixels. */
    static Length pixels(double pixels) {
        return new Linear(pixels, 0);
    }

    /** The distance in pixels, not a number when automatic or when it needs an unknown space. */
    default double within(double space) {
        return switch (this) {
            case Linear linear ->
                    linear.share == 0 ? linear.pixels : linear.pixels + linear.share * space;
            case Sum sum -> sum.parts.stream().mapToDouble(part -> part.within(space)).sum();
            case Extreme extreme -> {
                var choices = extreme.choices.stream().mapToDouble(one -> one.within(space));
                yield switch (extreme.pick) {
                    case SMALLEST -> choices.min().orElse(0);
                    case LARGEST -> choices.max().orElse(0);
                };
            }
        };
    }

    /** The distance in pixels, or another one when it is automatic or unknown. */
    default double within(double space, double otherwise) {
        double distance = within(space);
        return Double.isNaN(distance) ? otherwise : distance;
    }

    /** Whether the layout chooses the distance. */
    default boolean automatic() {
        return this instanceof Linear linear && Double.isNaN(linear.pixels) && linear.share == 0;
    }

    /** Whether the distance changes with the space around. */
    default boolean relative() {
        return switch (this) {
            case Linear linear -> linear.share != 0;
            case Sum sum -> sum.parts.stream().anyMatch(Length::relative);
            case Extreme extreme -> extreme.choices.stream().anyMatch(Length::relative);
        };
    }

    /** The distance multiplied. */
    default Length times(double factor) {
        return switch (this) {
            case Linear linear -> new Linear(linear.pixels * factor, linear.share * factor);
            case Sum sum -> new Sum(sum.parts.stream().map(part -> part.times(factor)).toList());
            case Extreme extreme -> {
                List<Length> choices =
                        extreme.choices.stream().map(one -> one.times(factor)).toList();
                yield new Extreme(factor < 0 ? opposite(extreme.pick) : extreme.pick, choices);
            }
        };
    }

    /** Both distances together. */
    default Length plus(Length other) {
        if (this instanceof Linear one && other instanceof Linear two) {
            return new Linear(one.pixels + two.pixels, one.share + two.share);
        }
        return new Sum(List.of(this, other));
    }

    @Override
    default Value toward(Value goal, double progress) {
        if (!(goal instanceof Length other) || automatic() || other.automatic()) {
            return goal;
        }
        return progress >= 1 ? goal : times(1 - progress).plus(other.times(progress));
    }

    private static Pick opposite(Pick pick) {
        return pick == Pick.SMALLEST ? Pick.LARGEST : Pick.SMALLEST;
    }
}
