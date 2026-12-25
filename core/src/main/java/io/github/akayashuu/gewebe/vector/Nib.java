package io.github.akayashuu.gewebe.vector;

import io.github.akayashuu.gewebe.geometry.Point;
import java.util.ArrayList;
import java.util.List;

/** What a line is drawn with. */
public record Nib(double width, Cap cap, Join join, double miter, Dashes dashes) {
    private static final int ROUND = 8;
    private static final double LEAST = 1.0E-9;

    /** How a line ends. */
    public enum Cap {
        /** Right where it stops. */
        BUTT,
        /** With half a disc. */
        ROUND,
        /** With half a square. */
        SQUARE
    }

    /** How two lines meet. */
    public enum Join {
        /** With a sharp corner. */
        MITER,
        /** With a round corner. */
        ROUND,
        /** With a cut corner. */
        BEVEL
    }

    /** The lengths of the drawn and empty parts, and where in them the line starts. */
    public record Dashes(List<Double> lengths, double start) {
        /** A line without any hole. */
        public static final Dashes NONE = new Dashes(List.of(), 0);

        /** Copies the lengths. */
        public Dashes {
            lengths = List.copyOf(lengths);
        }

        private double whole() {
            return lengths.stream().mapToDouble(Double::doubleValue).sum();
        }
    }

    /** The outlines of the drawn lines, to fill with {@link Rule#ALL}. */
    public List<Track> drawn(List<Track> tracks) {
        List<Track> shapes = new ArrayList<>();
        List<Track> all = dashes.whole() > 0 ? dashed(tracks) : tracks;
        for (Track track : all) {
            draw(track, shapes);
        }
        return shapes;
    }

    private void draw(Track track, List<Track> shapes) {
        List<Point> points = distinct(track.points());
        boolean closed = track.ends() == Track.Ends.CLOSED;
        if (closed && points.size() > 1 && points.getFirst().equals(points.getLast())) {
            points.removeLast();
        }
        if (points.size() < 2) {
            dot(points.getFirst(), shapes);
            return;
        }
        int lines = closed ? points.size() : points.size() - 1;
        for (int at = 0; at < lines; at++) {
            Point from = points.get(at);
            Point to = points.get((at + 1) % points.size());
            line(from, to, shapes);
            if (at + 1 < lines || closed) {
                join(new Corner(from, to, points.get((at + 2) % points.size())), shapes);
            }
        }
        if (!closed) {
            end(points.get(1), points.getFirst(), shapes);
            end(points.get(points.size() - 2), points.getLast(), shapes);
        }
    }

    private static List<Point> distinct(List<Point> points) {
        List<Point> kept = new ArrayList<>(points.size());
        for (Point point : points) {
            if (kept.isEmpty() || away(kept.getLast(), point) > LEAST) {
                kept.add(point);
            }
        }
        return kept;
    }

    private void dot(Point at, List<Track> shapes) {
        if (cap == Cap.ROUND) {
            disc(at, shapes);
        } else if (cap == Cap.SQUARE) {
            line(at.shifted(-width / 2, 0), at.shifted(width / 2, 0), shapes);
        }
    }

    private void line(Point from, Point to, List<Track> shapes) {
        Point side = side(from, to);
        add(
                shapes,
                List.of(
                        from.shifted(side.x(), side.y()),
                        to.shifted(side.x(), side.y()),
                        to.shifted(-side.x(), -side.y()),
                        from.shifted(-side.x(), -side.y())));
    }

    private Point side(Point from, Point to) {
        double length = Math.max(LEAST, away(from, to));
        return new Point(
                (from.y() - to.y()) / length * width / 2, (to.x() - from.x()) / length * width / 2);
    }

    private record Corner(Point from, Point at, Point to) {}

