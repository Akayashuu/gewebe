package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Node;
import io.github.akayashuu.gewebe.dom.Part;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Transform;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

final class Overlays {
    private Overlays() {}

    static Set<Keyword> loose(Collection<Style> styles) {
        Set<Keyword> loose = EnumSet.noneOf(Keyword.class);
        for (Style style : styles) {
            if (style.leaves()) {
                loose.add(style.keyword(Property.POSITION));
            }
        }
        return loose;
    }

    static Fragment over(Layout layout, Fragment page) {
        List<Element> fixed = new ArrayList<>();
        if (layout.holds(Keyword.FIXED)) {
            gather(layout, page.element(), Keyword.FIXED, fixed);
        }
        List<Fragment> all = new ArrayList<>(page.inside().children());
        Point scrolled = page.scrolled();
        for (Element element : fixed) {
            Fragment pinned = Pins.pinned(layout, element, page.box(), Point.ZERO);
            all.add(pinned.shifted(scrolled.x(), scrolled.y()));
        }
        Fragment covered = fixed.isEmpty() ? page : with(page, all);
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
