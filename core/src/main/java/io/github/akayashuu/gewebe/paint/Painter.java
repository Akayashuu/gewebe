package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Role;
import io.github.akayashuu.gewebe.dom.State;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Caret;
import io.github.akayashuu.gewebe.layout.Fragment;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.layout.Piece;
import io.github.akayashuu.gewebe.layout.Strip;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Corners;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Draws a laid out tree on a canvas. */
public final class Painter {
    private static final double BAR = 3;
    private static final double SHORTEST_BAR = 8;
    private static final int BAR_STRENGTH = 110;
    private static final int HELD_STRENGTH = 110;
    private static final double NEAR = 16;

    private final Canvas canvas;
    private final Measures measures;
    private final Surfaces surfaces;
    private final Letters letters;
    private final Drawings drawings;
    private final Plates plates;
    private Map<Element, List<Box>> marks = Map.of();
    private @Nullable Box sight;

    /** A painter for this canvas, measuring words the same way. */
    public Painter(Canvas canvas, Measures measures, Drawings drawings) {
        this.drawings = drawings;
        this.plates = new Plates(canvas, measures);
        this.canvas = canvas;
        this.measures = measures;
        this.surfaces = new Surfaces(canvas, measures);
        this.letters = new Letters(canvas, measures);
    }

    /** Marks these boxes behind the words of each element. */
    public Painter marking(Map<Element, List<Box>> wanted) {
        marks = wanted;
        return this;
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
            canvas.fade(opacity, Reach.of(fragment, corner));
        }
        Box before = sight;
        sight = bent ? null : before;
        whole(fragment, fragment.box().shifted(corner.x(), corner.y()));
        sight = before;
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
        boolean near = near(box, NEAR);
        surface(style, box);
        if (visible && near) {
            new Widgets(canvas, style).draw(fragment.element(), box);
        }
        if (style.cuts()) {
            if (!near) {
                return;
            }
            Box inner = box.within(style.border());
            canvas.clip(new Outline(box, style.corners(box.size())).within(style.border()));
            sight = sight == null ? inner : sight.shared(inner);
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

    private void surface(Style style, Box box) {
        if (visible(style) && (near(box, NEAR) || Surfaces.spills(style))) {
            surfaces.draw(style, box);
        }
    }

    private boolean near(Box box, double around) {
        Box seen = sight;
        return seen == null
                || (box.right() + around > seen.x()
                        && box.x() - around < seen.right()
                        && box.bottom() + around > seen.y()
                        && box.y() - around < seen.bottom());
    }

    private static boolean visible(Style style) {
        return style.keyword(Property.VISIBILITY) != Keyword.HIDDEN;
    }

    private void image(Fragment fragment, Box box) {
        Role role = fragment.element().role();
        Style style = fragment.style();
        if (role == Role.DRAWING || role == Role.CANVAS) {
            Box inner = box.within(style.inset(box.width()));
            if (near(inner, NEAR) && inner.width() > 0 && inner.height() > 0) {
                plates.draw(
                        drawings.drawn(fragment.element(), inner.size(), canvas.density()), inner);
            }
        }
        if (role != Role.IMAGE) {
            return;
        }
        fragment.element()
                .attribute("src")
                .filter(source -> !source.isEmpty())
                .ifPresent(source ->
                        surfaces.fitted(
                                source,
                                new Outline(box, style.corners(box.size()))
                                        .within(style.inset(box.width())),
                                style.keyword(Property.OBJECT_FIT)));
    }

    private void inside(Fragment fragment, Box around) {
        Point scrolled = fragment.scrolled();
        Point corner = new Point(around.x() - scrolled.x(), around.y() - scrolled.y());
        for (Strip strip : fragment.inside().strips()) {
            surface(strip.style(), strip.box().shifted(corner.x(), corner.y()));
        }
        boolean writes = fragment.element().role().typed();
        if (writes && fragment.element().is(State.FOCUS)) {
            held(fragment, corner);
        }
        mark(fragment, corner);
        for (Piece piece : fragment.inside().pieces()) {
            write(piece, corner);
        }
        for (Fragment child : fragment.layers()) {
            draw(child, corner);
        }
    }

    private void mark(Fragment fragment, Point corner) {
        List<Box> marked = marks.get(fragment.element());
        if (marked != null) {
            Colour soft = fragment.style().colour(Property.ACCENT_COLOR).strength(HELD_STRENGTH);
            for (Box box : marked) {
                canvas.fill(Outline.square(box.shifted(corner.x(), corner.y())), soft);
            }
        }
    }

    private void write(Piece piece, Point corner) {
        Box line = piece.box().shifted(corner.x(), corner.y());
        boolean near = near(line, line.height()) || Letters.spills(piece.style());
        if (near && visible(piece.style())) {
            letters.draw(piece, corner);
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
