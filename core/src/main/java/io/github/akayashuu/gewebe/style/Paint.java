package io.github.akayashuu.gewebe.style;

/** What can fill a shape. */
public sealed interface Paint extends Value permits Colour, Gradient {}
