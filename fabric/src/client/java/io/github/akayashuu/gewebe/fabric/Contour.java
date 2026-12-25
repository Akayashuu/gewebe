package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.paint.Outline;
import io.github.akayashuu.gewebe.style.Corners;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

final class Contour {
    static final int CORNERS = 4;
    static final int SHARP = 0;
    static final int SMOOTH = 8;
    private static final double QUARTER = Math.PI / 2;

    private Contour() {}

    static List<Point> of(Outline outline, int steps) {
        Box box = outline.box();
        Corners round = outline.corners().fitting(box.width(), box.height());
        List<Point> points = new ArrayList<>(CORNERS * (steps + 1));
        double[] radii = {
            round.topLeft(), round.bottomLeft(), round.bottomRight(), round.topRight()
        };
        for (int corner = 0; corner < CORNERS; corner++) {
            boolean left = corner == 0 || corner == 1;
            boolean top = corner == 0 || corner == CORNERS - 1;
            double radius = radii[corner];
            double x = left ? box.x() + radius : box.right() - radius;
            double y = top ? box.y() + radius : box.bottom() - radius;
            for (int step = 0; step <= steps; step++) {
                double angle = QUARTER * (1 + corner + share(step, steps));
                points.add(new Point(x + radius * Math.cos(angle), y - radius * Math.sin(angle)));
            }
        }
        return points;
    }

    static List<Point> divided(List<Point> points, int parts) {
        List<Point> divided = new ArrayList<>(points.size() * parts);
        for (int at = 0; at < points.size(); at++) {
            Point from = points.get(at);
            Point to = points.get((at + 1) % points.size());
            for (int part = 0; part < parts; part++) {
                divided.add(between(from, to, share(part, parts)));
            }
        }
        return divided;
    }

    static List<Point> cut(List<Point> polygon, double[] heights) {
        List<Point> kept = new ArrayList<>(polygon.size() + 1);
        for (int at = 0; at < polygon.size(); at++) {
            int after = (at + 1) % polygon.size();
            if (heights[at] >= 0) {
                kept.add(polygon.get(at));
            }
            if (heights[at] * heights[after] < 0) {
                double share = heights[at] / (heights[at] - heights[after]);
                kept.add(between(polygon.get(at), polygon.get(after), share));
            }
        }
        return kept;
    }

    static List<Point> within(List<Point> polygon, Box box) {
        List<Point> right = cut(polygon, heights(polygon, point -> point.x() - box.x()));
        List<Point> left = cut(right, heights(right, point -> box.right() - point.x()));
        List<Point> under = cut(left, heights(left, point -> point.y() - box.y()));
        return cut(under, heights(under, point -> box.bottom() - point.y()));
    }

    private static double[] heights(List<Point> points, ToDoubleFunction<Point> height) {
        return points.stream().mapToDouble(height).toArray();
    }

    static Point between(Point from, Point to, double share) {
        return new Point(
                from.x() + (to.x() - from.x()) * share, from.y() + (to.y() - from.y()) * share);
    }

    private static double share(int step, int steps) {
        return steps == 0 ? 0 : (double) step / steps;
    }
}
