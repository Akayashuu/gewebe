package io.github.akayashuu.gewebe.raster;

import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.style.Font;
import io.github.akayashuu.gewebe.style.Gradient;
import io.github.akayashuu.gewebe.svg.Album;
import io.github.akayashuu.gewebe.svg.Svg;
import io.github.akayashuu.gewebe.vector.Sprite;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/** Measures words with a font of the machine, and images. */
public final class Letters implements Measures {
    private static final FontRenderContext PRECISE =
            new FontRenderContext(
                    null,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON,
                    RenderingHints.VALUE_FRACTIONALMETRICS_ON);

    private static final int MOST_WORDS = 8192;
    private static final int MOST_BLENDS = 256;

    private record Face(Font font, java.awt.Font drawn, Map<String, Double> widths) {}

    private final Map<Font, Face> faces = new ConcurrentHashMap<>();
    private final Map<Gradient, int[]> blends = new ConcurrentHashMap<>();
    private final java.awt.Font family;
    private final Function<String, BufferedImage> pictures;
    private final Album album;
    private volatile @Nullable Face last;

    /** Letters of this font, and images found by the name the page gives them. */
    public Letters(java.awt.Font family, Function<String, BufferedImage> pictures) {
        this(family, pictures, new Album(name -> Optional.empty()));
    }

    /** Letters of this font, images found by name, and the drawings of an album. */
    public Letters(java.awt.Font family, Function<String, BufferedImage> pictures, Album album) {
        this.family = family;
        this.pictures = pictures;
        this.album = album;
    }

    @Override
    public double width(String words, Font font) {
        Face face = face(font);
        Double known = face.widths.get(words);
        if (known == null) {
            if (face.widths.size() > MOST_WORDS) {
                face.widths.clear();
            }
            known = face.drawn.getStringBounds(words, PRECISE).getWidth();
            face.widths.put(words, known);
        }
        return known;
    }

    @Override
    public Size picture(String source) {
        Optional<Svg> drawing = drawing(source);
        if (drawing.isPresent()) {
            return drawing.orElseThrow().size();
        }
        BufferedImage picture = pictures.apply(source);
        return new Size(picture.getWidth(), picture.getHeight());
    }

    @Override
    public Optional<Svg> drawing(String source) {
        return album.find(source);
    }

    @Override
    public Optional<Sprite> sprite(String source) {
        BufferedImage image = pictures.apply(source);
        Sprite sprite = new Sprite(image.getWidth(), image.getHeight());
        int wide = image.getWidth();
        image.getRGB(0, 0, wide, image.getHeight(), sprite.pixels(), 0, wide);
        return Optional.of(sprite);
    }

    BufferedImage image(String source) {
        return pictures.apply(source);
    }

    java.awt.Font drawn(Font font) {
        return face(font).drawn;
    }

    int[] blend(Gradient gradient) {
        if (blends.size() > MOST_BLENDS) {
            blends.clear();
        }
        return blends.computeIfAbsent(gradient, Ramp::colours);
    }

    private Face face(Font font) {
        Face before = last;
        if (before != null && before.font.equals(font)) {
            return before;
        }
        Face found =
                faces.computeIfAbsent(
                        font, one -> new Face(one, derived(one), new ConcurrentHashMap<>()));
        last = found;
        return found;
    }

    private java.awt.Font derived(Font font) {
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
