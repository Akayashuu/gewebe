package io.github.akayashuu.marquetry.fabric;

import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.style.Colour;
import io.github.akayashuu.marquetry.style.Gradient;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.DoubleStream;

final class Blend implements Ink {
    private static final double UPRIGHT = 90;
    private static final double HALF = 0.5;
    private static final double SLIVER = 1.0E-6;

    record Tile(List<Point> points, List<Colour> colours) {}

    private final Gradient gradient;
    private final double middleX;
    private final double middleY;
    private final double alongX;
    private final double alongY;

    Blend(Box box, Gradient gradient) {
        this.gradient = gradient;
        this.middleX = box.x() + box.width() / 2;
        this.middleY = box.y() + box.height() / 2;
        if (gradient.shape() == Gradient.Shape.RADIAL) {
            this.alongX = 1 / Math.max(1, box.width() * Math.sqrt(HALF));
            this.alongY = 1 / Math.max(1, box.height() * Math.sqrt(HALF));
            return;
        }
        double angle = Math.toRadians(gradient.degrees() - UPRIGHT);
        double length =
                Math.abs(Math.cos(angle)) * box.width() + Math.abs(Math.sin(angle)) * box.height();
        this.alongX = Math.cos(angle) / Math.max(1, length);
        this.alongY = Math.sin(angle) / Math.max(1, length);
    }

    @Override
    public Colour at(Point point) {
        return gradient.at(place(point));
    }

    List<Tile> tiles(List<Point> shape) {
        return switch (gradient.shape()) {
            case LINEAR -> bands(shape);
            case RADIAL -> rings(shape);
        };
    }

    private double place(Point point) {
        double right = (point.x() - middleX) * alongX;
        double down = (point.y() - middleY) * alongY;
        return switch (gradient.shape()) {
            case LINEAR -> right + down + HALF;
            case RADIAL -> Math.hypot(right, down);
        };
    }

    private List<Tile> bands(List<Point> shape) {
        List<Tile> tiles = new ArrayList<>();
        double[] edges = edges(shape);
        for (int at = 0; at + 1 < edges.length; at++) {
            double from = edges[at];
            double to = edges[at + 1];
            List<Point> above = Contour.cut(shape, heights(shape, from, 1));
            List<Point> band = Contour.cut(above, heights(above, to, -1));
            if (band.size() > 2) {
                tiles.add(tile(band, from, to));
            }
        }
        return tiles;
    }

    private List<Tile> rings(List<Point> shape) {
        Point middle = new Point(middleX, middleY);
        List<Tile> tiles = new ArrayList<>();
        double[] edges = edges(shape);
        for (int side = 0; side < shape.size(); side++) {
            Point first = shape.get(side);
            Point second = shape.get((side + 1) % shape.size());
            for (int at = 0; at + 1 < edges.length; at++) {
                double from = Math.max(0, edges[at]);
                double to = edges[at + 1];
                if (from < Math.max(place(first), place(second))) {
                    List<Point> piece =
                            List.of(
                                    reached(middle, first, to),
                                    reached(middle, second, to),
                                    reached(middle, second, from),
                                    reached(middle, first, from));
                    tiles.add(tile(piece, from, to));
                }
            }
        }
        return tiles;
    }

    private Point reached(Point middle, Point edge, double distance) {
        double whole = place(edge);
        return Contour.between(middle, edge, whole <= 0 ? 0 : Math.min(1, distance / whole));
    }

    private double[] edges(List<Point> shape) {
        double lowest = shape.stream().mapToDouble(this::place).min().orElse(0);
        double highest = shape.stream().mapToDouble(this::place).max().orElse(1);
        DoubleStream stops = gradient.stops().stream().mapToDouble(Gradient.Stop::at);
        return DoubleStream.concat(
                        DoubleStream.of(Math.min(0, lowest), Math.max(1, highest)), stops)
                .sorted()
                .distinct()
                .toArray();
    }

    private double[] heights(List<Point> shape, double edge, int way) {
        return shape.stream().mapToDouble(point -> (place(point) - edge) * way).toArray();
    }

    private Tile tile(List<Point> points, double from, double to) {
        double narrow = (to - from) * SLIVER;
        List<Colour> colours =
                points.stream()
                        .map(point -> Math.clamp(place(point), from + narrow, to - narrow))
                        .map(gradient::at)
                        .toList();
        return new Tile(points, colours);
    }
}
