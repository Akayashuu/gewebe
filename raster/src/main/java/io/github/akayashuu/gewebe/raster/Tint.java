package io.github.akayashuu.gewebe.raster;

import io.github.akayashuu.gewebe.style.Colour;
import java.awt.Paint;
import java.awt.PaintContext;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Transparency;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Rectangle2D;
import java.awt.image.ColorModel;
import java.awt.image.DataBufferInt;
import java.awt.image.Raster;
import java.awt.image.WritableRaster;

interface Tint extends Paint {
    int at(double x, double y);

    default boolean level() {
        return false;
    }

    static int packed(Colour colour) {
        int packed = colour.alpha();
        for (int part : new int[] {colour.red(), colour.green(), colour.blue()}) {
            packed = packed << Byte.SIZE | part;
        }
        return packed;
    }

    @Override
    default int getTransparency() {
        return Transparency.TRANSLUCENT;
    }

    @Override
    default PaintContext createContext(
            ColorModel wanted,
            Rectangle device,
            Rectangle2D user,
            AffineTransform transform,
            RenderingHints hints) {
        try {
            return new Tiles(this, transform.createInverse());
        } catch (NoninvertibleTransformException flat) {
            return new Tiles(this, new AffineTransform());
        }
    }

    final class Tiles implements PaintContext {
        private static final double HALF = 0.5;

        private final Tint tint;
        private final AffineTransform back;
        private final boolean level;
        private WritableRaster kept = raster(1, 1);

        private Tiles(Tint tint, AffineTransform back) {
            this.tint = tint;
            this.back = back;
            this.level = tint.level() && back.getShearX() == 0 && back.getShearY() == 0;
        }

        private static WritableRaster raster(int width, int height) {
            return ColorModel.getRGBdefault().createCompatibleWritableRaster(width, height);
        }

        @Override
        public void dispose() {}

        @Override
        public ColorModel getColorModel() {
            return ColorModel.getRGBdefault();
        }

        @Override
        public Raster getRaster(int x, int y, int width, int height) {
            if (kept.getWidth() < width || kept.getHeight() < height) {
                kept = raster(width, height);
            }
            int[] pixels = ((DataBufferInt) kept.getDataBuffer()).getData();
            for (int row = 0; row < height; row++) {
                int start = row * kept.getWidth();
                double across = x + HALF;
                double down = y + row + HALF;
                double right = back.getScaleX() * across + back.getShearX() * down;
                double under = back.getShearY() * across + back.getScaleY() * down;
                right += back.getTranslateX();
                under += back.getTranslateY();
                int first = tint.at(right, under);
                for (int column = 0; column < width; column++) {
                    pixels[start + column] =
                            level
                                    ? first
                                    : tint.at(
                                            right + back.getScaleX() * column,
                                            under + back.getShearY() * column);
                }
            }
            return kept;
        }
    }
}
