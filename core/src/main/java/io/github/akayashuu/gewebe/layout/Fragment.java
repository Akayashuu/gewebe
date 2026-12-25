package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Transform;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;

/** An element with its place, measured from the corner of its parent. */
public record Fragment(Element element, Style style, Box box, Inside inside) {
    private static final Comparator<Fragment> LAYERS =
            Comparator.<Fragment>comparingDouble(child -> child.style.amount(Property.Z_INDEX))
                    .thenComparing(
                            child -> child.style.keyword(Property.POSITION) != Keyword.STATIC);

    /** What a fragment contains, from first to last drawn, and how far it goes. */
    public record Inside(
            List<Fragment> children, List<Strip> strips, List<Piece> pieces, Size extent) {
        /** Nothing. */
        public static final Inside NOTHING =
                new Inside(List.of(), List.of(), List.of(), new Size(0, 0));

        /** Copies the parts, the children in the order they are drawn. */
        public Inside {
            children = layered(children);
            strips = List.copyOf(strips);
            pieces = List.copyOf(pieces);
        }

        Inside shifted(double down) {
            return new Inside(
                    each(children, child -> child.shifted(0, down)),
                    each(strips, strip -> strip.shifted(0, down)),
                    each(pieces, piece -> piece.shifted(0, down)),
                    extent);
        }

        private static List<Fragment> layered(List<Fragment> children) {
            for (Fragment child : children) {
                boolean plain =
                        child.style.keyword(Property.POSITION) == Keyword.STATIC
                                && child.style.amount(Property.Z_INDEX) == 0;
                if (!plain) {
                    return children.stream().sorted(LAYERS).toList();
                }
            }
            return List.copyOf(children);
        }
    }

    /** The children from the one drawn first to the one drawn last, sticky ones in sight. */
    public List<Fragment> layers() {
        return style.cuts() ? each(inside.children, this::stuck) : inside.children;
    }

    /** How far the content goes past the box. */
    public Size hidden() {
        return style.cuts()
                ? new Size(
                        Math.max(0, inside.extent.width() - box.width()),
                        Math.max(0, inside.extent.height() - box.height()))
                : new Size(0, 0);
    }

    /** How far the wheel can move the content. */
    public Size scrollable() {
        Size hidden = hidden();
        return new Size(
                scrolls(Property.OVERFLOW_X) ? hidden.width() : 0,
                scrolls(Property.OVERFLOW_Y) ? hidden.height() : 0);
    }

    /** How far the content is scrolled, never past its end. */
    public Point scrolled() {
        Size hidden = hidden();
        return new Point(
                Math.clamp(element.scroll().x(), 0, hidden.width()),
                Math.clamp(element.scroll().y(), 0, hidden.height()));
    }

    /** What the style does to the box once placed, seen from the parent. */
    public Matrix matrix() {
        Transform transform = style.as(Transform.class, Property.TRANSFORM);
        if (transform.steps().isEmpty()) {
            return Matrix.NONE;
        }
        double right = style.length(Property.TRANSFORM_ORIGIN).within(box.width(), 0);
        double down = style.length(Property.TRANSFORM_ORIGIN_Y).within(box.height(), 0);
        return transform.matrix(box.size()).about(box.x() + right, box.y() + down);
    }

    /** The deepest element at this point, measured from the corner of the parent. */
    public Optional<Element> at(Point outside) {
        Matrix matrix = matrix();
        Point point = matrix.equals(Matrix.NONE) ? outside : matrix.undo(outside);
        boolean inBox = box.contains(point);
        if (style.cuts() && !inBox) {
            return Optional.empty();
        }
        Point scrolled = scrolled();
        Point inner =
                new Point(point.x() - box.x() + scrolled.x(), point.y() - box.y() + scrolled.y());
        for (Fragment child : layers().reversed()) {
            Optional<Element> found = child.at(inner);
            if (found.isPresent()) {
                return found;
            }
        }
        return flowing(inner)
                .or(() -> Optional.of(element).filter(one -> inBox && touchable(style)))
                .map(Element::real);
    }

    /** The same places with other styles, for changes that move nothing. */
    public Fragment dressed(Map<Element, Style> styles) {
        Inside dressed =
                new Inside(
                        each(inside.children, child -> child.dressed(styles)),
                        each(inside.strips, strip -> strip.dressed(styles)),
                        each(inside.pieces, piece -> piece.dressed(styles)),
                        inside.extent);
        Style next = Collapse.kept(style, styles.getOrDefault(element, style));
        return new Fragment(element, next, box, dressed);
    }

    double baseline() {
        double letters = style.length(Property.FONT_SIZE).within(0);
        if (element.role().typed()) {
            return (box.height() - letters) / 2 + letters * Lines.ASCENT;
        }
        if (!inside.pieces.isEmpty()) {
            Piece first = inside.pieces.getFirst();
            return first.box().y() + first.box().height() * Lines.ASCENT;
        }
        return inside.children.stream()
                .filter(child -> !child.style.leaves())
                .findFirst()
                .map(child -> child.box.y() + child.baseline())
                .orElse(box.height());
    }

    Fragment shifted(double right, double down) {
        return new Fragment(element, style, box.shifted(right, down), inside);
    }

    Fragment stretched(double height, double down) {
        return new Fragment(
                element,
                style,
                new Box(box.x(), box.y(), box.width(), height),
                down == 0 ? inside : inside.shifted(down));
    }

    private static <T> List<T> each(List<T> all, UnaryOperator<T> change) {
        if (all.isEmpty()) {
            return all;
        }
        List<T> changed = new ArrayList<>(all.size());
        for (T one : all) {
            changed.add(change.apply(one));
        }
        return Collections.unmodifiableList(changed);
    }

    private Optional<Element> flowing(Point inner) {
        Optional<Element> written =
                inside.pieces.stream()
                        .filter(piece -> touchable(piece.style()) && piece.box().contains(inner))
                        .map(Piece::owner)
                        .findFirst();
        return written.or(() ->
                inside.strips.reversed().stream()
                        .filter(strip -> touchable(strip.style()))
                        .filter(strip -> strip.box().contains(inner))
                        .map(Strip::owner)
                        .findFirst());
    }

    private static boolean touchable(Style style) {
        return style.keyword(Property.POINTER_EVENTS) != Keyword.NONE
                && style.keyword(Property.VISIBILITY) != Keyword.HIDDEN;
    }

    private boolean scrolls(Property overflow) {
        Keyword wanted = style.keyword(overflow);
        return wanted == Keyword.SCROLL || wanted == Keyword.AUTO;
    }

    private Fragment stuck(Fragment child) {
        Length top = child.style.length(Property.TOP);
        if (child.style.keyword(Property.POSITION) != Keyword.STICKY || top.automatic()) {
            return child;
        }
        Edges border = style.border();
        double wanted = scrolled().y() + border.top() + top.within(box.height(), 0);
        double last = inside.extent.height() - child.box.height();
        double down = Math.max(child.box.y(), Math.min(wanted, last)) - child.box.y();
        return child.shifted(0, down);
    }
}
