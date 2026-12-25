package io.github.akayashuu.gewebe.style;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The columns or the rows of a grid, and the names of its lines, counted from 1. */
public record Tracks(List<Track> all, Again again, Map<String, Integer> names) implements Value {
    /** How often some of the tracks are laid. */
    public enum Repeat {
        /** Exactly as written. */
        ONCE,
        /** As many times as the space allows. */
        FILL,
        /** As many times as the space allows, without keeping empty ones. */
        FIT
    }

    /** Which tracks are laid again: from the first, counted from 0, and up to the last. */
    public record Again(Repeat repeat, int from, int to) {
        /** No track is laid again. */
        public static final Again NEVER = new Again(Repeat.ONCE, 0, 0);
    }

    /** No track written. */
    public static final Tracks NONE = new Tracks(List.of(), Again.NEVER, Map.of());

    /** Copies the tracks. */
    public Tracks {
        all = List.copyOf(all);
        names = Map.copyOf(names);
    }

    /** The tracks that fit in this space, with that much between them. */
    public List<Track> filling(double space, double between) {
        if (again.repeat == Repeat.ONCE || Double.isNaN(space)) {
            return all;
        }
        List<Track> repeated = all.subList(again.from, again.to);
        double fixed = 0;
        double once = 0;
        for (Track track : all) {
            fixed += track.least(space) + between;
        }
        for (Track track : repeated) {
            double least = Math.max(1, track.least(space)) + between;
            once += least;
            fixed -= track.least(space) + between;
        }
        int times = (int) Math.max(1, Math.floor((space + between - fixed) / once));
        List<Track> filled = new ArrayList<>(all.subList(0, again.from));
        for (int time = 0; time < times; time++) {
            filled.addAll(repeated);
        }
        filled.addAll(all.subList(again.to, all.size()));
        return filled;
    }
}
