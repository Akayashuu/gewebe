package io.github.akayashuu.gewebe.raster;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.paint.Outline;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Corners;

final class Halo implements Tint {
    private static final int STEPS = 256;

    private final Box box;
    private final Corners corners;
    private final double blur;
    private final int[] colours = new int[STEPS + 1];

    Halo(Outline outline, double blur, Colour colour) {
        this.box = outline.box();
        this.corners = outline.corners();
        this.blur = blur;
        for (int step = 0; step <= STEPS; step++) {
            long alpha = Math.round(colour.alpha() * step / (double) STEPS);
            colours[step] = Tint.packed(colour.strength((int) alpha));
        }
    }

    @Override
    public int at(double x, double y) {
        double inside = 1.0 / 2 - away(x, y) / blur;
        return colours[(int) Math.round(Math.clamp(inside, 0, 1) * STEPS)];
    }

    private double away(double x, double y) {
        double left = box.x() - x;
        double right = x - box.right();
        double top = box.y() - y;
        double bottom = y - box.bottom();
        double across = Math.max(left, right);
        double down = Math.max(top, bottom);
        double radius = radius(left > right, top > bottom);
        if (radius > 0 && across > -radius && down > -radius) {
            return length(across + radius, down + radius) - radius;
        }
        return Math.max(across, down);
    }

    private static double length(double across, double down) {
        return Math.sqrt(across * across + down * down);
    }

    private double radius(boolean left, boolean top) {
        if (top) {
            return left ? corners.topLeft() : corners.topRight();
        }
        return left ? corners.bottomLeft() : corners.bottomRight();
    }
}
