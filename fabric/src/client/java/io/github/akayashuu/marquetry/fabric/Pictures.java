package io.github.akayashuu.marquetry.fabric;

import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.layout.Measures;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

final class Pictures {
    static final String ITEM = "item:";
    private static final int BEFORE_WIDTH = 16;

    private final ResourceManager resources;
    private final Address home;
    private final Map<String, Size> sizes = new HashMap<>();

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
