package io.github.akayashuu.marquetry.fabric;

import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.layout.Measures;
import io.github.akayashuu.marquetry.style.Font;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Measures words with the fonts of the game, and images with its resource packs. */
public final class GameLetters implements Measures {
    private static final Identifier USUAL = Identifier.ofVanilla("default");
    private static final Identifier EVEN = Identifier.ofVanilla("uniform");

    private final TextRenderer renderer;
    private final Pictures pictures;

    /** Letters of a running game, and images named by their whole identifier. */
    public GameLetters(MinecraftClient client) {
        this(client, new Address(USUAL));
    }

    GameLetters(MinecraftClient client, Address home) {
        this.renderer = client.textRenderer;
        this.pictures = new Pictures(client.getResourceManager(), home);
    }

    @Override
    public double width(String words, Font font) {
        return renderer.getWidth(written(words, font)) * scale(font);
    }

    @Override
    public Size picture(String source) {
        return pictures.size(source);
    }

    Optional<Identifier> texture(String source) {
        return pictures.texture(source);
    }

    TextRenderer renderer() {
        return renderer;
    }

    double scale(Font font) {
        return font.size() / renderer.fontHeight;
    }

    Text written(String words, Font font) {
        Style style =
                Style.EMPTY
                        .withFont(family(font.family()))
                        .withBold(font.weight() == Font.Weight.BOLD)
                        .withItalic(font.slant() == Font.Slant.ITALIC);
        return Text.literal(words).setStyle(style);
    }

    static Identifier family(String name) {
        if (name.equals("monospace")) {
            return EVEN;
        }
        Identifier named = name.contains(":") ? Identifier.tryParse(name) : null;
        return named == null ? USUAL : named;
    }
}
