package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.style.Keyword;

record Spread(double before, double between) {
    static Spread of(Keyword justify, double free, int items) {
        double room = Math.max(0, free);
        return switch (justify) {
            case CENTER -> new Spread(free / 2, 0);
            case END -> new Spread(free, 0);
            case SPACE_BETWEEN -> new Spread(0, items > 1 ? room / (items - 1) : 0);
            case SPACE_AROUND -> new Spread(room / items / 2, room / items);
            case SPACE_EVENLY -> new Spread(room / (items + 1), room / (items + 1));
            default -> new Spread(0, 0);
        };
    }
}
