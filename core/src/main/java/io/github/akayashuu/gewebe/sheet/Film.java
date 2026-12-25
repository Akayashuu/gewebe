package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.style.Animations;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Value;
import java.util.List;
import java.util.Map;

/** An animation with the values of its key frames, in order. */
public record Film(Animations.Animation animation, List<Shot> shots) {
    /** The values wanted at one moment, from 0 to 1. */
    public record Shot(double at, Map<Property, Value> values) {
        /** Copies the values. */
        public Shot {
            values = Map.copyOf(values);
        }
    }

    /** Copies the shots. */
    public Film {
        shots = List.copyOf(shots);
    }
}
