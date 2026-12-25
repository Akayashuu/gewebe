package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Shadows;
import io.github.akayashuu.gewebe.style.Style;
import java.util.List;

final class Surfaces {
    private final Canvas canvas;
    private final Measures measures;
    private final Plates plates;
    private final Tiles tiles;
    private final Edging edging;

    Surfaces(Canvas canvas, Measures measures) {
        this.canvas = canvas;
        this.measures = measures;
        this.plates = new Plates(canvas, measures);
        this.tiles = new Tiles(canvas, measures);
        this.edging = new Edging(canvas);
    }

    static boolean spills(Style style) {
        return !style.as(Shadows.class, Property.BOX_SHADOW).all().isEmpty() || style.outline() > 0;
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
        tiles.draw(style, outline);
        edging.draw(outline, sides(style));
        outline(style, outline);
    }

    void fitted(String source, Outline shape, Keyword fit) {
        Box box = shape.box();
        if (fit == Keyword.FILL) {
            if (shape.corners().square()) {
                plates.picture(source, box);
            } else {
                clipped(source, shape, box);
            }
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
        clipped(source, shape, placed);
    }

    private void clipped(String source, Outline shape, Box placed) {
        canvas.clip(shape);
        plates.picture(source, placed);
        canvas.release();
    }

    private void outline(Style style, Outline outline) {
        double width = style.outline();
        Colour colour = style.colour(Property.OUTLINE_COLOR);
        if (width > 0 && !colour.invisible()) {
            double away = width + style.length(Property.OUTLINE_OFFSET).within(0, 0);
            Edging.Side side =
                    new Edging.Side(width, colour, style.keyword(Property.OUTLINE_STYLE));
            edging.draw(outline.grown(away), List.of(side, side, side, side));
        }
    }

    private static List<Edging.Side> sides(Style style) {
        Edges widths = style.border();
        return List.of(
                side(style, widths.top(), Property.BORDER_TOP_COLOR, Property.BORDER_TOP_STYLE),
                side(
                        style,
                        widths.right(),
                        Property.BORDER_RIGHT_COLOR,
                        Property.BORDER_RIGHT_STYLE),
                side(
                        style,
                        widths.bottom(),
                        Property.BORDER_BOTTOM_COLOR,
                        Property.BORDER_BOTTOM_STYLE),
                side(style, widths.left(), Property.BORDER_LEFT_COLOR, Property.BORDER_LEFT_STYLE));
    }

    private static Edging.Side side(Style style, double width, Property colour, Property line) {
        return new Edging.Side(width, style.colour(colour), style.keyword(line));
    }
}
