package io.github.akayashuu.marquetry.style;

/** A colour with its opacity, each part from 0 to 255. */
public record Colour(int red, int green, int blue, int alpha) implements Paint {
    /** The colour nobody sees. */
    public static final Colour CLEAR = new Colour(0, 0, 0, 0);

    /** Plain black. */
    public static final Colour BLACK = new Colour(0, 0, 0, 255);

    private static final int BYTE = 8;
    private static final int RED = 16;
    private static final int MASK = 0xFF;

    /** The colour packed as alpha, red, green and blue, eight bits each. */
    public int packed() {
        return (alpha << (RED + BYTE)) | (red << RED) | (green << BYTE) | blue;
    }

    /** The colour written in a packed number of alpha, red, green and blue. */
    public static Colour unpacked(int packed) {
        return new Colour(
                (packed >> RED) & MASK,
                (packed >> BYTE) & MASK,
                packed & MASK,
                packed >>> (RED + BYTE));
    }

    /** The same colour with another opacity, from 0 to 255. */
    public Colour strength(int opacity) {
        return new Colour(red, green, blue, opacity);
    }

    /** Whether nothing of the colour shows. */
    public boolean invisible() {
        return alpha == 0;
    }

    @Override
    public Value toward(Value goal, double progress) {
        return goal instanceof Colour other ? mixed(other, progress) : goal;
    }

    /** The colour part of the way to another one, without darkening through a clear one. */
    public Colour mixed(Colour other, double progress) {
        Colour from = invisible() ? other : this;
        Colour to = other.invisible() ? this : other;
        return new Colour(
                between(from.red, to.red, progress),
                between(from.green, to.green, progress),
                between(from.blue, to.blue, progress),
                between(alpha, other.alpha, progress));
    }

    private static int between(int from, int to, double progress) {
        return (int) Math.round(from + (to - from) * progress);
    }
}
