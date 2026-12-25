package dev.vsk.vitrail.paint;

import dev.vsk.vitrail.geometry.Box;
import dev.vsk.vitrail.style.Colour;
import dev.vsk.vitrail.style.Font;
import dev.vsk.vitrail.style.Shadow;
import dev.vsk.vitrail.style.Value;

/** Somewhere to draw: the game, an image, or a list in a test. */
public interface Canvas {
    /** Fills a box with a colour or a gradient, corners rounded. */
    void fill(Box box, double radius, Value paint);

    /** Draws a border inside a box, corners rounded. */
    void border(Box box, double radius, Stroke stroke);

    /** Draws the shadow of a box. */
    void shadow(Box box, double radius, Shadow shadow);

    /** Draws words from the top left corner of a box. */
    void words(String words, Box box, Font font, Colour colour);

    /** Draws an image over a box. */
    void picture(String source, Box box);

    /** Hides everything drawn outside this box until the matching release. */
    void clip(Box box);

    /** Ends the last clip. */
    void release();

    /** Makes everything drawn more transparent until the matching restore. */
    void fade(double opacity);

    /** Ends the last fade. */
    void restore();
}
