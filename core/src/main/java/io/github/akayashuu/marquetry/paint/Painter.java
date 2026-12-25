package io.github.akayashuu.marquetry.paint;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Role;
import io.github.akayashuu.marquetry.dom.State;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Matrix;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.layout.Caret;
import io.github.akayashuu.marquetry.layout.Fragment;
import io.github.akayashuu.marquetry.layout.Measures;
import io.github.akayashuu.marquetry.layout.Piece;
import io.github.akayashuu.marquetry.layout.Strip;
import io.github.akayashuu.marquetry.style.Colour;
import io.github.akayashuu.marquetry.style.Corners;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;

/** Draws a laid out tree on a canvas. */
public final class Painter {
    private static final double BAR = 3;
    private static final double SHORTEST_BAR = 8;
    private static final int BAR_STRENGTH = 110;
    private static final int HELD_STRENGTH = 110;

    private final Canvas canvas;
    private final Measures measures;
    private final Surfaces surfaces;
    private final Letters letters;

    /** A painter for this canvas, measuring words the same way. */
    public Painter(Canvas canvas, Measures measures) {
        this.canvas = canvas;
        this.measures = measures;
        this.surfaces = new Surfaces(canvas, measures);
        this.letters = new Letters(canvas, measures);
    }

    /** Draws a fragment and everything inside it, its parent having its corner there. */
    public void draw(Fragment fragment, Point corner) {
        double opacity = Math.min(1, fragment.style().amount(Property.OPACITY));
        if (opacity <= 0) {
            return;
        }
        Matrix matrix = fragment.matrix();
        boolean bent = !matrix.equals(Matrix.NONE);
        if (bent) {
            canvas.bend(
                    Matrix.move(corner.x(), corner.y())
                            .around(matrix)
                            .around(Matrix.move(-corner.x(), -corner.y())));
        }
        if (opacity < 1) {
            canvas.fade(opacity);
        }
        whole(fragment, fragment.box().shifted(corner.x(), corner.y()));
        if (opacity < 1) {
            canvas.restore();
        }
        if (bent) {
            canvas.straighten();
        }
    }

    private void whole(Fragment fragment, Box box) {
        Style style = fragment.style();
        boolean visible = visible(style);
        if (visible) {
            surfaces.draw(style, box);
            new Widgets(canvas, style).draw(fragment.element(), box);
        }
        if (style.cuts()) {
            canvas.clip(box.within(style.border()));
        }
        if (visible) {
            image(fragment, box);
        }
        inside(fragment, box);
        if (style.cuts()) {
            bars(fragment, box);
            canvas.release();
        }
    }

    private static boolean visible(Style style) {
        return style.keyword(Property.VISIBILITY) != Keyword.HIDDEN;
    }

    private void image(Fragment fragment, Box box) {
        if (fragment.element().role() != Role.IMAGE) {
            return;
        }
        Style style = fragment.style();
        fragment.element()
                .attribute("src")
                .filter(source -> !source.isEmpty())
                .ifPresent(source ->
                        surfaces.fitted(
                                source,
                                box.within(style.inset(box.width())),
                                style.keyword(Property.OBJECT_FIT)));
    }

    private void inside(Fragment fragment, Box box) {
        Point scrolled = fragment.scrolled();
        Point corner = new Point(box.x() - scrolled.x(), box.y() - scrolled.y());
        for (Strip strip : fragment.inside().strips()) {
            if (visible(strip.style())) {
                surfaces.draw(strip.style(), strip.box().shifted(corner.x(), corner.y()));
            }
        }
        boolean writes = fragment.element().role().typed();
        if (writes && fragment.element().is(State.FOCUS)) {
            held(fragment, corner);
        }
        for (Piece piece : fragment.inside().pieces()) {
            if (visible(piece.style())) {
                letters.draw(piece, corner);
            }
        }
        for (Fragment child : fragment.layers()) {
            draw(child, corner);
        }
    }

    private void held(Fragment fragment, Point corner) {
        Element element = fragment.element();
        Style style = fragment.style();
        Caret caret = new Caret(fragment, measures);
        Colour soft = style.colour(Property.ACCENT_COLOR).strength(HELD_STRENGTH);
        for (Box box : caret.held(element.selection())) {
            canvas.fill(Outline.square(box.shifted(corner.x(), corner.y())), soft);
        }
        Box mark = caret.at(element.selection().caret()).shifted(corner.x(), corner.y());
        canvas.fill(Outline.square(mark), style.colour(Property.CARET_COLOR));
    }

    private void bars(Fragment fragment, Box box) {
        Size hidden = fragment.scrollable();
        Point scrolled = fragment.scrolled();
        Colour soft = fragment.style().colour(Property.COLOR).strength(BAR_STRENGTH);
        if (hidden.height() > 0) {
            double height = length(box.height(), hidden.height());
            double y = box.y() + (box.height() - height) * scrolled.y() / hidden.height();
            bar(new Box(box.right() - BAR - 1, y, BAR, height), soft);
        }
        if (hidden.width() > 0) {
            double width = length(box.width(), hidden.width());
            double x = box.x() + (box.width() - width) * scrolled.x() / hidden.width();
            bar(new Box(x, box.bottom() - BAR - 1, width, BAR), soft);
        }
    }

    private static double length(double shown, double hidden) {
        return Math.max(SHORTEST_BAR, shown * shown / (shown + hidden));
    }

    private void bar(Box box, Colour colour) {
        double round = BAR / 2;
        canvas.fill(new Outline(box, new Corners(round, round, round, round)), colour);
    }
}
