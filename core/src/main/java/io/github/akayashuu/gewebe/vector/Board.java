package io.github.akayashuu.gewebe.vector;

import java.util.Arrays;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Draws shapes on a sprite. */
public final class Board {
    private static final int ALPHA = 24;
    private static final int OPAQUE = 0xFF;
    private static final float WHOLE = 0.998f;

    private final Sprite sprite;

    /** How a shape looks: its colours, how strong they are, and what they do to the others. */
    public record Look(Shade shade, double opacity, Mode mode, @Nullable Mask mask) {
        /** Colours that simply cover the others. */
        public static Look plain(Shade shade, double opacity) {
            return new Look(shade, opacity, Mode.OVER, null);
        }
    }

    /** Draws on this sprite. */
    public Board(Sprite sprite) {
        this.sprite = sprite;
    }

    /** The sprite drawn on. */
    public Sprite sprite() {
        return sprite;
    }

    /** Fills a shape. */
    public void fill(List<Track> shape, Rule rule, Look look) {
        Scan scan = new Scan(sprite.width(), sprite.height(), rule);
        if (look.mode.everywhere()) {
            everywhere(scan, shape, look);
        } else {
            scan.read(shape, (y, cover, from, to) -> row(y, cover, new Range(from, to), look));
        }
        sprite.changed();
    }

    /** Draws another sprite of the same size over this one. */
    public void merge(Sprite above, Look look) {
        float[] cover = new float[sprite.width()];
        Arrays.fill(cover, 1);
        int[] pixels = above.pixels();
        Shade shade = (x, y) -> pixels[((int) y) * above.width() + ((int) x)];
        Look merged = new Look(shade, look.opacity, look.mode, look.mask);
        for (int y = 0; y < sprite.height(); y++) {
            row(y, cover, new Range(0, sprite.width()), merged);
        }
        sprite.changed();
    }

    /** Clears everything. */
    public void clear() {
        Arrays.fill(sprite.pixels(), 0);
        sprite.changed();
    }

    private record Range(int from, int to) {}

    private void everywhere(Scan scan, List<Track> shape, Look look) {
        int wide = sprite.width();
        float[] whole = new float[wide * sprite.height()];
        scan.read(
                shape,
                (y, cover, from, to) ->
                        System.arraycopy(cover, from, whole, y * wide + from, to - from));
        float[] cover = new float[wide];
        for (int y = 0; y < sprite.height(); y++) {
            System.arraycopy(whole, y * wide, cover, 0, wide);
            row(y, cover, new Range(0, wide), look);
        }
    }

    private void row(int y, float[] cover, Range range, Look look) {
        int[] pixels = sprite.pixels();
        Mask mask = look.mask;
        boolean every = look.mode.everywhere();
        for (int x = range.from; x < range.to; x++) {
            float kept = mask == null ? 1 : mask.at(x, y);
            float share = cover[x];
            if (kept == 0 || (share == 0 && !every)) {
                continue;
            }
            int place = y * sprite.width() + x;
            int colour = look.shade.at(x + 1.0 / 2, y + 1.0 / 2);
            double strong = share * look.opacity;
            pixels[place] =
                    every && kept < 1
                            ? partly(
                                    pixels[place],
                                    look.mode.met(pixels[place], colour, strong),
                                    kept)
                            : met(look.mode, pixels[place], colour, strong * kept);
        }
    }

    private static int met(Mode mode, int before, int colour, double strong) {
        boolean covers = strong >= WHOLE && mode == Mode.OVER && colour >>> ALPHA == OPAQUE;
        return covers ? colour : mode.met(before, colour, strong);
    }

    private static int partly(int before, int met, double kept) {
        int left = Mode.WIPE.met(before, OPAQUE << ALPHA, kept);
        return Mode.LIGHTER.met(left, met, kept);
    }
}
