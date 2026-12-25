package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.style.Style;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The style of every element shown, and the animations of those that play some. */
public record Styled(Map<Element, Style> styles, Map<Element, List<Film>> films) {
    /** Closes both, so that nobody changes them through here. */
    public Styled {
        styles = Collections.unmodifiableMap(styles);
        films = Collections.unmodifiableMap(films);
    }
}
