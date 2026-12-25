package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.geometry.Box;
import dev.vsk.vitrail.style.Style;

/** Words on one line, belonging to one element. */
public record Piece(Element owner, Style style, String words, Box box) {
    Piece shifted(double right, double down) {
        return new Piece(owner, style, words, box.shifted(right, down));
    }
}
