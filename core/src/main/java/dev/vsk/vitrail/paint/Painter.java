package dev.vsk.vitrail.paint;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.dom.State;
import dev.vsk.vitrail.geometry.Box;
import dev.vsk.vitrail.geometry.Edges;
import dev.vsk.vitrail.layout.Fragment;
import dev.vsk.vitrail.layout.Piece;
import dev.vsk.vitrail.layout.Typeface;
import dev.vsk.vitrail.style.Colour;
import dev.vsk.vitrail.style.Font;
import dev.vsk.vitrail.style.Picture;
import dev.vsk.vitrail.style.Property;
import dev.vsk.vitrail.style.Shadow;
import dev.vsk.vitrail.style.Style;
import dev.vsk.vitrail.style.Value;

/** Draws a laid out tree on a canvas. */
public final class Painter {
    private static final double BAR = 3;
    private static final double SHORTEST_BAR = 8;
    private static final int BAR_STRENGTH = 110;

    private final Canvas canvas;
    private final Typeface typeface;

    /** A painter for this canvas, measuring words with this typeface. */
    public Painter(Canvas canvas, Typeface typeface) {
        this.canvas = canvas;
        this.typeface = typeface;
    }

    /** Draws a fragment and everything inside it, moved by this distance. */
    public void draw(Fragment fragment, double right, double down) {
        Box box = fragment.box().shifted(right, down);
        double opacity = fragment.style().amount(Property.OPACITY);
        if (opacity <= 0) {
            return;
        }
        if (opacity < 1) {
            canvas.fade(opacity);
        }
        surface(fragment, box);
        if (fragment.cuts()) {
            canvas.clip(box.within(fragment.style().border()));
        }
        inside(fragment, box);
        if (fragment.cuts()) {
            bar(fragment, box);
            canvas.release();
        }
        if (opacity < 1) {
            canvas.restore();
        }
    }

    private void surface(Fragment fragment, Box box) {
        Style style = fragment.style();
        double half = Math.min(box.width(), box.height()) / 2;
        double round = style.length(Property.BORDER_RADIUS).within(box.width(), 0);
        double radius = Math.min(half, round);
        Shadow shadow = style.shadow();
        if (!shadow.colour().invisible()) {
            canvas.shadow(box, radius, shadow);
        }
        switch (style.value(Property.BACKGROUND)) {
            case Picture picture -> canvas.picture(picture.source(), box);
            case Colour colour when colour.invisible() -> {}
            case Value paint -> canvas.fill(box, radius, paint);
        }
        Stroke stroke = new Stroke(style.border().left(), style.colour(Property.BORDER_COLOR));
        if (stroke.width() > 0 && !stroke.colour().invisible()) {
            canvas.border(box, radius, stroke);
        }
    }

    private void inside(Fragment fragment, Box box) {
        double top = box.y() - fragment.scrolled();
        Element element = fragment.element();
        Edges inset = fragment.style().inset(box.width());
        if (element.tag().equals("img")) {
            element.attribute("src").ifPresent(source -> canvas.picture(source, box.within(inset)));
        }
        for (Piece piece : fragment.inside().pieces()) {
            Style style = piece.style();
            canvas.words(
                    piece.words(),
                    piece.box().shifted(box.x(), top),
                    style.font(),
                    style.colour(Property.COLOR));
        }
        if (element.tag().equals("input") && element.is(State.FOCUS)) {
            caret(fragment, box.within(inset));
        }
        for (Fragment child : fragment.layers()) {
            draw(child, box.x(), top);
        }
    }

    private void caret(Fragment fragment, Box inner) {
        Element element = fragment.element();
        Font font = fragment.style().font();
        String before = element.attribute("value").orElse("").substring(0, element.caret());
        double x = inner.x() + typeface.width(before, font);
        double y = inner.y() + (inner.height() - font.size()) / 2;
        canvas.fill(new Box(x, y, 1, font.size()), 0, fragment.style().colour(Property.COLOR));
    }

    private void bar(Fragment fragment, Box box) {
        double hidden = fragment.hidden();
        if (hidden <= 0) {
            return;
        }
        double share = box.height() / (box.height() + hidden);
        double height = Math.max(SHORTEST_BAR, box.height() * share);
        double y = box.y() + (box.height() - height) * fragment.scrolled() / hidden;
        double x = box.x() + box.width() - BAR - 1;
        Colour ink = fragment.style().colour(Property.COLOR);
        Colour soft = new Colour(ink.red(), ink.green(), ink.blue(), BAR_STRENGTH);
        canvas.fill(new Box(x, y, BAR, height), BAR / 2, soft);
    }
}
