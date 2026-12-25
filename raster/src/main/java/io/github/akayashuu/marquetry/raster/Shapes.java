package io.github.akayashuu.marquetry.raster;

import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.paint.Outline;
import io.github.akayashuu.marquetry.paint.Stroke;
import io.github.akayashuu.marquetry.style.Colour;
import io.github.akayashuu.marquetry.style.Corners;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

final class Shapes {
    static final int OPAQUE = 255;
    private static final double BEND = 0.5523;

    record Side(Shape shape, Colour colour) {}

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

    private static Outline within(Outline outline, Edges widths) {
        double thinnest =
                Math.min(
                        Math.min(widths.top(), widths.bottom()),
                        Math.min(widths.left(), widths.right()));
        return new Outline(outline.box().within(widths), outline.corners().grown(-thinnest));
    }

    static Shape ring(Outline outline, Edges widths) {
        Area ring = new Area(of(outline));
        ring.subtract(new Area(of(within(outline, widths))));
        return ring;
    }

    static List<Side> sides(Outline outline, Stroke stroke) {
        Shape ring = ring(outline, stroke.widths());
        Stroke.Sides colours = stroke.colours();
        Point[] outer = points(outline.box());
        Point[] inner = points(outline.box().within(stroke.widths()));
        List<Colour> clockwise =
                List.of(colours.top(), colours.right(), colours.bottom(), colours.left());
        List<Side> sides = new ArrayList<>();
        for (int at = 0; at < outer.length; at++) {
            int next = (at + 1) % outer.length;
            Shape corner = path(outer[at], outer[next], inner[next], inner[at]);
            Area side = new Area(corner);
            side.intersect(new Area(ring));
            sides.add(new Side(side, clockwise.get(at)));
        }
        return sides;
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
