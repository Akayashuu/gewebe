package dev.vsk.vitrail.fabric;

import dev.vsk.vitrail.geometry.Box;
import dev.vsk.vitrail.geometry.Edges;

final class Contour {
    private static final int CORNERS = 4;
    private static final int STEPS = 8;
    private static final int POINTS = CORNERS * (STEPS + 1);
    private static final double QUARTER = Math.PI / 2;

    private final Box box;
    private final double radius;

    Contour(Box box, double radius) {
        this.box = box;
        this.radius = Math.max(0, Math.min(radius, Math.min(box.width(), box.height()) / 2));
    }

    Contour grown(double distance) {
        double round = radius + distance;
        return new Contour(box.within(Edges.all(-distance)), round);
    }

    int points() {
        return POINTS;
    }

    double x(int point) {
        double side = corner(point) == 0 || corner(point) == 1 ? radius : box.width() - radius;
        return box.x() + side + radius * Math.cos(angle(point));
    }

    double y(int point) {
        double side =
                corner(point) == 0 || corner(point) == CORNERS - 1 ? radius : box.height() - radius;
        return box.y() + side - radius * Math.sin(angle(point));
    }

    private static int corner(int point) {
        return point % POINTS / (STEPS + 1);
    }

    private static double angle(int point) {
        double step = (double) (point % POINTS % (STEPS + 1)) / STEPS;
        return QUARTER * (1 + corner(point) + step);
    }
}
