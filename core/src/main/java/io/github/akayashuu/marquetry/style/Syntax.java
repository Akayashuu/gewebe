package io.github.akayashuu.marquetry.style;

/** How the value of a property is written. */
public enum Syntax {
    /** One word among a few. */
    KEYWORD,
    /** A distance. */
    LENGTH,
    /** A width divided by a height. */
    RATIO,
    /** A plain number. */
    AMOUNT,
    /** A colour. */
    COLOUR,
    /** A gradient or an image. */
    IMAGE,
    /** Some shadows. */
    SHADOW,
    /** A height of line. */
    LINE,
    /** A thickness of letters. */
    WEIGHT,
    /** A name of letters. */
    FAMILY,
    /** Some grid columns or rows. */
    TRACKS,
    /** Some covered grid columns or rows. */
    PLACEMENT,
    /** Some moves, turns and scales. */
    TRANSFORM,
    /** Some transitions. */
    TRANSITION,
    /** Some animations. */
    ANIMATION,
    /** Generated words. */
    CONTENT
}
