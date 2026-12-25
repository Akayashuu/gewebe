package dev.vsk.vitrail.paint;

import dev.vsk.vitrail.style.Colour;

/** The thickness and the colour of a border. */
public record Stroke(double width, Colour colour) {}
