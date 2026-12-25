package io.github.akayashuu.marquetry.view;

import io.github.akayashuu.marquetry.sheet.Film;
import io.github.akayashuu.marquetry.style.Animations;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;
import io.github.akayashuu.marquetry.style.Transitions;
import io.github.akayashuu.marquetry.style.Value;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

final class Play {
    private @Nullable Film film;
    private Set<Property> properties = Set.of();
    private double elapsed;
    private boolean done;

    void show(Film shown) {
        film = shown;
        Set<Property> all = EnumSet.noneOf(Property.class);
        shown.shots().forEach(shot -> all.addAll(shot.values().keySet()));
        properties = all;
    }

    String name() {
        return film == null ? "" : film.animation().name();
    }

    Set<Property> properties() {
        return properties;
    }

    boolean runs() {
        return film != null && !done && film.animation().rounds().play() != Keyword.PAUSED;
    }

    boolean later(double milliseconds) {
        if (!runs() || film == null) {
            return false;
        }
        elapsed += milliseconds;
        Animations.Animation animation = film.animation();
        double whole = animation.pace().duration() * animation.rounds().count();
        done = elapsed >= animation.pace().delay() + whole;
        return done;
    }

    Map<Property, Value> values(Style style) {
        if (film == null) {
            return Map.of();
        }
        double place = place(film.animation());
        if (Double.isNaN(place)) {
            return Map.of();
        }
        Map<Property, Value> values = new EnumMap<>(Property.class);
        for (Property property : properties) {
            values.put(property, value(film, property, place, style));
        }
        return Collections.unmodifiableMap(values);
    }

    private double place(Animations.Animation animation) {
        Animations.Rounds rounds = animation.rounds();
        Transitions.Pace pace = animation.pace();
        double time = elapsed - pace.delay();
        if (pace.duration() <= 0 || hidden(rounds, time, pace.duration() * rounds.count())) {
            return Double.NaN;
        }
        double turns = Math.clamp(time / pace.duration(), 0, rounds.count());
        double round = Math.floor(turns);
        if (round > 0 && round >= rounds.count()) {
            round--;
        }
        double share = turns - round;
        return backwards(rounds.direction(), (long) round) ? 1 - share : share;
    }

    private static boolean hidden(Animations.Rounds rounds, double time, double whole) {
        Keyword fill = rounds.fill();
        boolean early = time < 0 && fill != Keyword.BACKWARDS;
        boolean late = time >= whole && fill != Keyword.FORWARDS;
        return fill != Keyword.BOTH && (early || late);
    }

    private static boolean backwards(Keyword direction, long round) {
        boolean odd = round % 2 == 1;
        return direction == Keyword.REVERSE
                || (direction == Keyword.ALTERNATE && odd)
                || (direction == Keyword.ALTERNATE_REVERSE && !odd);
    }

    private static Value value(Film film, Property property, double place, Style style) {
        Value from = style.value(property);
        double start = 0;
        for (Film.Shot shot : film.shots()) {
            Value value = shot.values().get(property);
            if (value != null && shot.at() > place) {
                double share = (place - start) / (shot.at() - start);
                return from.toward(value, film.animation().pace().easing().at(share));
            }
            if (value != null) {
                from = value;
                start = shot.at();
            }
        }
        double share = start >= 1 ? 1 : (place - start) / (1 - start);
        return start >= 1 ? from : from.toward(style.value(property), share);
    }
}
