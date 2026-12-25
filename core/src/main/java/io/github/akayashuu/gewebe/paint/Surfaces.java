package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Gradient;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Picture;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Shadows;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Value;

final class Surfaces {
    private static final int MOST_TILES = 64;

    private final Canvas canvas;
    private final Measures measures;

    Surfaces(Canvas canvas, Measures measures) {
        this.canvas = canvas;
        this.measures = measures;
    }

    static boolean spills(Style style) {
        return !style.as(Shadows.class, Property.BOX_SHADOW).all().isEmpty()
                || style.length(Property.OUTLINE_WIDTH).within(0, 0) > 0;
    }

    void draw(Style style, Box box) {
        Outline outline = new Outline(box, style.corners(box.size()));
        for (var shadow : style.as(Shadows.class, Property.BOX_SHADOW).all().reversed()) {
            if (!shadow.colour().invisible()) {
                canvas.shadow(outline, shadow);
            }
        }
        Colour colour = style.colour(Property.BACKGROUND_COLOR);
        if (!colour.invisible()) {
            canvas.fill(outline, colour);
        }
        Value image = style.value(Property.BACKGROUND_IMAGE);
        if (image instanceof Gradient gradient) {
            canvas.fill(outline, gradient);
        } else if (image instanceof Picture picture) {
            background(picture.source(), style, box);
        }
        Stroke stroke = new Stroke(style.border(), colours(style));
        if (!stroke.invisible()) {
            canvas.border(outline, stroke);
        }
        outline(style, outline);
    }

    void fitted(String source, Box box, Keyword fit) {
        if (fit == Keyword.FILL) {
            canvas.picture(source, box);
            return;
        }
        Size natural = measures.picture(source);
        double across = box.width() / Math.max(1, natural.width());
        double down = box.height() / Math.max(1, natural.height());
        double scale = 1;
        if (fit == Keyword.COVER) {
            scale = Math.max(across, down);
        } else if (fit == Keyword.CONTAIN) {
            scale = Math.min(across, down);
        }
        double width = natural.width() * scale;
        double height = natural.height() * scale;
        Box placed =
                new Box(
                        box.x() + (box.width() - width) / 2,
                        box.y() + (box.height() - height) / 2,
                        width,
                        height);
        clipped(source, box, placed);
    }

    private void clipped(String source, Box box, Box placed) {
        canvas.clip(box);
        canvas.picture(source, placed);
        canvas.release();
    }

    private void background(String source, Style style, Box box) {
        Keyword size = style.keyword(Property.BACKGROUND_SIZE);
        if (size != Keyword.AUTO) {
            fitted(source, box, size);
            return;
        }
        Keyword repeat = style.keyword(Property.BACKGROUND_REPEAT);
        Size natural = measures.picture(source);
        boolean across = repeat == Keyword.REPEAT || repeat == Keyword.REPEAT_X;
        boolean down = repeat == Keyword.REPEAT || repeat == Keyword.REPEAT_Y;
        int columns = across ? tiles(box.width(), natural.width()) : 1;
        int rows = down ? tiles(box.height(), natural.height()) : 1;
        canvas.clip(box);
        for (int tile = 0; tile < columns * rows; tile++) {
            double x = box.x() + tile % columns * natural.width();
            double y = box.y() + Math.floorDiv(tile, columns) * natural.height();
            canvas.picture(source, new Box(x, y, natural.width(), natural.height()));
        }
        canvas.release();
    }

    private static int tiles(double space, double size) {
        return Math.clamp((int) Math.ceil(space / Math.max(1, size)), 1, MOST_TILES);
    }

    private void outline(Style style, Outline outline) {
        double width = style.length(Property.OUTLINE_WIDTH).within(0, 0);
        Colour colour = style.colour(Property.OUTLINE_COLOR);
        if (width > 0 && !colour.invisible()) {
            double away = width + style.length(Property.OUTLINE_OFFSET).within(0, 0);
            canvas.border(outline.grown(away), Stroke.even(width, colour));
        }
    }

    private static Stroke.Sides colours(Style style) {
        return new Stroke.Sides(
                style.colour(Property.BORDER_TOP_COLOR),
                style.colour(Property.BORDER_RIGHT_COLOR),
                style.colour(Property.BORDER_BOTTOM_COLOR),
                style.colour(Property.BORDER_LEFT_COLOR));
    }
}
