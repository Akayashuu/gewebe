package io.github.akayashuu.gewebe.raster;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.paint.Outline;
import io.github.akayashuu.gewebe.paint.Stroke;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Corners;
import io.github.akayashuu.gewebe.style.Font;
import io.github.akayashuu.gewebe.style.Gradient;
import io.github.akayashuu.gewebe.style.Shadows;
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
    void boxesThatMeetBetweenTwoPixelsLeaveNoSeam() {
        canvas.fill(Outline.square(new Box(0, 0, 5.2, 5)), RED);
        canvas.fill(Outline.square(new Box(5.2, 0, 5, 5)), RED);

        assertThat(at(9, 4)).isEqualTo(RED);
        assertThat(at(10, 4)).isEqualTo(RED);
    }

    @Test
    void theThinnestBorderStillShows() {
        canvas.border(Outline.square(new Box(0.1, 0.1, 10, 5)), Stroke.even(0.1, RED));

        assertThat(at(4, 0)).isEqualTo(RED);
        assertThat(at(4, 1).invisible()).isTrue();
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
    void anUprightGradientGoesFromTheFirstColourToTheLast() {
        Gradient blend =
                new Gradient(
                        Gradient.Shape.LINEAR,
                        180,
                        List.of(new Gradient.Stop(RED, 0), new Gradient.Stop(BLUE, 1)));
        canvas.fill(Outline.square(new Box(0, 0, 20, 10)), blend);

        assertThat(at(3, 0).red()).isGreaterThan(240);
        assertThat(at(3, 19).blue()).isGreaterThan(240);
        assertThat(at(3, 10)).isEqualTo(at(37, 10));
    }

    @Test
    void shadowsAreFullUnderTheBoxAndFadeAroundIt() {
        Outline box = Outline.square(new Box(5, 3, 10, 4));
        canvas.shadow(box, new Shadows.Shadow(0, 0, 2, 0, RED));

        assertThat(at(20, 10)).isEqualTo(RED);
        assertThat(at(9, 10).alpha()).isBetween(1, 254);
        assertThat(at(7, 10).invisible()).isTrue();
    }

    @Test
    void thickRoundBordersLeaveTheInsideEmpty() {
        Corners round = new Corners(2, 2, 2, 2);
        canvas.border(new Outline(new Box(0, 0, 20, 10), round), Stroke.even(2, RED));

        assertThat(at(0, 0).alpha()).isLessThan(255);
        assertThat(at(20, 3)).isEqualTo(RED);
        assertThat(at(3, 10)).isEqualTo(RED);
        assertThat(at(4, 10).invisible()).isTrue();
        assertThat(at(20, 16)).isEqualTo(RED);
        assertThat(at(20, 15).invisible()).isTrue();
    }

    @Test
    void clipsEndInsideEachOther() {
        canvas.clip(Outline.square(new Box(0, 0, 10, 10)));
        canvas.clip(Outline.square(new Box(5, 0, 10, 10)));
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
