package dev.vsk.vitrail.fabric;

import dev.vsk.vitrail.layout.Typeface;
import dev.vsk.vitrail.style.Font;
import dev.vsk.vitrail.style.Keyword;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Measures words with a font of the game. */
public final class GameLetters implements Typeface {
    private final TextRenderer renderer;
    private final Identifier family;

    /** Letters of this family, minecraft:default being the usual one. */
    public GameLetters(TextRenderer renderer, Identifier family) {
        this.renderer = renderer;
        this.family = family;
    }

    @Override
    public double width(String words, Font font) {
        return renderer.getWidth(written(words, font)) * scale(font);
    }

    TextRenderer renderer() {
        return renderer;
    }

    double scale(Font font) {
        return font.size() / renderer.fontHeight;
    }

    Text written(String words, Font font) {
        Style style = Style.EMPTY.withFont(family).withBold(font.weight() == Keyword.BOLD);
        return Text.literal(words).setStyle(style);
    }
}
