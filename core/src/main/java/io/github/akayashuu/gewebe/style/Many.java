package io.github.akayashuu.gewebe.style;

import java.util.ArrayList;
import java.util.List;

/** One value for each background of a box, from the closest to the farthest. */
public record Many(List<Value> each) implements Value {
    /** Copies the values. */
    public Many {
        each = List.copyOf(each);
    }

    /** The value for this background, the first ones serving again when some are missing. */
    public Value at(int background) {
        return each.get(background % each.size());
    }

    @Override
    public Value toward(Value goal, double progress) {
        if (!(goal instanceof Many other) || other.each.size() != each.size()) {
            return progress < Easing.HALFWAY ? this : goal;
        }
        List<Value> between = new ArrayList<>(each.size());
        for (int at = 0; at < each.size(); at++) {
            between.add(each.get(at).toward(other.each.get(at), progress));
        }
        return new Many(between);
    }
}
