package io.github.akayashuu.gewebe.style;

import io.github.akayashuu.gewebe.geometry.Size;
import java.util.ArrayList;
import java.util.List;

/** A gradient as it is written, some of its distances depending on the box. */
public record Blend(double degrees, List<Mark> marks, Flow flow, Round round) implements Value {
    private static final double UPRIGHT = 90;
    private static final int MOST = 512;

    /** A colour and where it stands, wherever there is room when automatic. */
    public record Mark(Colour colour, Length at) {}

    /** What happens past the last colour. */
    public enum Flow {
        /** The last colour goes on. */
        ONCE,
        /** The colours start again. */
        AGAIN
    }

    /** How far a round gradient goes. */
    public enum Extent {
        /** Not round. */
        NONE,
        /** To the closest side. */
        CLOSEST_SIDE,
        /** To the closest corner. */
        CLOSEST_CORNER,
        /** To the farthest side. */
        FARTHEST_SIDE,
        /** To the farthest corner. */
        FARTHEST_CORNER
    }

    /** Whether both ways go as far. */
    public enum Form {
        /** Both ways alike. */
        CIRCLE,
        /** As the box is. */
        ELLIPSE
    }

    /** The shape of a round gradient, its written distances being automatic when not given. */
    public record Round(Form form, Extent extent, Pair radii, Pair centre) {
        /** A gradient along a line. */
        public static final Round NONE =
                new Round(Form.ELLIPSE, Extent.NONE, Pair.MIDDLE, Pair.MIDDLE);

        private Gradient.Reach on(Size size) {
            double x = centre.across().within(size.width(), 0);
            double y = centre.down().within(size.height(), 0);
            double nearX = Math.min(Math.abs(x), Math.abs(size.width() - x));
            double nearY = Math.min(Math.abs(y), Math.abs(size.height() - y));
            double farX = Math.max(Math.abs(x), Math.abs(size.width() - x));
            double farY = Math.max(Math.abs(y), Math.abs(size.height() - y));
            if (!radii.across().automatic()) {
                double across = radii.across().within(size.width(), 0);
                return new Gradient.Reach(x, y, across, radii.down().within(size.height(), across));
            }
            boolean circle = form == Form.CIRCLE;
            double root = circle ? 1 : Math.sqrt(2);
            return switch (extent) {
                case CLOSEST_SIDE ->
                        circle
                                ? even(x, y, Math.min(nearX, nearY))
                                : new Gradient.Reach(x, y, nearX, nearY);
                case FARTHEST_SIDE ->
                        circle
                                ? even(x, y, Math.max(farX, farY))
                                : new Gradient.Reach(x, y, farX, farY);
                case CLOSEST_CORNER ->
                        circle
                                ? even(x, y, Math.hypot(nearX, nearY))
                                : new Gradient.Reach(x, y, nearX * root, nearY * root);
                case NONE, FARTHEST_CORNER ->
                        circle
                                ? even(x, y, Math.hypot(farX, farY))
                                : new Gradient.Reach(x, y, farX * root, farY * root);
            };
        }

        private static Gradient.Reach even(double x, double y, double radius) {
            return new Gradient.Reach(x, y, radius, radius);
        }
    }

    /** Copies the marks. */
    public Blend {
        marks = List.copyOf(marks);
    }

    /** The gradient in a box of this size. */
    public Gradient on(Size size) {
        boolean line = round.extent == Extent.NONE;
        Gradient.Reach reach = round.on(size);
        List<Gradient.Stop> stops = stops(Math.max(1, line ? length(size) : reach.across()));
        List<Gradient.Stop> all = flow == Flow.AGAIN ? again(stops) : stops;
        return line
                ? new Gradient(Gradient.Shape.LINEAR, degrees, all)
                : new Gradient(Gradient.Shape.RADIAL, 0, all, reach);
    }

    @Override
    public Value toward(Value goal, double progress) {
        if (!(goal instanceof Blend other)
                || other.round.extent != round.extent
                || other.marks.size() != marks.size()) {
            return progress < Easing.HALFWAY ? this : goal;
        }
        List<Mark> between = new ArrayList<>(marks.size());
        for (int index = 0; index < marks.size(); index++) {
            Mark from = marks.get(index);
            Mark to = other.marks.get(index);
            Value at = from.at.toward(to.at, progress);
            between.add(
                    new Mark(
                            from.colour.mixed(to.colour, progress),
                            at instanceof Length length ? length : to.at));
        }
        double turned = degrees + (other.degrees - degrees) * progress;
        return new Blend(turned, between, other.flow, other.round);
    }

    private double length(Size size) {
        double angle = Math.toRadians(degrees - UPRIGHT);
        return Math.abs(Math.cos(angle)) * size.width() + Math.abs(Math.sin(angle)) * size.height();
    }

    private List<Gradient.Stop> stops(double length) {
        int last = marks.size() - 1;
        double[] places = new double[marks.size()];
        for (int at = 0; at <= last; at++) {
            places[at] = marks.get(at).at.within(length) / length;
        }
        places[0] = Double.isNaN(places[0]) ? 0 : places[0];
        places[last] = Double.isNaN(places[last]) ? 1 : places[last];
        List<Gradient.Stop> stops = new ArrayList<>();
        double before = places[0];
        for (int at = 0; at <= last; at++) {
            int next = at;
            while (Double.isNaN(places[next])) {
                next++;
            }
            before = Math.max(before, before + (places[next] - before) / (next - at + 1));
            stops.add(new Gradient.Stop(marks.get(at).colour, before));
        }
        return stops;
    }

    private static List<Gradient.Stop> again(List<Gradient.Stop> stops) {
        double from = stops.getFirst().at();
        double period = stops.getLast().at() - from;
        if (period <= 0) {
            return stops;
        }
        List<Gradient.Stop> all = new ArrayList<>();
        double start = from - Math.ceil(from / period) * period;
        for (double shift = start - from; from + shift < 1 && all.size() < MOST; shift += period) {
            for (Gradient.Stop stop : stops) {
                all.add(new Gradient.Stop(stop.colour(), stop.at() + shift));
            }
        }
        return all;
    }
}
