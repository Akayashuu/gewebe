package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.style.Font;
import io.github.akayashuu.gewebe.svg.Album;
import io.github.akayashuu.gewebe.svg.Svg;
import io.github.akayashuu.gewebe.vector.Sprite;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Measures words with the fonts of the game, and images with its resource packs. */
public final class GameLetters implements Measures {
    private static final Identifier USUAL = Identifier.withDefaultNamespace("default");
    private static final Identifier EVEN = Identifier.withDefaultNamespace("uniform");

    private final net.minecraft.client.gui.Font renderer;
    private final Pictures pictures;
    private final Album album;

    /** Letters of a running game, and images named by their whole identifier. */
    public GameLetters(Minecraft client) {
        this(client, new Address(USUAL));
    }

    GameLetters(Minecraft client, Address home) {
        this.renderer = client.font;
        this.pictures = new Pictures(client.getResourceManager(), home);
        this.album = new Album(pictures::text);
    }

    @Override
    public double width(String words, Font font) {
        return renderer.width(written(words, font)) * scale(font);
    }

    @Override
    public Size picture(String source) {
        return drawing(source).map(Svg::size).orElseGet(() -> pictures.size(source));
    }

    @Override
    public Optional<Svg> drawing(String source) {
        return album.find(source);
    }

    @Override
    public Optional<Sprite> sprite(String source) {
        return pictures.sprite(source);
    }

    Optional<Identifier> texture(String source) {
        return pictures.texture(source);
    }

    net.minecraft.client.gui.Font renderer() {
        return renderer;
    }

    double scale(Font font) {
        return font.size() / renderer.lineHeight;
    }

    Component written(String words, Font font) {
        Style style =
                Style.EMPTY
                        .withFont(new FontDescription.Resource(family(font.family())))
                        .withBold(font.weight() == Font.Weight.BOLD)
                        .withItalic(font.slant() == Font.Slant.ITALIC);
        return Component.literal(words).setStyle(style);
    }

    static Identifier family(String name) {
        if (name.equals("monospace")) {
            return EVEN;
        }
        Identifier named = name.contains(":") ? Identifier.tryParse(name) : null;
        return named == null ? USUAL : named;
    }
}
