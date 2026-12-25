package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Font;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;

/** Measures words and images the way the canvas will draw them. */
@FunctionalInterface
public interface Measures {
    /** The size of an image nobody knows more about. */
    Size SPRITE = new Size(16, 16);

    /** The width of the words in interface pixels. */
    double width(String words, Font font);

    /** The width of the words with the space the style adds between letters. */
    default double wide(String words, Style style) {
        double spacing = style.length(Property.LETTER_SPACING).within(0, 0);
        return words.isEmpty() ? 0 : width(words, style.font()) + spacing * words.length();
    }

    /** The size of an image in interface pixels. */
    default Size picture(String source) {
        return SPRITE;
    }
}
