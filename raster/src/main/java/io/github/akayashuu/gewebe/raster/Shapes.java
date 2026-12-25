package io.github.akayashuu.gewebe.raster;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.paint.Outline;
import io.github.akayashuu.gewebe.paint.Stroke;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Corners;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class Shapes {
    static final int OPAQUE = 255;
    private static final boolean JOINED = false;
    private static final double BEND = 0.5523;

    enum Side {
        TOP,
        RIGHT,
        BOTTOM,
        LEFT;

        double width(Stroke stroke) {
            Edges widths = stroke.widths();
            return switch (this) {
                case TOP -> widths.top();
                case RIGHT -> widths.right();
                case BOTTOM -> widths.bottom();
                case LEFT -> widths.left();
            };
        }

        Colour colour(Stroke stroke) {
            Stroke.Sides colours = stroke.colours();
            return switch (this) {
                case TOP -> colours.top();
                case RIGHT -> colours.right();
                case BOTTOM -> colours.bottom();
                case LEFT -> colours.left();
            };
        }
    }

    private enum Way {
        RIGHT(1, 0),
        DOWN(0, 1),
        LEFT(-1, 0),
        UP(0, -1);

        private final int across;
        private final int down;

        Way(int across, int down) {
            this.across = across;
            this.down = down;
        }

        Way next() {
            return switch (this) {
                case RIGHT -> DOWN;
                case DOWN -> LEFT;
                case LEFT -> UP;
                case UP -> RIGHT;
            };
        }

        Point moved(Point point, double distance) {
            return new Point(point.x() + across * distance, point.y() + down * distance);
        }
    }

    private Shapes() {}

    static Shape of(Outline outline) {
        Box box = outline.box();
        Corners round = outline.corners();
        if (round.square()) {
            return new Rectangle2D.Double(box.x(), box.y(), box.width(), box.height());
        }
        Path2D path = new Path2D.Double();
        path.moveTo(box.x() + round.topLeft(), box.y());
        corner(path, new Point(box.right(), box.y()), round.topRight(), Way.RIGHT);
        corner(path, new Point(box.right(), box.bottom()), round.bottomRight(), Way.DOWN);
        corner(path, new Point(box.x(), box.bottom()), round.bottomLeft(), Way.LEFT);
        corner(path, new Point(box.x(), box.y()), round.topLeft(), Way.UP);
        path.closePath();
        return path;
    }

    private static void corner(Path2D path, Point corner, double radius, Way way) {
        Way next = way.next();
        double hold = radius * (1 - BEND);
        Point from = way.moved(corner, -radius);
        Point first = way.moved(corner, -hold);
        Point second = next.moved(corner, hold);
        Point to = next.moved(corner, radius);
        path.lineTo(from.x(), from.y());
        path.curveTo(first.x(), first.y(), second.x(), second.y(), to.x(), to.y());
    }

    static List<Box> rounded(Outline outline) {
        Box box = outline.box();
        Corners round = outline.corners();
        double right = box.right();
        double bottom = box.bottom();
        return List.of(
                square(box.x(), box.y(), round.topLeft()),
                square(right - round.topRight(), box.y(), round.topRight()),
                square(
                        right - round.bottomRight(),
                        bottom - round.bottomRight(),
                        round.bottomRight()),
                square(box.x(), bottom - round.bottomLeft(), round.bottomLeft()));
    }

    private static Box square(double x, double y, double side) {
        return new Box(x, y, side, side);
    }

    static Shape ribbon(List<Point> above, List<Point> below) {
        Path2D path = new Path2D.Double();
        path.moveTo(above.getFirst().x(), above.getFirst().y());
        above.forEach(point -> path.lineTo(point.x(), point.y()));
        below.reversed().forEach(point -> path.lineTo(point.x(), point.y()));
        path.closePath();
        return path;
    }

    static Outline above(Outline outline, double end) {
        Box box = outline.box();
        Corners round = outline.corners();
        return new Outline(
                new Box(box.x(), box.y(), box.width(), end - box.y()),
                new Corners(round.topLeft(), round.topRight(), 0, 0));
    }

    static Outline below(Outline outline, double start) {
        Box box = outline.box();
        Corners round = outline.corners();
        return new Outline(
                new Box(box.x(), start, box.width(), box.bottom() - start),
                new Corners(0, 0, round.bottomRight(), round.bottomLeft()));
    }

    static Shape ring(Outline outline, Outline inner) {
        Path2D ring = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        ring.append(of(outline), JOINED);
        ring.append(of(inner), JOINED);
        return ring;
    }

    static Optional<Colour> only(Stroke stroke) {
        List<Side> seen = new ArrayList<>();
        for (Side side : Side.values()) {
            if (side.width(stroke) > 0) {
                seen.add(side);
            }
        }
        boolean alike = seen.stream().map(side -> side.colour(stroke)).distinct().count() == 1;
        return alike ? Optional.of(seen.getFirst().colour(stroke)) : Optional.empty();
    }

    static Shape side(Outline outline, Stroke stroke, Side side) {
        Point[] outer = points(outline.box());
        Point[] inner = points(outline.box().within(stroke.widths()));
        int at = List.of(Side.values()).indexOf(side);
        int next = (at + 1) % outer.length;
        Shape cut = path(outer[at], outer[next], inner[next], inner[at]);
        if (outline.corners().square()) {
            return cut;
        }
        Area shape = new Area(cut);
        shape.intersect(new Area(ring(outline, outline.within(stroke.widths()))));
        return shape;
    }

    private static Point[] points(Box box) {
        return new Point[] {
            new Point(box.x(), box.y()),
            new Point(box.right(), box.y()),
            new Point(box.right(), box.bottom()),
            new Point(box.x(), box.bottom())
        };
    }

    private static Shape path(Point start, Point... others) {
        Path2D path = new Path2D.Double();
        path.moveTo(start.x(), start.y());
        for (Point other : others) {
            path.lineTo(other.x(), other.y());
        }
        path.closePath();
        return path;
    }
}