    private void join(Corner corner, List<Track> shapes) {
        Point at = corner.at;
        if (join == Join.ROUND) {
            disc(at, shapes);
            return;
        }
        Point one = side(corner.from, at);
        Point two = side(at, corner.to);
        double turn = one.x() * two.y() - one.y() * two.x();
        double way = turn > 0 ? -1 : 1;
        Point first = at.shifted(one.x() * way, one.y() * way);
        Point second = at.shifted(two.x() * way, two.y() * way);
        double half = width / 2;
        double close = (one.x() * two.x() + one.y() * two.y()) / (half * half);
        double sharp = Math.sqrt(Math.max(LEAST, (1 + close) / 2));
        if (join == Join.MITER && 1 / sharp <= miter) {
            double share = way / (sharp * sharp) / 2;
            Point tip = at.shifted((one.x() + two.x()) * share, (one.y() + two.y()) * share);
            add(shapes, List.of(at, first, tip, second));
        } else {
            add(shapes, List.of(at, first, second));
        }
    }

    private void end(Point before, Point at, List<Track> shapes) {
        if (cap == Cap.ROUND) {
            disc(at, shapes);
        } else if (cap == Cap.SQUARE) {
            Point side = side(before, at);
            line(at, at.shifted(side.y(), -side.x()), shapes);
        }
    }

    private void disc(Point at, List<Track> shapes) {
        int parts = ROUND + 2 * (int) Math.ceil(Math.sqrt(width) * 2);
        List<Point> points = new ArrayList<>(parts);
        for (int part = 0; part < parts; part++) {
            double angle = 2 * Math.PI * part / parts;
            points.add(at.shifted(Math.cos(angle) * width / 2, Math.sin(angle) * width / 2));
        }
        add(shapes, points);
    }

    private static void add(List<Track> shapes, List<Point> points) {
        double surface = 0;
        for (int at = 0; at < points.size(); at++) {
            Point one = points.get(at);
            Point two = points.get((at + 1) % points.size());
            surface += one.x() * two.y() - two.x() * one.y();
        }
        shapes.add(new Track(surface < 0 ? points.reversed() : points, Track.Ends.CLOSED));
    }

    private static double away(Point one, Point other) {
        return Math.hypot(one.x() - other.x(), one.y() - other.y());
    }

    private List<Track> dashed(List<Track> tracks) {
        List<Track> parts = new ArrayList<>();
        for (Track track : tracks) {
            List<Point> points = new ArrayList<>(track.points());
            if (track.ends() == Track.Ends.CLOSED) {
                points.add(points.getFirst());
            }
            new Cutter(dashes).cut(points, parts);
        }
        return parts;
    }

    private static final class Cutter {
        private static final int MOST = 20_000;

        private final List<Double> lengths;
        private int rank;
        private double left;

        Cutter(Dashes dashes) {
            this.lengths = new ArrayList<>(dashes.lengths);
            if (lengths.size() % 2 == 1) {
                lengths.addAll(dashes.lengths);
            }
            double whole = lengths.stream().mapToDouble(Double::doubleValue).sum();
            double start = ((dashes.start % whole) + whole) % whole;
            while (start >= lengths.get(rank) && start > 0) {
                start -= lengths.get(rank);
                rank = (rank + 1) % lengths.size();
            }
            this.left = lengths.get(rank) - start;
        }

        void cut(List<Point> points, List<Track> parts) {
            List<Point> part = new ArrayList<>(List.of(points.getFirst()));
            for (int at = 0; at + 1 < points.size(); at++) {
                Point from = points.get(at);
                Point to = points.get(at + 1);
                double length = away(from, to);
                double done = 0;
                while (length - done > left && parts.size() < MOST) {
                    done += left;
                    double share = done / length;
                    Point here =
                            new Point(
                                    from.x() + (to.x() - from.x()) * share,
                                    from.y() + (to.y() - from.y()) * share);
                    part.add(here);
                    finish(part, parts);
                    part = new ArrayList<>(List.of(here));
                    rank = (rank + 1) % lengths.size();
                    left = lengths.get(rank);
                }
                left -= length - done;
                part.add(to);
            }
            finish(part, parts);
        }

        private void finish(List<Point> part, List<Track> parts) {
            if (rank % 2 == 0) {
                parts.add(new Track(part, Track.Ends.OPEN));
            }
        }
    }
}
