package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.vector.Easel;
import io.github.akayashuu.gewebe.vector.Sprite;
import java.util.Base64;

final class Bytes {
    private static final int EACH = 4;
    private static final int BYTE = 8;
    private static final int ALPHA = 24;
    private static final int MASK = 0xFF;
    private static final double HALF = 0.5;

    record Part(int x, int y, int width, int height) {}

    private Bytes() {}

    static Sprite sprite(Sprite sprite, String written) {
        byte[] bytes = Base64.getDecoder().decode(written);
        int[] pixels = sprite.pixels();
        for (int at = 0; at < Math.min(pixels.length, Math.floorDiv(bytes.length, EACH)); at++) {
            int packed = 0;
            for (int part = 0; part < EACH; part++) {
                packed = (packed << BYTE) | (bytes[at * EACH + part] & MASK);
            }
            pixels[at] = (packed >>> BYTE) | (packed << ALPHA);
        }
        return sprite;
    }

    static String written(Easel.Surface surface, Part part) {
        Sprite sprite = surface.flat();
        byte[] bytes = new byte[Math.multiplyExact(part.width * EACH, part.height)];
        for (int at = 0; at < part.width * part.height; at++) {
            int row = Math.floorDiv(at, part.width);
            int x = (int) Math.floor((part.x + at - row * part.width + HALF) * surface.scale());
            int y = (int) Math.floor((part.y + row + HALF) * surface.scale());
            boolean inside = x >= 0 && y >= 0 && x < sprite.width() && y < sprite.height();
            int packed = inside ? sprite.pixels()[y * sprite.width() + x] : 0;
            int turned = (packed << BYTE) | (packed >>> ALPHA);
            for (int one = EACH - 1; one >= 0; one--) {
                bytes[at * EACH + one] = (byte) turned;
                turned >>>= BYTE;
            }
        }
        return Base64.getEncoder().encodeToString(bytes);
    }
}
