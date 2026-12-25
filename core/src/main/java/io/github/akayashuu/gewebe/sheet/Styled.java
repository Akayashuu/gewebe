package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.style.Style;
import java.util.List;
import java.util.Map;

/** The style of every element shown, and the animations of those that play some. */
public record Styled(Map<Element, Style> styles, Map<Element, List<Film>> films) {
    /** Copies both, so that nothing changes them later. */
    public Styled {
        styles = Map.copyOf(styles);
        films = Map.copyOf(films);
    }
}
