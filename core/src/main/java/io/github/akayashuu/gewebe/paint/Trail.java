package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.style.Corners;
import java.util.ArrayList;
import java.util.List;

final class Trail {
    private static final double QUARTER = Math.PI / 2;
    private static final double FINEST = Math.PI / 24;
    private static final int SIDES = 4;

    private sealed interface Leg {
        double length();

        Point at(double distance, double away);
    }

    private record Straight(Point from, double angle, double length) implements Leg {
        @Override
        public Point at(double distance, double away) {
            double across = Math.cos(angle);
            double down = Math.sin(angle);
            return new Point(
                    from.x() + across * distance + down * away,
                    from.y() + down * distance - across * away);
        }
    }

    private record Bend(Point centre, double radius, double start, double sweep) implements Leg {
        @Override
        public double length() {
            return radius * sweep;
        }

        @Override
        public Point at(double distance, double away) {
            double angle = start + distance / radius;
            return new Point(
                    centre.x() + (radius + away) * Math.cos(angle),
                    centre.y() + (radius + away) * Math.sin(angle));
        }
    }

    private final List<Leg> legs;

    private Trail(List<Leg> legs) {
        this.legs = legs.stream().filter(leg -> leg.length() > 0).toList();
    }

    static Trail around(Outline middle) {
        List<Leg> legs = new ArrayList<>();
        for (int side = 0; side < SIDES; side++) {
            legs.add(straight(middle, side));
            legs.add(bend(middle, side + 1, 0, 1));
        }
        return new Trail(legs);
    }

    static Trail along(Outline middle, int side) {
        return new Trail(
                List.of(
                        bend(middle, side, 1.0 / 2, 1),
                        straight(middle, side),
                        bend(middle, side + 1, 0, 1.0 / 2)));
    }

    static Trail straight(Point from, int side, double length) {
        return new Trail(List.of(new Straight(from, QUARTER * side, length)));
    }

    double length() {
        return legs.stream().mapToDouble(Leg::length).sum();
    }

    List<Point> points(double from, double to, double away) {
        List<Point> points = new ArrayList<>();
        double before = 0;
        for (Leg leg : legs) {
            double start = Math.max(from, before) - before;
            double end = Math.min(to, before + leg.length()) - before;
            if (end > start) {
                int parts =
                        leg instanceof Bend bend
                                ? (int) Math.ceil((end - start) / bend.radius() / FINEST)
                                : 1;
                for (int part = 0; part <= parts; part++) {
                    points.add(leg.at(start + (end - start) * part / parts, away));
                }
            }
            before += leg.length();
        }
        return points;
    }

    private static Leg straight(Outline middle, int side) {
        double length = reach(middle.box(), side) - radius(middle, side) - radius(middle, side + 1);
        Point corner = corner(middle.box(), side);
        double angle = QUARTER * side;
        Point from = new Straight(corner, angle, 1).at(radius(middle, side), 0);
        return new Straight(from, angle, length);
    }

    private static Leg bend(Outline middle, int corner, double from, double to) {
        double radius = radius(middle, corner);
        Point sharp = corner(middle.box(), corner);
        double angle = QUARTER * (corner % SIDES);
        Point centre = new Straight(sharp, angle, 1).at(radius, -radius);
        double start = angle - 2 * QUARTER + QUARTER * from;
        return new Bend(centre, radius, start, QUARTER * (to - from));
    }

    private static double reach(Box box, int side) {
        return side % 2 == 0 ? box.width() : box.height();
    }

    private static double radius(Outline middle, int corner) {
        Corners round = middle.corners();
        return switch (corner % SIDES) {
            case 0 -> round.topLeft();
            case 1 -> round.topRight();
            case 2 -> round.bottomRight();
            default -> round.bottomLeft();
        };
    }

    private static Point corner(Box box, int corner) {
        int at = corner % SIDES;
        return new Point(
                at == 0 || at == SIDES - 1 ? box.x() : box.right(),
                at < 2 ? box.y() : box.bottom());
    }
}
