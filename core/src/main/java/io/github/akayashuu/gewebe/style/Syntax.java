package io.github.akayashuu.gewebe.style;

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
    /** What fills or draws a shape. */
    INK,
    /** A distance whose unit can be left out. */
    MEASURE,
    /** The lengths of dashes and of the holes between them. */
    DASHES,
    /** Some gradients or images. */
    IMAGES,
    /** The size of some images. */
    SIZES,
    /** The place of some images. */
    PLACES,
    /** How some images are laid. */
    REPEATS,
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
    /** A grid line. */
    PLACEMENT,
    /** The named parts of a grid. */
    AREAS,
    /** Some moves, turns and scales. */
    TRANSFORM,
    /** Some transitions. */
    TRANSITION,
    /** Some animations. */
    ANIMATION,
    /** Generated words. */
    CONTENT
}
