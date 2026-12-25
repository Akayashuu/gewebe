package io.github.akayashuu.marquetry.raster;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.geometry.Matrix;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.paint.Outline;
import io.github.akayashuu.marquetry.paint.Stroke;
import io.github.akayashuu.marquetry.style.Colour;
import io.github.akayashuu.marquetry.style.Corners;
import io.github.akayashuu.marquetry.style.Font;
import io.github.akayashuu.marquetry.style.Gradient;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.api.Test;

final class ImageCanvasTest {
    private static final Colour RED = new Colour(255, 0, 0, 255);
    private static final Colour BLUE = new Colour(0, 0, 255, 255);

    private final Letters letters =
            new Letters(
                    new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 1),
                    name -> new BufferedImage(4, 2, BufferedImage.TYPE_INT_ARGB));
    private final ImageCanvas canvas = new ImageCanvas(new Size(20, 10), 2, letters);

    @Test
    void theScaleGivesSeveralImagePixelsToOneInterfacePixel() {
        canvas.fill(Outline.square(new Box(0, 0, 5, 5)), RED);

        assertThat(canvas.image().getWidth()).isEqualTo(40);
        assertThat(at(9, 9)).isEqualTo(RED);
        assertThat(at(11, 9).invisible()).isTrue();
    }

    @Test
    void roundCornersLeaveTheCornerEmpty() {
        canvas.fill(new Outline(new Box(0, 0, 10, 10), new Corners(5, 0, 0, 0)), RED);

        assertThat(at(0, 0).invisible()).isTrue();
        assertThat(at(19, 0)).isEqualTo(RED);
    }

    @Test
    void aBendTurnsAroundThePointItKeeps() {
        canvas.bend(Matrix.turn(90).about(10, 5));
        canvas.fill(Outline.square(new Box(6, 4, 8, 2)), RED);
        canvas.straighten();

        assertThat(at(20, 3)).isEqualTo(RED);
        assertThat(at(14, 10).invisible()).isTrue();
    }

    @Test
    void clipsEndInsideEachOther() {
        canvas.clip(new Box(0, 0, 10, 10));
        canvas.clip(new Box(5, 0, 10, 10));
        canvas.release();
        canvas.fill(Outline.square(new Box(0, 0, 20, 10)), RED);
        canvas.release();

        assertThat(at(2, 5)).isEqualTo(RED);
        assertThat(at(30, 5).invisible()).isTrue();
    }

    @Test
    void gradientsGoFromTheFirstColourToTheLast() {
        List<Gradient.Stop> stops = List.of(new Gradient.Stop(RED, 0), new Gradient.Stop(BLUE, 1));
        canvas.fill(
                Outline.square(new Box(0, 0, 20, 10)),
                new Gradient(Gradient.Shape.LINEAR, 90, stops));

        assertThat(at(0, 5).red()).isGreaterThan(240);
        assertThat(at(39, 5).blue()).isGreaterThan(240);
    }

    @Test
    void eachSideOfTheBorderKeepsItsColour() {
        Stroke.Sides sides = new Stroke.Sides(RED, BLUE, RED, BLUE);
        canvas.border(Outline.square(new Box(0, 0, 20, 10)), new Stroke(Edges.all(2), sides));

        assertThat(at(20, 1)).isEqualTo(RED);
        assertThat(at(1, 10)).isEqualTo(BLUE);
        assertThat(at(20, 10).invisible()).isTrue();
    }

    @Test
    void biggerLettersAreWider() {
        Font small = new Font("default", 8, Font.Weight.NORMAL, Font.Slant.UPRIGHT);
        Font big = new Font("default", 16, Font.Weight.NORMAL, Font.Slant.UPRIGHT);

        assertThat(letters.width("oak", big)).isGreaterThan(letters.width("oak", small));
        assertThat(letters.picture("any")).isEqualTo(new Size(4, 2));
    }

    private Colour at(int x, int y) {
        return Colour.unpacked(canvas.image().getRGB(x, y));
    }
}
