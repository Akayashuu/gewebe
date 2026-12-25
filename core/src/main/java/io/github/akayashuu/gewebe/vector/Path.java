package io.github.akayashuu.gewebe.vector;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import java.util.ArrayList;
import java.util.List;

/** Lines and curves, written one after the other. */
public final class Path {
    private static final double QUARTER = Math.PI / 2;
    private static final double WHOLE = Math.PI * 2;
    private static final double THIRD = 1.0 / 3;
    private static final double BEND = 4.0 / 3;
    private static final int MOST_PARTS = 200;

    private sealed interface Step {}

    private record Move(Point to) implements Step {}

    private record Line(Point to) implements Step {}

    private record Curve(Point first, Point second, Point to) implements Step {}

    private record Close() implements Step {}

    /** An ellipse that may lean. */
    public record Oval(Point centre, double across, double down, double degrees) {
        private Point at(double angle) {
            return placed(Math.cos(angle), Math.sin(angle));
        }

        private Point placed(double x, double y) {
            double turn = Math.toRadians(degrees);
            double right = x * across;
            double under = y * down;
            return new Point(
                    centre.x() + right * Math.cos(turn) - under * Math.sin(turn),
                    centre.y() + right * Math.sin(turn) + under * Math.cos(turn));
        }
    }

    private final List<Step> steps = new ArrayList<>();
    private Point start = Point.ZERO;
    private Point last = Point.ZERO;

    /** Starts a new line there. */
    public Path move(Point to) {
        start = to;
        last = to;
        return add(new Move(to));
    }

    /** Goes straight there. */
    public Path line(Point to) {
        if (steps.isEmpty()) {
            return move(to);
        }
        last = to;
        return add(new Line(to));
    }

    /** Bends there, drawn towards one point. */
    public Path bend(Point toward, Point to) {
        Point from = last;
        return curve(nearer(from, toward), nearer(to, toward), to);
    }

    /** Bends there, leaving towards the first point and arriving from the second. */
    public Path curve(Point first, Point second, Point to) {
        if (steps.isEmpty()) {
            move(first);
        }
        last = to;
        return add(new Curve(first, second, to));
    }

    /** Goes around an ellipse from an angle, over another one, both in radians. */
    public Path around(Oval oval, double from, double sweep) {
        line(oval.at(from));
        double left = Math.clamp(sweep, -WHOLE, WHOLE);
        int parts = Math.max(1, (int) Math.ceil(Math.abs(left) / QUARTER - THIRD * THIRD));
        double part = left / parts;
        double hold = BEND * Math.tan(part / (2 * 2));
        for (int at = 0; at < parts; at++) {
            double angle = from + part * at;
            double end = angle + part;
            curve(
                    oval.placed(
                            Math.cos(angle) - hold * Math.sin(angle),
                            Math.sin(angle) + hold * Math.cos(angle)),
                    oval.placed(
                            Math.cos(end) + hold * Math.sin(end),
                            Math.sin(end) - hold * Math.cos(end)),
                    oval.at(end));
        }
        return this;
    }

    /** Draws a whole box. */
    public Path box(Box box) {
        return move(new Point(box.x(), box.y()))
                .line(new Point(box.right(), box.y()))
                .line(new Point(box.right(), box.bottom()))
                .line(new Point(box.x(), box.bottom()))
                .close();
    }

    /** Goes back to where the line started. */
    public Path close() {
        if (!steps.isEmpty()) {
            last = start;
            add(new Close());
        }
        return this;
    }

    /** Adds another path once transformed. */
    public Path append(Path other, Matrix matrix) {
        for (Step step : List.copyOf(other.steps)) {
            add(
                    switch (step) {
                        case Move move -> new Move(matrix.apply(move.to));
                        case Line line -> new Line(matrix.apply(line.to));
                        case Curve curve ->
                                new Curve(
                                        matrix.apply(curve.first),
                                        matrix.apply(curve.second),
                                        matrix.apply(curve.to));
                        case Close close -> close;
                    });
        }
        start = matrix.apply(other.start);
        last = matrix.apply(other.last);
        return this;
    }

    /** Where the path is now. */
    public Point last() {
        return last;
    }

    /** Whether nothing was drawn. */
    public boolean empty() {
        return steps.isEmpty();
    }

    /** The path as straight lines, never further from it than this distance. */
    public List<Track> tracks(double close) {
        List<Track> tracks = new ArrayList<>();
        List<Point> points = new ArrayList<>();
        for (Step step : steps) {
            switch (step) {
                case Move move -> {
                    finish(points, tracks, Track.Ends.OPEN);
                    points.add(move.to);
                }
                case Line line -> points.add(line.to);
                case Curve curve -> flatten(points, curve, close);
                default -> {
                    Point first = points.isEmpty() ? Point.ZERO : points.getFirst();
                    finish(points, tracks, Track.Ends.CLOSED);
                    points.add(first);
                }
            }
        }
        finish(points, tracks, Track.Ends.OPEN);
        return tracks;
    }

    /** The smallest upright box around the path. */
    public Box bounds() {
        return tracks(THIRD).stream()
                .flatMap(track -> track.points().stream())
                .map(point -> new Box(point.x(), point.y(), 0, 0))
                .reduce(Box::around)
                .orElse(new Box(0, 0, 0, 0));
    }

    private Path add(Step step) {
        steps.add(step);
        return this;
    }

    private static void finish(List<Point> points, List<Track> tracks, Track.Ends ends) {
        if (points.size() > 1 || (ends == Track.Ends.CLOSED && !points.isEmpty())) {
            tracks.add(new Track(points, ends));
        }
        points.clear();
    }

    private static void flatten(List<Point> points, Curve curve, double close) {
        Point from = points.isEmpty() ? curve.first : points.getLast();
        double bent =
                Math.max(
                        away(from, curve.first, curve.second),
                        away(curve.first, curve.second, curve.to));
        int parts = Math.clamp((int) Math.ceil(Math.sqrt(bent * THIRD * 2 / close)), 1, MOST_PARTS);
        for (int part = 1; part <= parts; part++) {
            double at = (double) part / parts;
            double left = 1 - at;
            double a = left * left * left;
            double b = left * left * at / THIRD;
            double c = left * at * at / THIRD;
            double d = at * at * at;
            points.add(
                    new Point(
                            a * from.x()
                                    + b * curve.first.x()
                                    + c * curve.second.x()
                                    + d * curve.to.x(),
                            a * from.y()
                                    + b * curve.first.y()
                                    + c * curve.second.y()
                                    + d * curve.to.y()));
        }
    }

    private static double away(Point one, Point middle, Point other) {
        return Math.hypot(
                one.x() - 2 * middle.x() + other.x(), one.y() - 2 * middle.y() + other.y());
    }

    private static Point nearer(Point from, Point toward) {
        double share = THIRD * 2;
        return new Point(
                from.x() + (toward.x() - from.x()) * share,
                from.y() + (toward.y() - from.y()) * share);
    }
}
