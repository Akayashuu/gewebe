package dev.vsk.vitrail.fabric;

import dev.vsk.vitrail.geometry.Box;
import dev.vsk.vitrail.style.Colour;
import dev.vsk.vitrail.style.Gradient;
import dev.vsk.vitrail.style.Value;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

final class Mesh {
    private static final double UPRIGHT = 90;

    private final VertexConsumer vertices;
    private final Matrix4f place;
    private final float depth;

    @FunctionalInterface
    interface Ink {
        Colour at(double x, double y);
    }

    Mesh(VertexConsumer vertices, Matrix4f place, double depth) {
        this.vertices = vertices;
        this.place = place;
        this.depth = (float) depth;
    }

    static Ink ink(Box box, Value paint) {
        return switch (paint) {
            case Colour colour -> (x, y) -> colour;
            case Gradient gradient -> blend(box, gradient);
            default -> (x, y) -> Colour.CLEAR;
        };
    }

    static Ink faded(Ink ink, double share) {
        return (x, y) -> {
            Colour colour = ink.at(x, y);
            int alpha = (int) Math.round(colour.alpha() * share);
            return new Colour(colour.red(), colour.green(), colour.blue(), alpha);
        };
    }

    void solid(Contour contour, Ink ink) {
        int points = contour.points();
        for (int point = 1; point + 2 < points; point += 2) {
            corner(contour, 0, ink);
            corner(contour, point, ink);
            corner(contour, point + 1, ink);
            corner(contour, point + 2, ink);
        }
    }

    void band(Contour outer, Ink outside, Contour inner, Ink inside) {
        for (int point = 0; point < outer.points(); point++) {
            corner(outer, point, outside);
            corner(outer, point + 1, outside);
            corner(inner, point + 1, inside);
            corner(inner, point, inside);
        }
    }

    private void corner(Contour contour, int point, Ink ink) {
        double x = contour.x(point);
        double y = contour.y(point);
        vertices.vertex(place, (float) x, (float) y, depth).color(ink.at(x, y).packed());
    }

    private static Ink blend(Box box, Gradient gradient) {
        double angle = Math.toRadians(gradient.degrees() - UPRIGHT);
        double alongX = Math.cos(angle);
        double alongY = Math.sin(angle);
        double length = Math.abs(alongX) * box.width() + Math.abs(alongY) * box.height();
        double middleX = box.x() + box.width() / 2;
        double middleY = box.y() + box.height() / 2;
        return (x, y) -> {
            double along = (x - middleX) * alongX + (y - middleY) * alongY;
            double progress = Math.clamp(along / Math.max(1, length) + 1.0 / 2, 0, 1);
            return gradient.from().mixed(gradient.to(), progress);
        };
    }
}
