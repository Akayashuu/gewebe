package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.style.Keyword;

record Spread(double before, double between) {
    static final Spread NONE = new Spread(0, 0);

    static Spread of(Keyword justify, double free, int items) {
        double room = Math.max(0, free);
        if (justify == Keyword.CENTER) {
            return new Spread(free / 2, 0);
        }
        if (justify == Keyword.END || justify == Keyword.RIGHT) {
            return new Spread(free, 0);
        }
        if (justify == Keyword.SPACE_BETWEEN) {
            return new Spread(0, items > 1 ? room / (items - 1) : 0);
        }
        if (justify == Keyword.SPACE_AROUND) {
            return new Spread(room / items / 2, room / items);
        }
        return justify == Keyword.SPACE_EVENLY
                ? new Spread(room / (items + 1), room / (items + 1))
                : NONE;
    }

    static Keyword reversed(Keyword justify) {
        if (justify == Keyword.END) {
            return Keyword.START;
        }
        return justify == Keyword.START || justify == Keyword.NORMAL ? Keyword.END : justify;
    }

    static double shift(Keyword alignment, double free) {
        return of(alignment, free, 1).before;
    }
}
