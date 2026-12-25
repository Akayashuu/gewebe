package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.vector.Nib;
import io.github.akayashuu.gewebe.vector.Path;
import io.github.akayashuu.gewebe.vector.Rule;
import io.github.akayashuu.gewebe.vector.Track;
import java.util.ArrayList;
import java.util.List;

final class Trails {
    private static final double CLOSE = 0.02;
    private static final int MOVE = 0;
    private static final int LINE = 1;
    private static final int CURVE = 2;
    private static final int END = 3;
    private static final int SQUARE = 5;

    private Trails() {}

    static Path path(Json written) {
        Numbers numbers = new Numbers(written.list());
        Path path = new Path();
        while (numbers.more()) {
            switch ((int) numbers.next()) {
                case MOVE -> path.move(numbers.point());
                case LINE -> path.line(numbers.point());
                case CURVE -> path.curve(numbers.point(), numbers.point(), numbers.point());
                default -> path.close();
            }
        }
        return path;
    }

    static Json written(Path path) {
        List<Json> all = new ArrayList<>();
        for (Track track : path.tracks(CLOSE)) {
            int kind = MOVE;
            for (Point point : track.points()) {
                all.addAll(List.of(Json.of(kind), Json.of(point.x()), Json.of(point.y())));
                kind = LINE;
            }
            if (track.ends() == Track.Ends.CLOSED) {
                all.add(Json.of(END));
            }
        }
        return Json.of(all);
    }

    static Matrix matrix(Json written) {
        Numbers numbers = new Numbers(written.list());
        return new Matrix(
                numbers.next(),
                numbers.next(),
                numbers.next(),
                numbers.next(),
                numbers.next(),
                numbers.next());
    }

    static Box box(Json written) {
        Numbers numbers = new Numbers(written.list());
        return new Box(numbers.next(), numbers.next(), numbers.next(), numbers.next());
    }

    static Rule rule(Json odd) {
        return odd.yes() ? Rule.ODD : Rule.ALL;
    }

    static Nib nib(List<Json> written) {
        Numbers numbers = new Numbers(written);
        double width = numbers.next();
        Nib.Cap cap = Nib.Cap.valueOf(numbers.word());
        Nib.Join join = Nib.Join.valueOf(numbers.word());
        double miter = numbers.next();
        List<Double> lengths = numbers.all();
        return new Nib(width, cap, join, miter, new Nib.Dashes(lengths, numbers.next()));
    }

    static boolean within(Path path, Point place, Rule rule) {
        int turns = 0;
        for (Track track : path.tracks(CLOSE)) {
            List<Point> points = track.points();
            Point before = points.getLast();
            for (Point point : points) {
                turns += turn(before, point, place);
                before = point;
            }
        }
        return rule == Rule.ODD ? turns % 2 != 0 : turns != 0;
    }

    static boolean square(Path path) {
        List<Track> tracks = path.tracks(CLOSE);
        if (tracks.size() != 1 || tracks.getFirst().points().size() > SQUARE) {
            return false;
        }
        Box around = path.bounds();
        return tracks.getFirst().points().stream()
                .allMatch(point ->
                        (point.x() == around.x() || point.x() == around.right())
                                && (point.y() == around.y() || point.y() == around.bottom()));
    }

    private static int turn(Point from, Point to, Point place) {
        boolean down = from.y() <= place.y() && to.y() > place.y();
        boolean up = to.y() <= place.y() && from.y() > place.y();
        if (!down && !up) {
            return 0;
        }
        double share = (place.y() - from.y()) / (to.y() - from.y());
        if (from.x() + share * (to.x() - from.x()) <= place.x()) {
            return 0;
        }
        return down ? 1 : -1;
    }
}
