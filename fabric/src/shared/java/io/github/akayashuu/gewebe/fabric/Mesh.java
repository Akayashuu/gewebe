package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.style.Colour;
import java.util.List;
import java.util.function.IntFunction;

final class Mesh {
    interface Pen {
        void corner(Point point, Colour colour);
    }

    private final Pen pen;

    Mesh(Pen pen) {
        this.pen = pen;
    }

    void solid(List<Point> shape, IntFunction<Colour> colours) {
        int last = shape.size() - 1;
        for (int at = 1; at < last; at += 2) {
            pen.corner(shape.getFirst(), colours.apply(0));
            pen.corner(shape.get(at), colours.apply(at));
            pen.corner(shape.get(at + 1), colours.apply(at + 1));
            int end = Math.min(last, at + 2);
            pen.corner(shape.get(end), colours.apply(end));
        }
    }

    void band(
            List<Point> outer,
            List<Point> inner,
            IntFunction<Ink> outside,
            IntFunction<Ink> inside) {
        for (int at = 0; at < outer.size(); at++) {
            int after = (at + 1) % outer.size();
            Ink far = outside.apply(at);
            Ink near = inside.apply(at);
            pen.corner(outer.get(at), far.at(outer.get(at)));
            pen.corner(outer.get(after), far.at(outer.get(after)));
            pen.corner(inner.get(after), near.at(inner.get(after)));
            pen.corner(inner.get(at), near.at(inner.get(at)));
        }
    }

    void ribbon(List<Point> above, List<Point> below, Ink over, Ink under) {
        for (int at = 0; at + 1 < above.size(); at++) {
            pen.corner(above.get(at), over.at(above.get(at)));
            pen.corner(above.get(at + 1), over.at(above.get(at + 1)));
            pen.corner(below.get(at + 1), under.at(below.get(at + 1)));
            pen.corner(below.get(at), under.at(below.get(at)));
        }
    }
}
