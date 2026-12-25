package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.style.Animations;
import io.github.akayashuu.marquetry.style.Easing;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Transitions;
import io.github.akayashuu.marquetry.style.Value;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

enum Longhand {
    TRANSITION_PROPERTY,
    TRANSITION_DURATION,
    TRANSITION_TIMING_FUNCTION,
    TRANSITION_DELAY,
    ANIMATION_NAME,
    ANIMATION_DURATION,
    ANIMATION_TIMING_FUNCTION,
    ANIMATION_DELAY,
    ANIMATION_ITERATION_COUNT,
    ANIMATION_DIRECTION,
    ANIMATION_FILL_MODE,
    ANIMATION_PLAY_STATE;

    static Optional<Longhand> named(String name) {
        String wanted = name.toUpperCase(Locale.ROOT).replace('-', '_');
        return List.of(values()).stream().filter(one -> one.name().equals(wanted)).findFirst();
    }

    Property property() {
        return compareTo(ANIMATION_NAME) < 0 ? Property.TRANSITION : Property.ANIMATION;
    }

    Value applied(Value current, String written) throws SyntaxException {
        return property() == Property.TRANSITION
                ? transitions((Transitions) current, written)
                : animations((Animations) current, written);
    }

    private Transitions transitions(Transitions current, String written) throws SyntaxException {
        Transitions.Transition first =
                current.all().isEmpty()
                        ? new Transitions.Transition(
                                EnumSet.allOf(Property.class), Transitions.Pace.AT_ONCE)
                        : current.all().getFirst();
        if (this != TRANSITION_PROPERTY) {
            Transitions.Pace pace = paced(first.pace(), written);
            return new Transitions(List.of(new Transitions.Transition(first.properties(), pace)));
        }
        EnumSet<Property> properties = EnumSet.noneOf(Property.class);
        for (String name : written.split(",", -1)) {
            if (!name.strip().equals("none")) {
                properties.addAll(Movements.properties(Cursor.over(written), name.strip()));
            }
        }
        return new Transitions(List.of(new Transitions.Transition(properties, first.pace())));
    }

    private Animations animations(Animations current, String written) throws SyntaxException {
        if (this == ANIMATION_NAME) {
            return Movements.animations(Cursor.over(written));
        }
        if (current.all().isEmpty()) {
            return current;
        }
        Animations.Animation first = current.all().getFirst();
        Animations.Rounds rounds = first.rounds();
        Keyword word = Keyword.named(written).orElse(Keyword.NORMAL);
        double count =
                this == ANIMATION_ITERATION_COUNT && !written.equals("infinite")
                        ? Lengths.number(Cursor.over(written))
                        : Double.POSITIVE_INFINITY;
        Animations.Rounds changed =
                new Animations.Rounds(
                        this == ANIMATION_ITERATION_COUNT ? count : rounds.count(),
                        this == ANIMATION_DIRECTION ? word : rounds.direction(),
                        this == ANIMATION_FILL_MODE ? word : rounds.fill(),
                        this == ANIMATION_PLAY_STATE ? word : rounds.play());
        Transitions.Pace pace = paced(first.pace(), written);
        return new Animations(List.of(new Animations.Animation(first.name(), pace, changed)));
    }

    private Transitions.Pace paced(Transitions.Pace pace, String written) throws SyntaxException {
        boolean lasts = this == TRANSITION_DURATION || this == ANIMATION_DURATION;
        boolean waits = this == TRANSITION_DELAY || this == ANIMATION_DELAY;
        boolean eases = this == TRANSITION_TIMING_FUNCTION || this == ANIMATION_TIMING_FUNCTION;
        double time = lasts || waits ? Movements.milliseconds(written) : 0;
        Easing easing =
                eases
                        ? Movements.easing(written)
                                .orElseThrow(() -> Cursor.over(written).fault("unknown easing"))
                        : pace.easing();
        return new Transitions.Pace(
                lasts ? time : pace.duration(), waits ? time : pace.delay(), easing);
    }
}
