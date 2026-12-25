package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.layout.Fragment;
import io.github.akayashuu.gewebe.layout.Piece;
import io.github.akayashuu.gewebe.layout.Strip;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Shadows;
import io.github.akayashuu.gewebe.style.Style;

final class Reach {
    private Reach() {}

    static Box of(Fragment fragment, Point corner) {
        Box box = fragment.box().shifted(corner.x(), corner.y());
        Style style = fragment.style();
        Box reached = spilled(box, style);
        if (style.cuts()) {
            return reached;
        }
        Point scrolled = fragment.scrolled();
        Point start = new Point(box.x() - scrolled.x(), box.y() - scrolled.y());
        for (Piece piece : fragment.inside().pieces()) {
            Box words = piece.box().shifted(start.x(), start.y());
            double around = words.height() + spill(piece.style(), Property.TEXT_SHADOW);
            reached = reached.around(words.within(Edges.all(-around)));
        }
        for (Strip strip : fragment.inside().strips()) {
            Box band = strip.box().shifted(start.x(), start.y());
            reached = reached.around(spilled(band, strip.style()));
        }
        for (Fragment child : fragment.layers()) {
            reached = reached.around(bent(child, start));
        }
        return reached;
    }

    private static Box bent(Fragment child, Point start) {
        Matrix matrix = child.matrix();
        Box reached = of(child, new Point(0, 0));
        Box turned = matrix.equals(Matrix.NONE) ? reached : matrix.around(reached);
        return turned.shifted(start.x(), start.y());
    }

    private static Box spilled(Box box, Style style) {
        double outline =
                style.outline() + Math.max(0, style.length(Property.OUTLINE_OFFSET).within(0, 0));
        double away = Math.max(spill(style, Property.BOX_SHADOW), outline) + 1;
        return box.within(Edges.all(-away));
    }

    private static double spill(Style style, Property property) {
        double away = 0;
        for (Shadows.Shadow shadow : style.as(Shadows.class, property).all()) {
            double moved = Math.max(Math.abs(shadow.right()), Math.abs(shadow.down()));
            away = Math.max(away, moved + shadow.blur() + shadow.spread());
        }
        return away;
    }
}
