package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.dom.Control;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.layout.Piece;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Shadows;
import io.github.akayashuu.gewebe.style.Style;

final class Letters {
    private static final double UNDER = 0.98;
    private static final double THROUGH = 0.55;
    private static final double THICKNESS = 12;
    private static final double HINT = 0.55;

    private final Canvas canvas;
    private final Measures measures;

    Letters(Canvas canvas, Measures measures) {
        this.canvas = canvas;
        this.measures = measures;
    }

    static boolean spills(Style style) {
        return !style.as(Shadows.class, Property.TEXT_SHADOW).all().isEmpty();
    }

    void draw(Piece piece, Point corner) {
        if (piece.words().isEmpty()) {
            return;
        }
        Style style = piece.style();
        Box box = piece.box().shifted(corner.x(), corner.y());
        Colour colour = style.colour(Property.COLOR);
        if (new Control(piece.owner()).hinting()) {
            colour = colour.strength((int) Math.round(colour.alpha() * HINT));
        }
        for (var shadow : style.as(Shadows.class, Property.TEXT_SHADOW).all().reversed()) {
            write(
                    piece.words(),
                    box.shifted(shadow.right(), shadow.down()),
                    style,
                    shadow.colour());
        }
        write(piece.words(), box, style, colour);
        line(box, style, colour);
    }

    private void write(String words, Box box, Style style, Colour colour) {
        if (style.length(Property.LETTER_SPACING).within(0, 0) == 0) {
            canvas.words(words, box, style.font(), colour);
            return;
        }
        for (int at = 0; at < words.length(); at++) {
            double x = measures.wide(words.substring(0, at), style);
            canvas.words(words.substring(at, at + 1), box.shifted(x, 0), style.font(), colour);
        }
    }

    private void line(Box box, Style style, Colour colour) {
        Keyword wanted = style.keyword(Property.TEXT_DECORATION);
        if (wanted == Keyword.NONE) {
            return;
        }
        double down = box.height() * (wanted == Keyword.UNDERLINE ? UNDER : THROUGH);
        double thick = Math.max(1.0 / 2, box.height() / THICKNESS);
        canvas.fill(Outline.square(new Box(box.x(), box.y() + down, box.width(), thick)), colour);
    }
}
