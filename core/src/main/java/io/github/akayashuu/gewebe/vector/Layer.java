package io.github.akayashuu.gewebe.vector;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Font;

/** One of the things a drawing is made of, the first one being behind the others. */
public sealed interface Layer {
    /** Pixels that cover the whole drawing. */
    record Pixels(Sprite sprite) implements Layer {}

    /** Words written from the start of their base line. */
    record Words(String text, Point start, Look look) implements Layer {}

    /** An image the canvas finds by its name, and the part of the drawing where it shows. */
    record Image(String source, Box box, Box seen, Look look) implements Layer {}

    /** The letters and the colour of words, or how strong an image is, and their place. */
    record Look(Font font, Colour colour, Matrix matrix) {}
}
