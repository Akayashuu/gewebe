package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.style.Font;

/** Measures words the way the canvas will draw them. */
@FunctionalInterface
public interface Typeface {
    /** The width of the words in interface pixels. */
    double width(String words, Font font);
}
