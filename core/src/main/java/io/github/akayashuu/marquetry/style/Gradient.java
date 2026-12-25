package io.github.akayashuu.marquetry.style;

import java.util.ArrayList;
import java.util.List;

/** Colours blending along a line or from a centre, 180 degrees going from top to bottom. */
public record Gradient(Shape shape, double degrees, List<Stop> stops) implements Paint {
    /** How the colours spread. */
    public enum Shape {
        /** Along a line. */
        LINEAR,
        /** From the centre to the edges. */
        RADIAL
    }

    /** A colour and where it stands, from 0 to 1. */
    public record Stop(Colour colour, double at) {}

    /** Copies the stops. */
    public Gradient {
        stops = List.copyOf(stops);
    }

    /** The colour at a place, from 0 to 1. */
    public Colour at(double place) {
        Stop before = stops.getFirst();
        for (Stop stop : stops) {
            if (place <= stop.at) {
                double gap = stop.at - before.at;
                double progress = gap <= 0 ? 1 : (place - before.at) / gap;
                return before.colour.mixed(stop.colour, Math.clamp(progress, 0, 1));
            }
            before = stop;
        }
        return before.colour;
    }

    @Override
    public Value toward(Value goal, double progress) {
        if (!(goal instanceof Gradient other)
                || other.shape != shape
                || other.stops.size() != stops.size()) {
            return progress < Easing.HALFWAY ? this : goal;
        }
        List<Stop> between = new ArrayList<>(stops.size());
        for (int index = 0; index < stops.size(); index++) {
            Stop from = stops.get(index);
            Stop to = other.stops.get(index);
            between.add(
                    new Stop(
                            from.colour.mixed(to.colour, progress),
                            from.at + (to.at - from.at) * progress));
        }
        return new Gradient(shape, degrees + (other.degrees - degrees) * progress, between);
    }
}
