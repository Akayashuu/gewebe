package io.github.akayashuu.marquetry.raster;

import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.layout.Measures;
import io.github.akayashuu.marquetry.style.Font;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.util.function.Function;

/** Measures words with a font of the machine, and images. */
public final class Letters implements Measures {
    private static final FontRenderContext PRECISE =
            new FontRenderContext(
                    null,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON,
                    RenderingHints.VALUE_FRACTIONALMETRICS_ON);

    private final java.awt.Font family;
    private final Function<String, BufferedImage> pictures;

    /** Letters of this font, and images found by the name the page gives them. */
    public Letters(java.awt.Font family, Function<String, BufferedImage> pictures) {
        this.family = family;
        this.pictures = pictures;
    }

    @Override
    public double width(String words, Font font) {
        return drawn(font).getStringBounds(words, PRECISE).getWidth();
    }

    @Override
    public Size picture(String source) {
        BufferedImage picture = pictures.apply(source);
        return new Size(picture.getWidth(), picture.getHeight());
    }

    BufferedImage image(String source) {
        return pictures.apply(source);
    }

    java.awt.Font drawn(Font font) {
        int weight =
                switch (font.weight()) {
                    case BOLD -> java.awt.Font.BOLD;
                    case NORMAL -> java.awt.Font.PLAIN;
                };
        int slant =
                switch (font.slant()) {
                    case ITALIC -> java.awt.Font.ITALIC;
                    case UPRIGHT -> java.awt.Font.PLAIN;
                };
        return family.deriveFont(weight | slant, (float) font.size());
    }
}
