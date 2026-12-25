package io.github.akayashuu.gewebe.style;

/** Two distances, across then down. */
public record Pair(Length across, Length down) implements Value {
    /** Half way both ways. */
    public static final Pair MIDDLE = shares(1.0 / 2, 1.0 / 2);

    /** Two shares of the space around, from 0 to 1. */
    public static Pair shares(double across, double down) {
        return new Pair(new Length.Linear(0, across), new Length.Linear(0, down));
    }

    @Override
    public Value toward(Value goal, double progress) {
        return goal instanceof Pair other
                ? new Pair(mixed(across, other.across, progress), mixed(down, other.down, progress))
                : Value.super.toward(goal, progress);
    }

    private static Length mixed(Length from, Length to, double progress) {
        return from.toward(to, progress) instanceof Length length ? length : to;
    }
}
