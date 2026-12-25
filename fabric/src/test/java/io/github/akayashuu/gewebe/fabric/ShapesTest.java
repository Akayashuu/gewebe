package io.github.akayashuu.gewebe.fabric;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.style.Colour;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

final class ShapesTest {
    @Test
    void aRibbonWhoseEdgesMeetHasOnlyRealCorners() {
        List<Point> drawn = new ArrayList<>();
        Mesh mesh = new Mesh((point, colour) -> drawn.add(point));
        List<Point> above = List.of(new Point(0, 2), new Point(2, 0), new Point(4, 2));
        List<Point> below = List.of(new Point(0, 2), new Point(2, 4), new Point(4, 2));
        new Shapes(mesh, Matrix.NONE, 1).ribbon(above, below, Colour.CLEAR);
        assertThat(drawn)
                .isNotEmpty()
                .allMatch(point -> Double.isFinite(point.x()) && Double.isFinite(point.y()));
    }
}
