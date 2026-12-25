package io.github.akayashuu.gewebe.svg;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.vector.Path;
import io.github.akayashuu.gewebe.vector.Written;
import java.util.List;

final class Figures {
    private static final double WHOLE = Math.PI * 2;
    private static final double QUARTER = Math.PI / 2;

    private final Element element;
    private final Size size;

    private Figures(Element element, Size size) {
        this.element = element;
        this.size = size;
    }

    static Path of(Element element, Size size) {
        Figures figure = new Figures(element, size);
        return switch (element.tag()) {
            case "path" -> Written.path(element.attribute("d").orElse(""));
            case "rect" -> figure.rectangle();
            case "circle" -> {
                double radius = figure.length("r", Attributes.Way.BOTH);
                yield figure.oval(radius, radius);
            }
            case "ellipse" ->
                    figure.oval(
                            figure.length("rx", Attributes.Way.ACROSS),
                            figure.length("ry", Attributes.Way.DOWN));
            case "line" -> new Path().move(figure.point("x1", "y1")).line(figure.point("x2", "y2"));
            case "polyline" -> figure.points();
            case "polygon" -> figure.points().close();
            default -> new Path();
        };
    }

    private double length(String name, Attributes.Way way) {
        return Attributes.number(element, name, way, size);
    }

    private Point point(String across, String down) {
        return new Point(length(across, Attributes.Way.ACROSS), length(down, Attributes.Way.DOWN));
    }

    private Path oval(double across, double down) {
        if (across <= 0 || down <= 0) {
            return new Path();
        }
        Path.Oval oval = new Path.Oval(point("cx", "cy"), across, down, 0);
        return new Path().around(oval, 0, WHOLE).close();
    }

    private Path points() {
        List<Double> numbers = Written.numbers(element.attribute("points").orElse(""));
        Path path = new Path();
        for (int at = 0; at + 1 < numbers.size(); at += 2) {
            path.line(new Point(numbers.get(at), numbers.get(at + 1)));
        }
        return path;
    }

    private Path rectangle() {
        Point corner = point("x", "y");
        double width = length("width", Attributes.Way.ACROSS);
        double height = length("height", Attributes.Way.DOWN);
        if (width <= 0 || height <= 0) {
            return new Path();
        }
        Box box = new Box(corner.x(), corner.y(), width, height);
        double across = length(element.has("rx") ? "rx" : "ry", Attributes.Way.ACROSS);
        double down = length(element.has("ry") ? "ry" : "rx", Attributes.Way.DOWN);
        if (across <= 0 || down <= 0) {
            return new Path().box(box);
        }
        return rounded(box, Math.min(across, width / 2), Math.min(down, height / 2));
    }

    private static Path rounded(Box box, double across, double down) {
        double left = box.x() + across;
        double right = box.right() - across;
        double top = box.y() + down;
        double bottom = box.bottom() - down;
        return new Path()
                .around(new Path.Oval(new Point(left, top), across, down, 0), Math.PI, QUARTER)
                .around(new Path.Oval(new Point(right, top), across, down, 0), -QUARTER, QUARTER)
                .around(new Path.Oval(new Point(right, bottom), across, down, 0), 0, QUARTER)
                .around(new Path.Oval(new Point(left, bottom), across, down, 0), QUARTER, QUARTER)
                .close();
    }
}
