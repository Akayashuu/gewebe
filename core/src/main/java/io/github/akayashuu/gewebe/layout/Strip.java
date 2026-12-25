package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.style.Style;
import java.util.Map;

/** The part of an element that flows with the words, on one line. */
public record Strip(Element owner, Style style, Box box) {
    Strip dressed(Map<Element, Style> styles) {
        return new Strip(owner, styles.getOrDefault(owner, style), box);
    }

    Strip shifted(double right, double down) {
        return new Strip(owner, style, box.shifted(right, down));
    }
}
