package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.style.Style;
import java.util.Map;

/** Words on one line, belonging to one element, with the rank of their first character. */
public record Piece(Element owner, Style style, Run run, Box box) {
    /** Some characters and where they start in the text they come from. */
    public record Run(String words, int start) {
        /** Where the characters end. */
        public int end() {
            return start + words.length();
        }
    }

    /** The words. */
    public String words() {
        return run.words;
    }

    Piece dressed(Map<Element, Style> styles) {
        return new Piece(owner, styles.getOrDefault(owner, style), run, box);
    }

    Piece shifted(double right, double down) {
        return new Piece(owner, style, run, box.shifted(right, down));
    }
}
