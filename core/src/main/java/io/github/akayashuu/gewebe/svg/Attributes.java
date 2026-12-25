package io.github.akayashuu.gewebe.svg;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.vector.Written;
import java.util.List;

final class Attributes {
    private static final double PERCENT = 0.01;

    enum Way {
        ACROSS,
        DOWN,
        BOTH;

        double of(Size size) {
            return switch (this) {
                case ACROSS -> size.width();
                case DOWN -> size.height();
                case BOTH -> Math.hypot(size.width(), size.height()) / Math.sqrt(2);
            };
        }
    }

    private Attributes() {}

    static double number(Element element, String name, double otherwise) {
        return length(element, name, 1, otherwise);
    }

    static double number(Element element, String name, Way way, Size size) {
        return length(element, name, way.of(size), 0);
    }

    static double length(Element element, String name, double whole, double otherwise) {
        String written = element.attribute(name).orElse("");
        List<Double> numbers = Written.numbers(written);
        if (numbers.isEmpty()) {
            return otherwise;
        }
        return written.contains("%") ? numbers.getFirst() * PERCENT * whole : numbers.getFirst();
    }
}
