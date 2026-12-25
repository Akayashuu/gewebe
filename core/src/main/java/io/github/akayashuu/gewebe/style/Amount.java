package io.github.akayashuu.gewebe.style;

/** A plain number. */
public record Amount(double value) implements Value {
    @Override
    public Value toward(Value goal, double progress) {
        return goal instanceof Amount other
                ? new Amount(value + (other.value - value) * progress)
                : goal;
    }
}
