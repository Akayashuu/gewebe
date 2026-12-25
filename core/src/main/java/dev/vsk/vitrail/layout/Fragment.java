package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.geometry.Box;
import dev.vsk.vitrail.style.Keyword;
import dev.vsk.vitrail.style.Property;
import dev.vsk.vitrail.style.Style;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** An element with its place, measured from the corner of its parent. */
public record Fragment(Element element, Style style, Box box, Inside inside) {
    /** What a fragment contains, and how far down it goes. */
    public record Inside(List<Fragment> children, List<Piece> pieces, double depth) {
        /** Copies the children and the pieces. */
        public Inside {
            children = List.copyOf(children);
            pieces = List.copyOf(pieces);
        }
    }

    /** The children from the one drawn first to the one drawn last. */
    public List<Fragment> layers() {
        return inside.children.stream()
                .sorted(Comparator.comparingDouble(child -> child.style.amount(Property.Z_INDEX)))
                .toList();
    }

    /** Whether what goes past the box is hidden. */
    public boolean cuts() {
        return style.keyword(Property.OVERFLOW) != Keyword.VISIBLE;
    }

    /** How far the content can scroll. */
    public double hidden() {
        return style.keyword(Property.OVERFLOW) == Keyword.SCROLL
                ? Math.max(0, inside.depth - box.height())
                : 0;
    }

    /** How far the content is scrolled, never past its end. */
    public double scrolled() {
        return Math.clamp(element.scroll(), 0, hidden());
    }

    /** The deepest element at this point, measured from the corner of the parent. */
    public Optional<Element> at(double x, double y) {
        boolean inBox = box.contains(x, y);
        if (cuts() && !inBox) {
            return Optional.empty();
        }
        double innerX = x - box.x();
        double innerY = y - box.y() + scrolled();
        for (Fragment child : layers().reversed()) {
            Optional<Element> found = child.at(innerX, innerY);
            if (found.isPresent()) {
                return found;
            }
        }
        for (Piece piece : inside.pieces) {
            if (piece.box().contains(innerX, innerY)) {
                return Optional.of(piece.owner());
            }
        }
        return inBox ? Optional.of(element) : Optional.empty();
    }

    /** The fragment of an element, with its place measured from the interface corner. */
    public Optional<Fragment> of(Element wanted) {
        if (element == wanted) {
            return Optional.of(this);
        }
        for (Fragment child : inside.children) {
            Optional<Fragment> found = child.of(wanted);
            if (found.isPresent()) {
                return found.map(inner -> inner.shifted(box.x(), box.y() - scrolled()));
            }
        }
        return Optional.empty();
    }

    Fragment shifted(double right, double down) {
        return new Fragment(element, style, box.shifted(right, down), inside);
    }
}
