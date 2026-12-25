package io.github.akayashuu.gewebe.vector;

/** A picture made of pixels that can change, each packed as alpha, red, green and blue. */
public final class Sprite {
    private final int width;
    private final int height;
    private final int[] pixels;
    private int changes;

    /** A clear picture of this many pixels. */
    public Sprite(int width, int height) {
        this.width = width;
        this.height = height;
        this.pixels = new int[width * height];
    }

    /** How many pixels it has across. */
    public int width() {
        return width;
    }

    /** How many pixels it has down. */
    public int height() {
        return height;
    }

    /** The pixels themselves, row after row, to read or to write. */
    public int[] pixels() {
        return pixels;
    }

    /** Tells that the pixels were written. */
    public void changed() {
        changes++;
    }

    /** How many times the pixels were written. */
    public int changes() {
        return changes;
    }
}
