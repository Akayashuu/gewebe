package io.github.akayashuu.gewebe.view;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Caret;
import io.github.akayashuu.gewebe.layout.Fragment;
import io.github.akayashuu.gewebe.layout.Layout;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.layout.Places;
import io.github.akayashuu.gewebe.sheet.Cascade;
import io.github.akayashuu.gewebe.sheet.Stylesheet;
import io.github.akayashuu.gewebe.style.Style;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;

final class Scene {
    private final Element root;
    private final Measures measures;
    private final Motions motions = new Motions();
    private final Gallery gallery;
    private final Listeners listeners;
    private final Set<Element> scrolled = new HashSet<>();
    private List<Stylesheet> sheets;
    private Size size;
    private Cascade cascade;
    private Fragment laid;
    private @Nullable Places places;
    private long seen;
    private long shown;
    private Point pointer = new Point(-1, -1);

    Scene(Element root, List<Stylesheet> sheets, Measures measures, Size size) {
        this.root = root;
        this.sheets = List.copyOf(sheets);
        this.measures = measures;
        this.gallery = new Gallery(measures, this::shown);
        this.size = size;
        this.listeners = new Listeners();
        this.cascade = cascade();
        this.laid = restyle();
    }

    Element root() {
        return root;
    }

    Listeners listeners() {
        return listeners;
    }

    Measures measures() {
        return measures;
    }

    Gallery gallery() {
        return gallery;
    }

    private Style shown(Element element) {
        Style style = motions.shown().get(element);
        return style == null ? Gallery.HIDDEN : style;
    }

    Size size() {
        return size;
    }

    Point pointer() {
        return pointer;
    }

    void point(Point at) {
        pointer = at;
    }

    void resize(Size wanted) {
        size = wanted;
        cascade = cascade();
        refresh();
    }

    void dress(List<Stylesheet> wanted) {
        sheets = List.copyOf(wanted);
        cascade = cascade();
        refresh();
    }

    Fragment current() {
        if (root.revision() != seen) {
            refresh();
        }
        return laid;
    }

    long version() {
        current();
        return shown;
    }

    Places places() {
        Fragment shown = current();
        Places known = places;
        if (known == null) {
            known = new Places(shown);
            places = known;
        }
        return known;
    }

    List<Motions.Ended> advance(double milliseconds) {
        current();
        switch (motions.advance(milliseconds)) {
            case NOTHING -> {}
            case LOOKS -> show(laid.dressed(Backdrop.spread(root, motions.shown())));
            case PLACES -> show(lay());
        }
        return motions.ended();
    }

    Optional<Element> under() {
        return current().at(pointer);
    }

    Optional<Style> style(Element element) {
        current();
        return Optional.ofNullable(motions.shown().get(element));
    }

    void scroll(Element element, Point wanted) {
        Fragment fragment = places().fragment(element).orElse(laid);
        Point before = fragment.scrolled();
        element.scrollTo(wanted);
        scrolled.add(element);
        element.scrollTo(fragment.scrolled());
        if (!element.scroll().equals(before)) {
            places = null;
            tell(Signal.SCROLL, element, Event.Tool.NONE);
        }
    }

    void reveal(Element element) {
        for (Element above : element.ancestors()) {
            Optional<Box> wanted = places().box(element);
            Optional<Fragment> around = places().fragment(above);
            Optional<Box> frame = places().box(above);
            if (wanted.isPresent() && around.isPresent() && frame.isPresent()) {
                Point scrolled = around.orElseThrow().scrolled();
                Box box = wanted.orElseThrow();
                Box shown = frame.orElseThrow();
                double right = missing(box.x() - shown.x(), box.right() - shown.right());
                double down = missing(box.y() - shown.y(), box.bottom() - shown.bottom());
                scroll(above, new Point(scrolled.x() + right, scrolled.y() + down));
            }
        }
    }

    Optional<Caret> caret(Element field) {
        return places().fragment(field).map(fragment -> new Caret(fragment, measures));
    }

    Point inside(Element field, Point point) {
        Point corner =
                places().box(field).map(box -> new Point(box.x(), box.y())).orElse(Point.ZERO);
        Point scrolled = places().fragment(field).map(Fragment::scrolled).orElse(Point.ZERO);
        return new Point(
                point.x() - corner.x() + scrolled.x(), point.y() - corner.y() + scrolled.y());
    }

    Event tell(Signal signal, Element element, Event.Tool tool) {
        Box box = places().box(element).orElse(new Box(0, 0, 1, 1));
        Point share =
                new Point(
                        Math.clamp((pointer.x() - box.x()) / Math.max(1, box.width()), 0, 1),
                        Math.clamp((pointer.y() - box.y()) / Math.max(1, box.height()), 0, 1));
        Event event = new Event(signal, element, new Event.Cause(pointer, share, tool));
        listeners.tell(event);
        return event;
    }

    private static double missing(double before, double after) {
        if (before < 0) {
            return before;
        }
        return after > 0 ? Math.min(before, after) : 0;
    }

    private void refresh() {
        show(restyle());
    }

    private void show(Fragment fragment) {
        laid = fragment;
        shown++;
        places = null;
        if (scrolled.isEmpty()) {
            return;
        }
        Places now = new Places(fragment);
        for (Element element : scrolled) {
            now.fragment(element).ifPresent(one -> element.scrollTo(one.scrolled()));
        }
    }

    private Cascade cascade() {
        return new Cascade(Defaults.SHEET, sheets, size);
    }

    private Fragment restyle() {
        motions.aim(cascade.styles(root));
        seen = root.revision();
        return lay();
    }

    private Fragment lay() {
        return Layout.lay(root, Backdrop.spread(root, motions.shown()), measures, size);
    }
}
