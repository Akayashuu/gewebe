package io.github.akayashuu.marquetry.paint;

import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.style.Colour;

/** The thickness and the colour of a border on each side. */
public record Stroke(Edges widths, Sides colours) {
    /** A colour for each side. */
    public record Sides(Colour top, Colour right, Colour bottom, Colour left) {
        /** The same colour on every side. */
        public static Sides all(Colour colour) {
            return new Sides(colour, colour, colour, colour);
        }
    }

    /** The same border on every side. */
    public static Stroke even(double width, Colour colour) {
        return new Stroke(Edges.all(width), Sides.all(colour));
    }

    /** Whether every side is alike. */
    public boolean even() {
        return equals(even(widths.top(), colours.top));
    }

    /** Whether nothing of the border shows. */
    public boolean invisible() {
        return hides(widths.top(), colours.top)
                && hides(widths.right(), colours.right)
                && hides(widths.bottom(), colours.bottom)
                && hides(widths.left(), colours.left);
    }

    private static boolean hides(double width, Colour colour) {
        return width <= 0 || colour.invisible();
    }
}
