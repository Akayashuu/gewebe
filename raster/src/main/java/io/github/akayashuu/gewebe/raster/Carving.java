package io.github.akayashuu.gewebe.raster;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.image.BufferedImage;
import java.util.List;

final class Carving {
    private static final int ALPHA = 24;
    private static final int BYTE = 8;
    private static final int MASK = 0xFF;

    private record Spot(Rectangle place, BufferedImage before) {}

    private final BufferedImage image;
    private final Shape kept;
    private final List<Spot> spots;
    private double opacity = 1;

    Carving(BufferedImage image, Shape kept, List<Rectangle> places) {
        this.image = image;
        this.kept = kept;
        Rectangle all = new Rectangle(image.getWidth(), image.getHeight());
        this.spots =
                places.stream()
                        .map(all::intersection)
                        .filter(place -> !place.isEmpty())
                        .map(place -> new Spot(place, copied(image, place)))
                        .toList();
    }

    Carving faded(double wanted) {
        opacity = wanted;
        return this;
    }

    void finish() {
        for (Spot spot : spots) {
            Rectangle place = spot.place;
            int[] before = pixels(spot.before, new Rectangle(place.width, place.height));
            int[] after = pixels(image, place);
            int[] cover = cover(place);
            for (int at = 0; at < after.length; at++) {
                after[at] =
                        mixed(
                                before[at],
                                after[at],
                                (int) Math.round((cover[at] >>> ALPHA) * opacity));
            }
            image.setRGB(place.x, place.y, place.width, place.height, after, 0, place.width);
        }
    }

    private int[] cover(Rectangle place) {
        BufferedImage mask =
                new BufferedImage(place.width, place.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pen = mask.createGraphics();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        pen.translate(-place.x, -place.y);
        pen.setPaint(Color.WHITE);
        pen.fill(kept);
        pen.dispose();
        return pixels(mask, new Rectangle(place.width, place.height));
    }

    private static BufferedImage copied(BufferedImage image, Rectangle place) {
        BufferedImage copy =
                new BufferedImage(place.width, place.height, BufferedImage.TYPE_INT_ARGB);
        int[] pixels = pixels(image, place);
        copy.setRGB(0, 0, place.width, place.height, pixels, 0, place.width);
        return copy;
    }

    private static int[] pixels(BufferedImage image, Rectangle place) {
        return image.getRGB(place.x, place.y, place.width, place.height, null, 0, place.width);
    }

    private static int mixed(int before, int after, int cover) {
        if (cover == MASK || before == after) {
            return after;
        }
        if (cover == 0) {
            return before;
        }
        int under = (before >>> ALPHA) * (MASK - cover);
        int over = (after >>> ALPHA) * cover;
        int whole = under + over;
        if (whole == 0) {
            return 0;
        }
        int packed = Math.round((float) whole / MASK) << ALPHA;
        for (int shift = 0; shift < ALPHA; shift += BYTE) {
            int from = (before >>> shift) & MASK;
            int to = (after >>> shift) & MASK;
            packed |= ((from * under + to * over + whole / 2) / whole) << shift;
        }
        return packed;
    }
}
