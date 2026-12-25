package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Node;
import io.github.akayashuu.marquetry.dom.Part;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;
import io.github.akayashuu.marquetry.style.Transform;
import java.util.ArrayList;
import java.util.List;

final class Overlays {
    private Overlays() {}

    static Fragment over(Layout layout, Fragment page) {
        List<Element> fixed = new ArrayList<>();
        gather(layout, page.element(), Keyword.FIXED, fixed);
        List<Fragment> all = new ArrayList<>(page.inside().children());
        Point scrolled = page.scrolled();
        for (Element element : fixed) {
            Fragment pinned = Pins.pinned(layout, element, page.box(), Point.ZERO);
            all.add(pinned.shifted(scrolled.x(), scrolled.y()));
        }
        Fragment covered = with(page, all);
        List<Element> open = new ArrayList<>();
        opened(layout, page.element(), open);
        if (open.isEmpty()) {
            return covered;
        }
        Places places = new Places(covered);
        for (Element select : open) {
            places.box(select)
                    .map(box -> picker(layout, select, box, page.box().size()))
                    .ifPresent(made -> all.add(made.shifted(scrolled.x(), scrolled.y())));
        }
        return with(page, all);
    }

    static void gather(Layout layout, Element parent, Keyword position, List<Element> found) {
        for (Node node : layout.nodes(parent)) {
            if (!(node instanceof Element child) || !layout.shown(child)) {
                continue;
            }
            Style style = layout.style(child);
            Keyword own = style.keyword(Property.POSITION);
            boolean holds =
                    own != Keyword.STATIC
                            || !style.value(Property.TRANSFORM).equals(Transform.NONE);
            if (own == position) {
                found.add(child);
            }
            if (position == Keyword.FIXED || !holds) {
                gather(layout, child, position, found);
            }
        }
    }

    private static Fragment with(Fragment page, List<Fragment> children) {
        Fragment.Inside inside = page.inside();
        return new Fragment(
                page.element(),
                page.style(),
                page.box(),
                new Fragment.Inside(children, inside.strips(), inside.pieces(), inside.extent()));
    }

    private static void opened(Layout layout, Element parent, List<Element> found) {
        for (Element child : parent.elements()) {
            if (layout.shown(child)) {
                if (Layout.open(child)) {
                    found.add(child);
                }
                opened(layout, child, found);
            }
        }
    }

    private static Fragment picker(Layout layout, Element select, Box box, Size viewport) {
        Element picker = select.part(Part.PICKER);
        double width = Math.max(box.width(), layout.widths().of(picker, Widths.Fit.WIDE));
        Fragment laid =
                layout.lay(new Layout.Request(picker, viewport, new Size(width, Double.NaN)));
        double height = laid.box().height();
        boolean above = box.bottom() + height > viewport.height() && box.y() > height;
        double x = Math.max(0, Math.min(box.x(), viewport.width() - width));
        return laid.shifted(x, above ? box.y() - height : box.bottom());
    }
}
