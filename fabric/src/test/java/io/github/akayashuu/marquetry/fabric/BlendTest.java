package io.github.akayashuu.marquetry.fabric;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.paint.Outline;
import io.github.akayashuu.marquetry.style.Colour;
import io.github.akayashuu.marquetry.style.Gradient;
import java.util.List;
import org.junit.jupiter.api.Test;

final class BlendTest {
    private static final Colour RED = new Colour(255, 0, 0, 255);
    private static final Colour BLUE = new Colour(0, 0, 255, 255);
    private static final Box BOX = new Box(10, 20, 100, 40);

    @Test
    void aSharpStopSplitsTheShapeInTwoPlainTiles() {
        Blend blend =
                new Blend(
                        BOX,
                        new Gradient(
                                Gradient.Shape.LINEAR,
                                90,
                                List.of(
                                        new Gradient.Stop(RED, 0),
                                        new Gradient.Stop(RED, 0.25),
                                        new Gradient.Stop(BLUE, 0.25),
                                        new Gradient.Stop(BLUE, 1))));

        List<Blend.Tile> tiles = blend.tiles(Contour.of(Outline.square(BOX), Contour.SHARP));

        assertThat(tiles).hasSize(2);
        assertThat(tiles.getFirst().colours()).containsOnly(RED);
        assertThat(tiles.getLast().colours()).containsOnly(BLUE);
        assertThat(area(tiles.getFirst().points())).isCloseTo(1000, within());
    }

    @Test
    void tilesAlongOneLineCoverTheWholeShape() {
        Blend blend = new Blend(BOX, rainbow(Gradient.Shape.LINEAR));

        List<Blend.Tile> tiles = blend.tiles(Contour.of(Outline.square(BOX), Contour.SHARP));

        assertThat(covered(tiles)).isCloseTo(4000, within());
    }

    @Test
    void tilesAroundOneCenterCoverTheWholeShape() {
        Blend blend = new Blend(BOX, rainbow(Gradient.Shape.RADIAL));

        List<Blend.Tile> tiles = blend.tiles(Contour.of(Outline.square(BOX), Contour.SHARP));

        assertThat(covered(tiles)).isCloseTo(4000, within());
        assertThat(blend.at(new Point(60, 40))).isEqualTo(RED);
    }

    private static Gradient rainbow(Gradient.Shape shape) {
        Colour green = new Colour(0, 255, 0, 255);
        return new Gradient(
                shape,
                135,
                List.of(
                        new Gradient.Stop(RED, 0),
                        new Gradient.Stop(green, 0.3),
                        new Gradient.Stop(BLUE, 1)));
    }

    private static org.assertj.core.data.Offset<Double> within() {
        return org.assertj.core.data.Offset.offset(1.0E-6);
    }

    private static double covered(List<Blend.Tile> tiles) {
        return tiles.stream().mapToDouble(tile -> area(tile.points())).sum();
    }

    private static double area(List<Point> points) {
        double twice = 0;
        for (int at = 0; at < points.size(); at++) {
            Point from = points.get(at);
            Point to = points.get((at + 1) % points.size());
            twice += from.x() * to.y() - to.x() * from.y();
        }
        return Math.abs(twice) / 2;
    }
}
