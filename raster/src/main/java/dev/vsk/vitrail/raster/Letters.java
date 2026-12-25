package dev.vsk.vitrail.raster;

import dev.vsk.vitrail.layout.Typeface;
import dev.vsk.vitrail.style.Font;
import dev.vsk.vitrail.style.Keyword;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;

/** Measures words with a font of the machine. */
public final class Letters implements Typeface {
    private static final FontRenderContext PRECISE =
            new FontRenderContext(
                    null,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON,
                    RenderingHints.VALUE_FRACTIONALMETRICS_ON);

    private final java.awt.Font family;

    /** Letters of this family, such as the ones a font file holds. */
    public Letters(java.awt.Font family) {
        this.family = family;
    }

    @Override
    public double width(String words, Font font) {
        return drawn(font).getStringBounds(words, PRECISE).getWidth();
    }

    java.awt.Font drawn(Font font) {
        int weight = font.weight() == Keyword.BOLD ? java.awt.Font.BOLD : java.awt.Font.PLAIN;
        return family.deriveFont(weight, (float) font.size());
    }
}
