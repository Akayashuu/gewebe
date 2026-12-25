package dev.vsk.vitrail.style;

/** What a property can hold once read. */
public sealed interface Value
        permits Amount, Colour, Gradient, Keyword, Length, Picture, Shadow, Tracks {
    /** The value part of the way to another one, or the other one when nothing lies between. */
    default Value toward(Value goal, double progress) {
        return goal;
    }
}
