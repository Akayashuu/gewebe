package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Selection;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** All the words of an interface that can be selected, one after the other. */
public final class Passage {
    private static final double AWAY = 1000;

    private record Part(Fragment fragment, Matrix place, Piece piece, int start) {
        int end() {
            return start + piece.words().length();
        }
    }

    private final Measures measures;
    private final List<Part> parts = new ArrayList<>();
    private final StringBuilder text = new StringBuilder();

    /** Reads the words of a laid out tree. */
    public Passage(Fragment root, Measures measures) {
        this.measures = measures;
        read(root, Matrix.NONE);
    }

    /** The words, with a line for each block. */
    public String text() {
        return text.toString();
    }

    /** The place between two characters closest to a point. */
    public int nearest(Point point) {
        int nearest = 0;
        double least = Double.POSITIVE_INFINITY;
        for (Part part : parts) {
            Point inside = part.place.undo(point);
            Box box = part.piece.box();
            double across = Math.max(box.x() - inside.x(), inside.x() - box.right());
            double down = Math.max(box.y() - inside.y(), inside.y() - box.bottom());
            double away = Math.max(0, across) + Math.max(0, down) * AWAY;
            if (away < least) {
                least = away;
                nearest = part.start + rank(part.piece, inside.x() - box.x());
            }
        }
        return nearest;
    }

    /** The boxes around the characters held, inside the fragment of each element. */
    public Map<Element, List<Box>> held(Selection selection) {
        Map<Element, List<Box>> held = new HashMap<>();
        for (int at = 0; at < parts.size(); at++) {
            Part part = parts.get(at);
            int from = Math.max(selection.first(), part.start) - part.start;
            int to = Math.min(selection.last(), part.end()) - part.start;
            if (from < to) {
                Box box = part.piece.box();
                double left = box.x() + before(part.piece, from);
                double right = box.x() + before(part.piece, to);
                if (at + 1 < parts.size() && selection.last() > part.end()) {
                    right = joined(part, parts.get(at + 1), right);
                }
                held.computeIfAbsent(part.fragment.element(), one -> new ArrayList<>())
                        .add(new Box(left, box.y(), right - left, box.height()));
            }
        }
        return held;
    }

    /** The places of the characters written inside an element. */
    public Selection inside(Element element) {
        int from = Integer.MAX_VALUE;
        int to = 0;
        for (Part part : parts) {
            Element owner = part.piece.owner();
            if (owner == element || owner.ancestors().contains(element)) {
                from = Math.min(from, part.start);
                to = Math.max(to, part.end());
            }
        }
        return from < to ? new Selection(from, to) : Selection.START;
    }

    private static double joined(Part part, Part next, double right) {
        boolean beside =
                part.fragment.element() == next.fragment.element() && level(part.piece, next.piece);
        return beside ? Math.max(right, next.piece.box().x()) : right;
    }

    private static boolean level(Piece one, Piece other) {
        return other.box().y() < one.box().bottom()
                && other.box().bottom() > one.box().y()
                && other.box().x() >= one.box().x();
    }

    private void read(Fragment fragment, Matrix outside) {
        if (fragment.element().role().typed()) {
            return;
        }
        Box box = fragment.box();
        Point scrolled = fragment.scrolled();
        Matrix inner =
                outside.around(fragment.matrix())
                        .around(Matrix.move(box.x() - scrolled.x(), box.y() - scrolled.y()));
        List<Fragment> children = fragment.layers();
        int next = 0;
        for (Piece piece : fragment.inside().pieces()) {
            while (next < children.size() && precedes(children.get(next).box(), piece.box())) {
                read(children.get(next), inner);
                next++;
            }
            add(fragment, inner, piece);
        }
        for (Fragment child : children.subList(next, children.size())) {
            read(child, inner);
        }
    }

    private static boolean precedes(Box box, Box piece) {
        return box.bottom() <= piece.y() || (box.y() < piece.bottom() && box.right() <= piece.x());
    }

    private void add(Fragment fragment, Matrix place, Piece piece) {
        if (piece.words().isEmpty() || !selectable(piece.style())) {
            return;
        }
        if (!parts.isEmpty()) {
            text.append(between(parts.getLast(), fragment, piece));
        }
        parts.add(new Part(fragment, place, piece, text.length()));
        text.append(piece.words());
    }

    private static String between(Part last, Fragment fragment, Piece piece) {
        if (last.fragment.element() != fragment.element()) {
            return "\n";
        }
        if (level(last.piece, piece)) {
            return piece.box().x() - last.piece.box().right() > 1.0 / 2 ? " " : "";
        }
        return Runs.keepsEnds(piece.style()) ? "\n" : " ";
    }

    private static boolean selectable(Style style) {
        return style.keyword(Property.USER_SELECT) != Keyword.NONE
                && style.keyword(Property.VISIBILITY) != Keyword.HIDDEN;
    }

    private int rank(Piece piece, double wanted) {
        int rank = 0;
        int length = piece.words().length();
        while (rank < length && (before(piece, rank) + before(piece, rank + 1)) / 2 < wanted) {
            rank++;
        }
        return rank;
    }

    private double before(Piece piece, int count) {
        return measures.wide(piece.words().substring(0, count), piece.style());
    }
}
