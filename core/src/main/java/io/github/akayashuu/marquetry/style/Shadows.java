package io.github.akayashuu.marquetry.style;

import java.util.ArrayList;
import java.util.List;

/** The shadows of a box or of its words, the first one on top. */
public record Shadows(List<Shadow> all) implements Value {
    /** No shadow at all. */
    public static final Shadows NONE = new Shadows(List.of());

    private static final Shadow CLEAR = new Shadow(0, 0, 0, 0, Colour.CLEAR);

    /** A soft shape, moved, blurred, grown and coloured. */
    public record Shadow(double right, double down, double blur, double spread, Colour colour) {
        private Shadow mixed(Shadow other, double progress) {
            return new Shadow(
                    right + (other.right - right) * progress,
                    down + (other.down - down) * progress,
                    blur + (other.blur - blur) * progress,
                    spread + (other.spread - spread) * progress,
                    colour.mixed(other.colour, progress));
        }
    }

    /** Copies the shadows. */
    public Shadows {
        all = List.copyOf(all);
    }

    @Override
    public Value toward(Value goal, double progress) {
        if (!(goal instanceof Shadows other)) {
            return goal;
        }
        List<Shadow> between = new ArrayList<>();
        for (int index = 0; index < Math.max(all.size(), other.all.size()); index++) {
            Shadow from = index < all.size() ? all.get(index) : CLEAR;
            Shadow to = index < other.all.size() ? other.all.get(index) : CLEAR;
            between.add(from.mixed(to, progress));
        }
        return new Shadows(between);
    }
}
