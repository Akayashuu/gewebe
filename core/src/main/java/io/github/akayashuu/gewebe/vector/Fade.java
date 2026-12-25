package io.github.akayashuu.gewebe.vector;

import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.style.Gradient;

/** A shade that goes from colour to colour, along a line or from a circle to another. */
public final class Fade implements Shade {
    private static final int STEPS = 1024;
    private static final double FLAT = 1.0E-9;

    /** What happens past the first and the last colour. */
    public enum Past {
        /** These colours go on. */
        SAME,
        /** The colours start again. */
        AGAIN,
        /** The colours go back. */
        BACK
    }

    /** A circle. */
    public record Ring(Point centre, double radius) {}

    private interface Place {
        double of(double x, double y);
    }

    private final int[] colours = new int[STEPS + 1];
    private final Past past;
    private final Place place;

    private Fade(Gradient colours, Past past, Place place) {
        this.past = past;
        this.place = place;
        for (int step = 0; step <= STEPS; step++) {
            this.colours[step] = colours.at((double) step / STEPS).packed();
        }
    }

    /** Colours along the line between two points. */
    public static Fade along(Gradient colours, Past past, Point from, Point to) {
        double across = to.x() - from.x();
        double down = to.y() - from.y();
        double length = across * across + down * down;
        return new Fade(
                colours,
                past,
                (x, y) ->
                        length < FLAT
                                ? 1
                                : ((x - from.x()) * across + (y - from.y()) * down) / length);
    }

    /** Colours from a circle to another. */
    public static Fade between(Gradient colours, Past past, Ring from, Ring to) {
        double across = to.centre.x() - from.centre.x();
        double down = to.centre.y() - from.centre.y();
        double wider = to.radius - from.radius;
        double flat = across * across + down * down - wider * wider;
        return new Fade(
                colours,
                past,
                (x, y) -> {
                    double right = x - from.centre.x();
                    double under = y - from.centre.y();
                    double half = right * across + under * down + from.radius * wider;
                    double rest = right * right + under * under - from.radius * from.radius;
                    if (Math.abs(flat) < FLAT) {
                        return kept(rest / (2 * half), from.radius, wider);
                    }
                    double root = half * half - flat * rest;
                    if (root < 0) {
                        return Double.NaN;
                    }
                    double one = (half + Math.sqrt(root)) / flat;
                    double other = (half - Math.sqrt(root)) / flat;
                    double most = kept(Math.max(one, other), from.radius, wider);
                    return Double.isNaN(most)
                            ? kept(Math.min(one, other), from.radius, wider)
                            : most;
                });
    }

    @Override
    public int at(double x, double y) {
        double found = place.of(x, y);
        if (Double.isNaN(found)) {
            return 0;
        }
        double share =
                switch (past) {
                    case SAME -> Math.clamp(found, 0, 1);
                    case AGAIN -> found - Math.floor(found);
                    case BACK -> 1 - Math.abs(found - 2 * Math.floor(found / 2) - 1);
                };
        return colours[(int) Math.round(share * STEPS)];
    }

    private static double kept(double share, double radius, double wider) {
        return radius + share * wider >= 0 ? share : Double.NaN;
    }
}
