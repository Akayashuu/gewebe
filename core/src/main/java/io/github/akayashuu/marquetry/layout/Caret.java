package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.dom.Selection;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.style.Property;
import java.util.ArrayList;
import java.util.List;

/** Finds the places of the characters of a field, from the corner of its content. */
public record Caret(Fragment field, Measures measures) {
    /** The thin box where typed characters go. */
    public Box at(int position) {
        Piece piece = holding(position);
        double x = piece.box().x() + before(piece, position - piece.run().start());
        return new Box(x, piece.box().y(), 1, piece.box().height());
    }

    /** The rank of the character closest to a point. */
    public int nearest(Point point) {
        Piece closest = holding(0);
        double least = Double.POSITIVE_INFINITY;
        for (Piece piece : field.inside().pieces()) {
            double middle = piece.box().y() + piece.box().height() / 2;
            double away = Math.abs(point.y() - middle);
            if (away < least) {
                least = away;
                closest = piece;
            }
        }
        int rank = 0;
        int length = closest.words().length();
        double wanted = point.x() - closest.box().x();
        while (rank < length && (before(closest, rank) + before(closest, rank + 1)) / 2 < wanted) {
            rank++;
        }
        return closest.run().start() + rank;
    }

    /** The boxes around the characters held. */
    public List<Box> held(Selection selection) {
        List<Box> held = new ArrayList<>();
        for (Piece piece : field.inside().pieces()) {
            int from = Math.max(selection.first(), piece.run().start());
            int to = Math.min(selection.last(), piece.run().end());
            if (from < to) {
                double left = before(piece, from - piece.run().start());
                double right = before(piece, to - piece.run().start());
                Box box = piece.box();
                held.add(new Box(box.x() + left, box.y(), right - left, box.height()));
            }
        }
        return held;
    }

    private double before(Piece piece, int count) {
        int kept = Math.clamp(count, 0, piece.words().length());
        return measures.wide(piece.words().substring(0, kept), piece.style());
    }

    private Piece holding(int position) {
        Piece found = null;
        for (Piece piece : field.inside().pieces()) {
            if (found == null || piece.run().start() <= position) {
                found = piece;
            }
        }
        return found == null ? empty() : found;
    }

    private Piece empty() {
        Edges inset = field.style().inset(field.box().width());
        double letters = field.style().length(Property.FONT_SIZE).within(0);
        double top = inset.top() + (field.style().lineHeight() - letters) / 2;
        Box box = new Box(inset.left(), top, 0, letters);
        return new Piece(field.element(), field.style(), new Piece.Run("", 0), box);
    }
}
