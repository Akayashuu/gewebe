package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Matrix;
import io.github.akayashuu.marquetry.geometry.Point;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Where every element is shown, measured from the corner of the interface. */
public final class Places {
    private final Map<Element, Box> boxes = new HashMap<>();
    private final Map<Element, Fragment> fragments = new HashMap<>();

    /** The places of a laid out tree as it is scrolled now. */
    public Places(Fragment root) {
        add(root, Matrix.NONE);
    }

    /** The box of an element. */
    public Optional<Box> box(Element element) {
        return Optional.ofNullable(boxes.get(element));
    }

    /** The fragment of an element, unless it only flows with words. */
    public Optional<Fragment> fragment(Element element) {
        return Optional.ofNullable(fragments.get(element));
    }

    private void add(Fragment fragment, Matrix outside) {
        Matrix here = outside.around(fragment.matrix());
        fragments.put(fragment.element(), fragment);
        boxes.put(fragment.element(), here.around(fragment.box()));
        Point scrolled = fragment.scrolled();
        Matrix inner =
                here.around(
                        Matrix.move(
                                fragment.box().x() - scrolled.x(),
                                fragment.box().y() - scrolled.y()));
        for (Strip strip : fragment.inside().strips()) {
            boxes.merge(strip.owner(), inner.around(strip.box()), Box::around);
        }
        fragment.layers().forEach(child -> add(child, inner));
    }
}
