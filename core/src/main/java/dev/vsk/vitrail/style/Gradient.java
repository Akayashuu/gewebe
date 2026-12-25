package dev.vsk.vitrail.style;

/** Two colours blending along an angle, 180 degrees going from top to bottom. */
public record Gradient(double degrees, Colour from, Colour to) implements Value {
    @Override
    public Value toward(Value goal, double progress) {
        return switch (goal) {
            case Gradient other ->
                    new Gradient(
                            degrees + (other.degrees - degrees) * progress,
                            from.mixed(other.from, progress),
                            to.mixed(other.to, progress));
            case Colour flat ->
                    new Gradient(degrees, from.mixed(flat, progress), to.mixed(flat, progress));
            default -> goal;
        };
    }
}
