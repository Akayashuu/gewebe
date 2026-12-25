package io.github.akayashuu.gewebe.raster;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.paint.Outline;
import io.github.akayashuu.gewebe.vector.Sprite;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.DataBufferInt;
import java.awt.image.Raster;
import java.awt.image.WritableRaster;

record Pixels(double scale) {
    private static final double CLOSE = 1e-4;
    private static final int RED = 0xFF0000;
    private static final int GREEN = 0xFF00;
    private static final int BLUE = 0xFF;
    private static final int ALPHA = 0xFF000000;

    static BufferedImage image(Sprite sprite) {
        int[] pixels = sprite.pixels();
        ColorModel colours = ColorModel.getRGBdefault();
        WritableRaster raster =
                Raster.createPackedRaster(
                        new DataBufferInt(pixels, pixels.length),
                        sprite.width(),
                        sprite.height(),
                        sprite.width(),
                        new int[] {RED, GREEN, BLUE, ALPHA},
                        null);
        return new BufferedImage(colours, raster, colours.isAlphaPremultiplied(), null);
    }

    boolean whole(double place) {
        double pixels = place * scale;
        return Math.abs(pixels - Math.rint(pixels)) < CLOSE;
    }

    boolean whole(Box box) {
        return whole(box.x()) && whole(box.y()) && whole(box.right()) && whole(box.bottom());
    }

    Outline snapped(Outline outline) {
        Box box = outline.box();
        if (whole(box)) {
            return outline;
        }
        double left = nearest(box.x());
        double top = nearest(box.y());
        double width = length(box.width(), nearest(box.right()) - left);
        double height = length(box.height(), nearest(box.bottom()) - top);
        return new Outline(
                new Box(left, top, width, height), outline.corners().fitting(width, height));
    }

    Edges snapped(Edges widths) {
        return new Edges(
                thickness(widths.top()),
                thickness(widths.right()),
                thickness(widths.bottom()),
                thickness(widths.left()));
    }

    private double nearest(double place) {
        return Math.floor(place * scale + 1.0 / 2) / scale;
    }

    private double length(double wanted, double found) {
        return wanted > 0 ? Math.max(1 / scale, found) : 0;
    }

    private double thickness(double width) {
        return width > 0 ? Math.max(1, Math.floor(width * scale + CLOSE)) / scale : 0;
    }
}
