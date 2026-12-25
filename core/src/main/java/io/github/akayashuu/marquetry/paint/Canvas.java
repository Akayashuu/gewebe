package io.github.akayashuu.marquetry.paint;

import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Matrix;
import io.github.akayashuu.marquetry.style.Colour;
import io.github.akayashuu.marquetry.style.Font;
import io.github.akayashuu.marquetry.style.Paint;
import io.github.akayashuu.marquetry.style.Shadows;

/** Somewhere to draw: the game, an image, or a list in a test. */
public interface Canvas {
    /** Fills a shape with a colour or a gradient. */
    void fill(Outline outline, Paint paint);

    /** Draws a border just inside a shape. */
    void border(Outline outline, Stroke stroke);

    /** Draws the shadow of a shape. */
    void shadow(Outline outline, Shadows.Shadow shadow);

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

    /** Transforms everything drawn until the matching straighten. */
    void bend(Matrix matrix);

    /** Ends the last bend. */
    void straighten();
}
