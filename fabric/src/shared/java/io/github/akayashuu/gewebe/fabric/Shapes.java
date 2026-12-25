package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.paint.Outline;
import io.github.akayashuu.gewebe.paint.Stroke;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Corners;
import io.github.akayashuu.gewebe.style.Gradient;
import io.github.akayashuu.gewebe.style.Paint;
import io.github.akayashuu.gewebe.style.Shadows;
import java.util.List;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

final class Shapes {
    private static final int SHADOW_RINGS = 6;
    private static final int PARTS = 4;

    private final Mesh mesh;
    private final Matrix bent;
    private final double pixel;

    Shapes(Mesh mesh, Matrix bent, double pixel) {
        this.mesh = mesh;
        this.bent = bent;
        this.pixel = pixel;
    }

    void fill(Outline outline, Paint paint) {
        double soft = soft(outline);
        int steps = outline.corners().square() ? Contour.SHARP : Contour.SMOOTH;
        List<Point> inner = Contour.of(outline.grown(-soft), steps);
        if (paint instanceof Gradient gradient) {
            Blend blend = new Blend(outline.box(), gradient);
            List<Point> fine = Contour.divided(inner, PARTS);
            for (Blend.Tile tile : blend.tiles(fine)) {
                mesh.solid(tile.points(), tile.colours()::get);
            }
            if (soft > 0) {
                List<Point> outer = Contour.divided(Contour.of(outline.grown(soft), steps), PARTS);
                mesh.band(outer, fine, at -> blend.faded(0), at -> blend);
            }
        } else if (paint instanceof Colour colour) {
            mesh.solid(inner, at -> colour);
            if (soft > 0) {
                List<Point> outer = Contour.of(outline.grown(soft), steps);
                mesh.band(outer, inner, at -> point -> colour.strength(0), at -> point -> colour);
            }
        }
    }

    void border(Outline outline, Stroke stroke) {
        double soft = soft(outline);
        int steps = outline.corners().square() ? Contour.SHARP : Contour.SMOOTH;
        List<Colour> around = around(stroke);
        int every = steps + 1;
        IntFunction<Ink> ink =
                at -> {
                    int side = Math.floorDiv(at + 1 + steps / 2, every);
                    Colour colour = around.get(side % Contour.CORNERS);
                    return point -> colour;
                };
        IntFunction<Ink> clear = at -> ink.apply(at).faded(0);
        Outline inside = outline.within(stroke.widths());
        List<Point> outer = Contour.of(outline.grown(-soft), steps);
        List<Point> inner = Contour.of(inside.grown(soft), steps);
        mesh.band(outer, inner, ink, ink);
        if (soft > 0) {
            mesh.band(Contour.of(outline.grown(soft), steps), outer, clear, ink);
            mesh.band(inner, Contour.of(inside.grown(-soft), steps), ink, clear);
        }
    }

    void shadow(Outline outline, Shadows.Shadow shadow) {
        Box moved = outline.box().shifted(shadow.right(), shadow.down());
        Outline cast = new Outline(moved, outline.corners()).grown(shadow.spread());
        Box box = cast.box();
        double half = Math.min(shadow.blur(), Math.min(box.width(), box.height())) / 2;
        Outline edge = new Outline(box, rounder(cast.corners(), half));
        Ink ink = point -> shadow.colour();
        List<Point> inner = Contour.of(edge.grown(-half), Contour.SMOOTH);
        mesh.solid(inner, at -> shadow.colour());
        Ink before = ink;
        for (int ring = 1; half > 0 && ring <= SHADOW_RINGS; ring++) {
            double share = (double) ring / SHADOW_RINGS;
            Ink near = before;
            Ink far = ink.faded((1 - share) * (1 - share) * (1 + 2 * share));
            List<Point> outer = Contour.of(edge.grown(2 * half * share - half), Contour.SMOOTH);
            mesh.band(outer, inner, at -> far, at -> near);
            inner = outer;
            before = far;
        }
    }

    void ribbon(List<Point> above, List<Point> below, Colour colour) {
        Ink full = point -> colour;
        if (above.size() <= 2) {
            mesh.ribbon(above, below, full, full);
            return;
        }
        Ink clear = full.faded(0);
        List<Point> top = nearer(above, below, pixel / 2);
        List<Point> bottom = nearer(below, above, pixel / 2);
        mesh.ribbon(top, bottom, full, full);
        mesh.ribbon(nearer(above, below, -pixel / 2), top, clear, full);
        mesh.ribbon(bottom, nearer(below, above, -pixel / 2), full, clear);
    }

    private static List<Point> nearer(List<Point> from, List<Point> to, double distance) {
        return IntStream.range(0, from.size())
                .mapToObj(at -> {
                    Point start = from.get(at);
                    Point end = to.get(at);
                    double whole = Math.hypot(end.x() - start.x(), end.y() - start.y());
                    boolean met = whole == 0 || whole <= distance * 2;
                    double share = met ? 0 : distance / whole;
                    return Contour.between(start, end, share);
                })
                .toList();
    }

    private static List<Colour> around(Stroke stroke) {
        Edges widths = stroke.widths();
        Stroke.Sides colours = stroke.colours();
        return List.of(
                shown(widths.top(), colours.top()),
                shown(widths.left(), colours.left()),
                shown(widths.bottom(), colours.bottom()),
                shown(widths.right(), colours.right()));
    }

    private static Colour shown(double width, Colour colour) {
        return width > 0 ? colour : Colour.CLEAR;
    }

    private static Corners rounder(Corners corners, double least) {
        return new Corners(
                Math.max(corners.topLeft(), least),
                Math.max(corners.topRight(), least),
                Math.max(corners.bottomRight(), least),
                Math.max(corners.bottomLeft(), least));
    }

    private double soft(Outline outline) {
        boolean straight = bent.xy() == 0 && bent.yx() == 0;
        return outline.corners().square() && straight ? 0 : pixel / 2;
    }
}
