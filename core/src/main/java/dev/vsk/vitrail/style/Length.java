package dev.vsk.vitrail.style;

/** A distance made of pixels and of a share of the space around, not a number when automatic. */
public record Length(double pixels, double share) implements Value {
    /** A distance the layout chooses. */
    public static final Length AUTO = new Length(Double.NaN, 0);

    /** No distance. */
    public static final Length ZERO = new Length(0, 0);

    /** A distance in pixels. */
    public static Length pixels(double pixels) {
        return new Length(pixels, 0);
    }

    /** The distance in pixels, not a number when automatic or when it needs an unknown space. */
    public double within(double space) {
        return share == 0 ? pixels : pixels + share * space;
    }

    /** The distance in pixels, or another one when it is automatic or unknown. */
    public double within(double space, double otherwise) {
        double distance = within(space);
        return Double.isNaN(distance) ? otherwise : distance;
    }

    /** Whether the layout chooses the distance. */
    public boolean automatic() {
        return Double.isNaN(pixels);
    }

    @Override
    public Value toward(Value goal, double progress) {
        if (!(goal instanceof Length other) || automatic() || other.automatic()) {
            return goal;
        }
        return new Length(
                pixels + (other.pixels - pixels) * progress,
                share + (other.share - share) * progress);
    }
}
