package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.style.Blend;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Many;
import io.github.akayashuu.gewebe.style.Pair;
import io.github.akayashuu.gewebe.style.Picture;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Value;

final class Tiles {
    private static final int MOST = 200;
    private static final double SMALLEST = 0.25;
    private static final double CLOSE = 0.01;

    private final Canvas canvas;
    private final Measures measures;
    private final Plates plates;

    Tiles(Canvas canvas, Measures measures) {
        this.canvas = canvas;
        this.measures = measures;
        this.plates = new Plates(canvas, measures);
    }

    void draw(Style style, Outline outline) {
        Many images = style.as(Many.class, Property.BACKGROUND_IMAGE);
        for (int layer = images.each().size() - 1; layer >= 0; layer--) {
            Value image = images.at(layer);
            if (image == Keyword.NONE) {
                continue;
            }
            Value size = style.as(Many.class, Property.BACKGROUND_SIZE).at(layer);
            if (image instanceof Blend blend && whole(size)) {
                canvas.fill(outline, blend.on(outline.box().size()));
                continue;
            }
            Box area = outline.box().within(style.border());
            Size tile = tile(size, area.size(), natural(image, area.size()));
            Pair place = (Pair) style.as(Many.class, Property.BACKGROUND_POSITION).at(layer);
            double x = area.x() + place.across().within(area.width() - tile.width(), 0);
            double y = area.y() + place.down().within(area.height() - tile.height(), 0);
            Value repeat = style.as(Many.class, Property.BACKGROUND_REPEAT).at(layer);
            lay(image, outline, new Box(x, y, tile.width(), tile.height()), repeat);
        }
    }

    private static boolean whole(Value size) {
        return size instanceof Pair pair && full(pair.across()) && full(pair.down());
    }

    private static boolean full(Length length) {
        return length.automatic() || length.equals(new Length.Linear(0, 1));
    }

    private Size natural(Value image, Size area) {
        return image instanceof Picture picture ? measures.picture(picture.source()) : area;
    }

    private static Size tile(Value size, Size area, Size natural) {
        double across = area.width() / Math.max(1, natural.width());
        double down = area.height() / Math.max(1, natural.height());
        if (size instanceof Pair pair) {
            double width = pair.across().within(area.width());
            double height = pair.down().within(area.height());
            if (Double.isNaN(width) && Double.isNaN(height)) {
                return natural;
            }
            double ratio = natural.width() / Math.max(1, natural.height());
            return new Size(
                    Double.isNaN(width) ? height * ratio : width,
                    Double.isNaN(height) ? width / Math.max(CLOSE, ratio) : height);
        }
        double scale = size == Keyword.COVER ? Math.max(across, down) : Math.min(across, down);
        return new Size(natural.width() * scale, natural.height() * scale);
    }

    private void lay(Value image, Outline outline, Box tile, Value repeat) {
        if (tile.width() < SMALLEST || tile.height() < SMALLEST) {
            return;
        }
        Box box = outline.box();
        boolean across = repeat != Keyword.NO_REPEAT && repeat != Keyword.REPEAT_Y;
        boolean down = repeat != Keyword.NO_REPEAT && repeat != Keyword.REPEAT_X;
        double left = across ? first(tile.x(), box.x(), tile.width()) : tile.x();
        double top = down ? first(tile.y(), box.y(), tile.height()) : tile.y();
        int columns = across ? count(box.right() - left, tile.width()) : 1;
        int rows = down ? count(box.bottom() - top, tile.height()) : 1;
        tile(
                image,
                outline,
                new Rows(new Box(left, top, tile.width(), tile.height()), columns, rows));
    }

    private record Rows(Box first, int columns, int rows) {}

    private void tile(Value image, Outline outline, Rows all) {
        Box tile = all.first;
        Box box = outline.box();
        double left = tile.x();
        double top = tile.y();
        int columns = all.columns;
        int rows = all.rows;
        Box laid = new Box(left, top, columns * tile.width(), rows * tile.height());
        boolean cuts = !outline.corners().square() || !inside(laid, box);
        if (cuts) {
            canvas.clip(outline);
        }
        for (int at = 0; at < columns * rows; at++) {
            double x = left + at % columns * tile.width();
            double y = top + Math.floorDiv(at, columns) * tile.height();
            paint(image, new Box(x, y, tile.width(), tile.height()));
        }
        if (cuts) {
            canvas.release();
        }
    }

    private void paint(Value image, Box box) {
        if (image instanceof Picture picture) {
            plates.picture(picture.source(), box);
        } else if (image instanceof Blend blend) {
            canvas.fill(Outline.square(box), blend.on(box.size()));
        }
    }

    private static double first(double start, double edge, double step) {
        return start - Math.ceil((start - edge) / step - CLOSE) * step;
    }

    private static int count(double space, double step) {
        return Math.clamp((int) Math.ceil(space / step - CLOSE), 1, MOST);
    }

    private static boolean inside(Box laid, Box box) {
        return laid.x() >= box.x() - CLOSE
                && laid.y() >= box.y() - CLOSE
                && laid.right() <= box.right() + CLOSE
                && laid.bottom() <= box.bottom() + CLOSE;
    }
}
