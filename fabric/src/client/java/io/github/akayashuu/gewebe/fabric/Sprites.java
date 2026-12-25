package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.vector.Sprite;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;

final class Sprites {
    private static final long KEPT = 5_000_000_000L;
    private static final int UNWRITTEN = -1;
    private static final int RED = 16;
    private static final int MASK = 0xFF;
    private static final int KEPT_BYTES = 0xFF00FF00;

    private static final class Shown {
        private final NativeImageBackedTexture texture;
        private int changes = UNWRITTEN;
        private long used;

        private Shown(Sprite sprite) {
            this.texture =
                    new NativeImageBackedTexture(
                            new NativeImage(sprite.width(), sprite.height(), ZEROED));
        }
    }

    private static final boolean ZEROED = false;

    private final Map<Sprite, Shown> shown = new HashMap<>();

    int texture(Sprite sprite) {
        Shown one = shown.computeIfAbsent(sprite, Shown::new);
        one.used = System.nanoTime();
        if (one.changes != sprite.changes()) {
            one.changes = sprite.changes();
            write(sprite, one.texture);
        }
        return one.texture.getGlId();
    }

    void forget() {
        long now = System.nanoTime();
        shown.values()
                .removeIf(one -> {
                    boolean old = now - one.used > KEPT;
                    if (old) {
                        one.texture.close();
                    }
                    return old;
                });
    }

    private static void write(Sprite sprite, NativeImageBackedTexture texture) {
        NativeImage image = texture.getImage();
        if (image == null) {
            return;
        }
        int[] pixels = sprite.pixels();
        for (int at = 0; at < pixels.length; at++) {
            int row = Math.floorDiv(at, sprite.width());
            image.setColor(at - row * sprite.width(), row, turned(pixels[at]));
        }
        texture.upload();
    }

    static int turned(int packed) {
        return (packed & KEPT_BYTES) | ((packed & MASK) << RED) | ((packed >>> RED) & MASK);
    }
}
