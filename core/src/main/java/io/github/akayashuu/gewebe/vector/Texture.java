package io.github.akayashuu.gewebe.vector;

import io.github.akayashuu.gewebe.geometry.Matrix;

/** The pixels of a sprite as a shade, one unit for each pixel. */
public final class Texture implements Shade {
    private static final int BYTE = 8;
    private static final int MASK = 0xFF;
    private static final int ALPHA = 24;
    private static final double HALF = 0.5;

    /** What is found outside the sprite. */
    public enum Tiling {
        /** The closest pixel. */
        EDGE,
        /** The sprite again, in both directions. */
        BOTH,
        /** The sprite again beside it, and nothing above and below. */
        ACROSS,
        /** The sprite again above and below, and nothing beside it. */
        DOWN,
        /** Nothing. */
        NONE
    }

    /** What is found between two pixels. */
    public enum Grain {
        /** A mix of both. */
        SMOOTH,
        /** The closest one. */
        SHARP
    }

    private final Sprite sprite;
    private final Tiling tiling;
    private final Grain grain;

    /** A shade made of these pixels. */
    public Texture(Sprite sprite, Tiling tiling, Grain grain) {
        this.sprite = sprite;
        this.tiling = tiling;
        this.grain = grain;
    }

    /** The texture once transformed, made smaller first when it has to be. */
    public Shade placed(Matrix matrix) {
        Sprite small = sprite;
        Matrix place = matrix;
        boolean smooth = grain == Grain.SMOOTH;
        while (smooth && Math.abs(place.surface()) <= HALF * HALF && small.width() > 1) {
            Sprite half = half(small);
            place =
                    place.around(
                            Matrix.grow(
                                    (double) small.width() / half.width(),
                                    (double) small.height() / half.height()));
            small = half;
        }
        return new Texture(small, tiling, grain).bent(place);
    }

    @Override
    public int at(double x, double y) {
        if (grain == Grain.SHARP) {
            return pixel((int) Math.floor(x), (int) Math.floor(y));
        }
        int left = (int) Math.floor(x - HALF);
        int top = (int) Math.floor(y - HALF);
        double across = x - HALF - left;
        double down = y - HALF - top;
        int above = mixed(pixel(left, top), pixel(left + 1, top), across);
        int below = mixed(pixel(left, top + 1), pixel(left + 1, top + 1), across);
        return mixed(above, below, down);
    }

    private int pixel(int x, int y) {
        int across = index(x, sprite.width(), tiling == Tiling.BOTH || tiling == Tiling.ACROSS);
        int down = index(y, sprite.height(), tiling == Tiling.BOTH || tiling == Tiling.DOWN);
        return across < 0 || down < 0 ? 0 : sprite.pixels()[down * sprite.width() + across];
    }

    private int index(int at, int count, boolean again) {
        if (again) {
            return Math.floorMod(at, count);
        }
        if (tiling == Tiling.EDGE) {
            return Math.clamp(at, 0, count - 1);
        }
        return at < count ? at : -1;
    }

    private static int mixed(int one, int other, double share) {
        if (one == other || share <= 0) {
            return one;
        }
        double mine = (one >>> ALPHA) * (1 - share);
        double its = (other >>> ALPHA) * share;
        double alpha = mine + its;
        if (alpha <= 0) {
            return 0;
        }
        int all = (int) Math.round(alpha) << ALPHA;
        for (int shift = 0; shift < ALPHA; shift += BYTE) {
            double sum = ((one >>> shift) & MASK) * mine + ((other >>> shift) & MASK) * its;
            all |= (int) Math.round(sum / alpha) << shift;
        }
        return all;
    }

    private static Sprite half(Sprite sprite) {
        Sprite half = new Sprite(Math.max(1, sprite.width() / 2), Math.max(1, sprite.height() / 2));
        Texture whole = new Texture(sprite, Tiling.EDGE, Grain.SMOOTH);
        double across = (double) sprite.width() / half.width();
        double down = (double) sprite.height() / half.height();
        for (int y = 0; y < half.height(); y++) {
            for (int x = 0; x < half.width(); x++) {
                half.pixels()[y * half.width() + x] =
                        whole.at((x + HALF) * across, (y + HALF) * down);
            }
        }
        return half;
    }
}
