package io.github.akayashuu.gewebe.style;

/** What a property can hold once read. */
public sealed interface Value
        permits Amount,
                Animations,
                Areas,
                Blend,
                Keyword,
                Length,
                Many,
                Pair,
                Paint,
                Picture,
                Placement,
                Shadows,
                Tracks,
                Transform,
                Transitions,
                Words {
    /** The value part of the way to another one, or the other one when nothing lies between. */
    default Value toward(Value goal, double progress) {
        return progress < Easing.HALFWAY ? this : goal;
    }
}
