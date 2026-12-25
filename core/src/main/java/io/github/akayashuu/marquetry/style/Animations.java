package io.github.akayashuu.marquetry.style;

import java.util.List;

/** The animations an element plays. */
public record Animations(List<Animation> all) implements Value {
    /** Nothing plays. */
    public static final Animations NONE = new Animations(List.of());

    /** Key frames by name, the pace of one round, and how the rounds follow each other. */
    public record Animation(String name, Transitions.Pace pace, Rounds rounds) {}

    /** How many rounds, which way they go, what stays after, and whether time passes. */
    public record Rounds(double count, Keyword direction, Keyword fill, Keyword play) {}

    /** Copies the animations. */
    public Animations {
        all = List.copyOf(all);
    }
}
