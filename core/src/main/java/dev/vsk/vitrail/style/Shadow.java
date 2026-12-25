package dev.vsk.vitrail.style;

/** A soft shape behind a box, moved, blurred and coloured. */
public record Shadow(double right, double down, double blur, Colour colour) implements Value {
    /** No shadow at all. */
    public static final Shadow NONE = new Shadow(0, 0, 0, Colour.CLEAR);

    @Override
    public Value toward(Value goal, double progress) {
        if (!(goal instanceof Shadow other)) {
            return goal;
        }
        return new Shadow(
                right + (other.right - right) * progress,
                down + (other.down - down) * progress,
                blur + (other.blur - blur) * progress,
                colour.mixed(other.colour, progress));
    }
}
