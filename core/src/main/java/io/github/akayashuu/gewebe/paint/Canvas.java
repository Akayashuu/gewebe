package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Font;
import io.github.akayashuu.gewebe.style.Paint;
import io.github.akayashuu.gewebe.style.Shadows;
import io.github.akayashuu.gewebe.vector.Sprite;
import java.util.List;

/** Somewhere to draw: the game, an image, or a list in a test. */
public interface Canvas {
    /** Fills a shape with a colour or a gradient. */
    void fill(Outline outline, Paint paint);

    /** Draws a border just inside a shape. */
    void border(Outline outline, Stroke stroke);

    /** Fills the ribbon between two lines of as many points. */
    void ribbon(List<Point> above, List<Point> below, Colour colour);

    /** Draws the shadow of a shape. */
    void shadow(Outline outline, Shadows.Shadow shadow);

    /** Draws words from the top left corner of a box. */
    void words(String words, Box box, Font font, Colour colour);

    /** Draws an image over a box. */
    void picture(String source, Box box);

    /** Draws the pixels of a sprite over a box. */
    void pixels(Sprite sprite, Box box);

    /** How many pixels of the screen one interface pixel covers. */
    double density();

    /** Hides everything drawn outside this shape until the matching release. */
    void clip(Outline outline);

    /** Ends the last clip. */
    void release();

    /**
     * Makes everything drawn in this area more transparent as a whole until the matching restore.
     */
    void fade(double opacity, Box area);

    /** Ends the last fade. */
    void restore();

    /** Transforms everything drawn until the matching straighten. */
    void bend(Matrix matrix);

    /** Ends the last bend. */
    void straighten();
}
