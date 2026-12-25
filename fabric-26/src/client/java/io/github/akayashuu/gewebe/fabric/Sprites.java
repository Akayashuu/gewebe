package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import io.github.akayashuu.gewebe.vector.Sprite;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.render.TextureSetup;

final class Sprites {
    private static final long KEPT = 5_000_000_000L;
    private static final int UNWRITTEN = -1;
    private static final boolean ZEROED = false;

    private static final class Shown {
        private final GpuTexture texture;
        private final GpuTextureView view;
        private int changes = UNWRITTEN;
        private long used;

        private Shown(Sprite sprite) {
            var device = RenderSystem.getDevice();
            this.texture =
                    device.createTexture(
                            "Gewebe sprite",
                            GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                            GpuFormat.RGBA8_UNORM,
                            sprite.width(),
                            sprite.height(),
                            1,
                            1);
            this.view = device.createTextureView(texture);
        }

        private void close() {
            view.close();
            texture.close();
        }
    }

    private final Map<Sprite, Shown> shown = new HashMap<>();

    TextureSetup texture(Sprite sprite) {
        Shown one = shown.computeIfAbsent(sprite, Shown::new);
        one.used = System.nanoTime();
        if (one.changes != sprite.changes()) {
            one.changes = sprite.changes();
            write(sprite, one.texture);
        }
        return TextureSetup.singleTexture(
                one.view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
    }

    void forget() {
        long now = System.nanoTime();
        shown.values()
                .removeIf(one -> {
                    boolean old = now - one.used > KEPT;
                    if (old) {
                        one.close();
                    }
                    return old;
                });
    }

    private static void write(Sprite sprite, GpuTexture texture) {
        try (NativeImage image = new NativeImage(sprite.width(), sprite.height(), ZEROED)) {
            int[] pixels = sprite.pixels();
            for (int at = 0; at < pixels.length; at++) {
                int row = Math.floorDiv(at, sprite.width());
                image.setPixel(at - row * sprite.width(), row, pixels[at]);
            }
            image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture);
        }
    }
}
