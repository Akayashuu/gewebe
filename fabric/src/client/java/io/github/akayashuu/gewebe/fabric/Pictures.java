package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.vector.Sprite;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

final class Pictures {
    static final String ITEM = "item:";
    private static final int BEFORE_WIDTH = 16;

    private final ResourceManager resources;
    private final Address home;
    private final Map<String, Size> sizes = new HashMap<>();
    private final Map<String, Optional<Sprite>> sprites = new HashMap<>();

    Pictures(ResourceManager resources, Address home) {
        this.resources = resources;
        this.home = home;
    }

    Size size(String source) {
        return sizes.computeIfAbsent(source, this::read);
    }

    Optional<Identifier> texture(String source) {
        return home.file(source);
    }

    Optional<String> text(String source) {
        Optional<Resource> file = home.file(source).flatMap(resources::getResource);
        if (file.isEmpty()) {
            return Optional.empty();
        }
        try (InputStream stream = file.orElseThrow().getInputStream()) {
            return Optional.of(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException broken) {
            return Optional.empty();
        }
    }

    Optional<Sprite> sprite(String source) {
        return sprites.computeIfAbsent(source, this::pixels);
    }

    private Optional<Sprite> pixels(String source) {
        Optional<Resource> file = home.file(source).flatMap(resources::getResource);
        if (source.startsWith(ITEM) || file.isEmpty()) {
            return Optional.empty();
        }
        try (InputStream stream = file.orElseThrow().getInputStream();
                NativeImage image = NativeImage.read(stream)) {
            Sprite sprite = new Sprite(image.getWidth(), image.getHeight());
            int[] pixels = sprite.pixels();
            for (int at = 0; at < pixels.length; at++) {
                int down = Math.floorDiv(at, sprite.width());
                pixels[at] = Sprites.turned(image.getColor(at - down * sprite.width(), down));
            }
            return Optional.of(sprite);
        } catch (IOException broken) {
            return Optional.empty();
        }
    }

    private Size read(String source) {
        Optional<Resource> file =
                source.startsWith(ITEM)
                        ? Optional.empty()
                        : home.file(source).flatMap(resources::getResource);
        if (file.isEmpty()) {
            return Measures.SPRITE;
        }
        try (InputStream stream = file.orElseThrow().getInputStream()) {
            return header(stream);
        } catch (IOException broken) {
            return Measures.SPRITE;
        }
    }

    static Size header(InputStream png) throws IOException {
        DataInputStream read = new DataInputStream(png);
        read.skipNBytes(BEFORE_WIDTH);
        int width = read.readInt();
        return new Size(width, read.readInt());
    }
}
