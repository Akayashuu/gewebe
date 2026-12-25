package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.vector.Layer;
import java.util.List;

/** Finds what the drawings of a page are made of. */
@FunctionalInterface
public interface Drawings {
    /** No drawing at all. */
    Drawings NONE = (element, size, density) -> new Drawn(size, List.of());

    /** The layers of a drawing and the size they were made for. */
    record Drawn(Size size, List<Layer> layers) {}

    /** What this element shows in a box of this size, on a screen this dense. */
    Drawn drawn(Element element, Size size, double density);
}
