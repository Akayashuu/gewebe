package io.github.akayashuu.marquetry.raster;

import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.style.Gradient;
import java.awt.Color;
import java.awt.LinearGradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;

final class Blends {
    private static final double UPRIGHT = 90;
    private static final int SAMPLES = 64;
    private static final Point2D CENTER = new Point2D.Double(0, 0);

    private Blends() {}

    static Paint of(Box box, Gradient gradient) {
        float[] places = new float[SAMPLES + 1];
        Color[] colours = new Color[SAMPLES + 1];
        for (int at = 0; at <= SAMPLES; at++) {
            places[at] = at / (float) SAMPLES;
            colours[at] = ImageCanvas.color(gradient.at(places[at]));
        }
        return switch (gradient.shape()) {
            case LINEAR -> linear(box, gradient.degrees(), places, colours);
            case RADIAL -> radial(box, places, colours);
        };
    }

    private static Paint linear(Box box, double degrees, float[] places, Color[] colours) {
        double angle = Math.toRadians(degrees - UPRIGHT);
        double alongX = Math.cos(angle);
        double alongY = Math.sin(angle);
        double half =
                Math.max(1, Math.abs(alongX) * box.width() + Math.abs(alongY) * box.height()) / 2;
        double middleX = box.x() + box.width() / 2;
        double middleY = box.y() + box.height() / 2;
        return new LinearGradientPaint(
                new Point2D.Double(middleX - alongX * half, middleY - alongY * half),
                new Point2D.Double(middleX + alongX * half, middleY + alongY * half),
                places,
                colours);
    }

    private static Paint radial(Box box, float[] places, Color[] colours) {
        AffineTransform place =
                AffineTransform.getTranslateInstance(
                        box.x() + box.width() / 2, box.y() + box.height() / 2);
        double reach = Math.sqrt(2) / 2;
        place.scale(Math.max(1, box.width()) * reach, Math.max(1, box.height()) * reach);
        return new RadialGradientPaint(
                CENTER,
                1,
                CENTER,
                places,
                colours,
                MultipleGradientPaint.CycleMethod.NO_CYCLE,
                MultipleGradientPaint.ColorSpaceType.SRGB,
                place);
    }
}
