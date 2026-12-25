package io.github.akayashuu.gewebe.style;

import io.github.akayashuu.gewebe.geometry.Size;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Colours blending along a line or from a centre, 180 degrees going from top to bottom. */
public record Gradient(Shape shape, double degrees, List<Stop> stops, @Nullable Reach reach)
        implements Paint {
    /** How the colours spread. */
    public enum Shape {
        /** Along a line. */
        LINEAR,
        /** From the centre to the edges. */
        RADIAL
    }

    /** A colour and where it stands, from 0 to 1. */
    public record Stop(Colour colour, double at) {}

    /** The centre of a round gradient from the corner of the box, and how far it goes. */
    public record Reach(double x, double y, double across, double down) {}

    /** Colours that spread over the whole box. */
    public Gradient(Shape shape, double degrees, List<Stop> stops) {
        this(shape, degrees, stops, null);
    }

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

    /** Where the colours of a round gradient start and end, in a box of this size. */
    public Reach reach(Size size) {
        Reach written = reach;
        return written != null
                ? written
                : new Reach(
                        size.width() / 2,
                        size.height() / 2,
                        size.width() / Math.sqrt(2),
                        size.height() / Math.sqrt(2));
    }
}
