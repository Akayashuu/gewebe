package io.github.akayashuu.marquetry.style;

import java.util.List;
import java.util.Set;

/** Which properties change little by little, and how. */
public record Transitions(List<Transition> all) implements Value {
    /** Everything changes at once. */
    public static final Transitions NONE = new Transitions(List.of());

    /** One rule: the properties it is about, then its times in milliseconds. */
    public record Transition(Set<Property> properties, Pace pace) {
        /** Copies the properties. */
        public Transition {
            properties = Set.copyOf(properties);
        }
    }

    /** How long a change lasts, how long it waits, and its easing. */
    public record Pace(double duration, double delay, Easing easing) {
        /** No time at all. */
        public static final Pace AT_ONCE = new Pace(0, 0, Easing.Curve.EASE);

        /** Whether the change is over after this time. */
        public boolean over(double elapsed) {
            return elapsed >= delay + duration;
        }

        /** How far the change is after this time. */
        public double progress(double elapsed) {
            return duration <= 0 ? 1 : easing.at(Math.clamp((elapsed - delay) / duration, 0, 1));
        }
    }

    /** Copies the rules. */
    public Transitions {
        all = List.copyOf(all);
    }

    /** The pace of a property, the last rule about it winning. */
    public Pace of(Property property) {
        for (Transition transition : all.reversed()) {
            if (transition.properties.contains(property)) {
                return transition.pace;
            }
        }
        return Pace.AT_ONCE;
    }
}
