package io.github.akayashuu.gewebe.vector;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** The part of a sprite that can be drawn on. */
public final class Mask {
    private final int width;
    private final float[] kept;

    private Mask(int width, float[] kept) {
        this.width = width;
        this.kept = kept;
    }

    /** The inside of a shape on this sprite, and inside another mask when there is one. */
    public static Mask of(Sprite sprite, List<Track> shape, Rule rule, @Nullable Mask before) {
        float[] kept = new float[sprite.width() * sprite.height()];
        new Scan(sprite.width(), sprite.height(), rule)
                .read(
                        shape,
                        (y, cover, from, to) -> {
                            for (int x = from; x < to; x++) {
                                float above = before == null ? 1 : before.at(x, y);
                                kept[y * sprite.width() + x] = cover[x] * above;
                            }
                        });
        return new Mask(sprite.width(), kept);
    }

    float at(int x, int y) {
        return kept[y * width + x];
    }
}
