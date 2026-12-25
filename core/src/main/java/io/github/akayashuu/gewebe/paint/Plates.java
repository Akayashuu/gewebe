package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.style.Font;
import io.github.akayashuu.gewebe.svg.Svg;
import io.github.akayashuu.gewebe.vector.Layer;
import java.util.List;
import java.util.Optional;

final class Plates {
    private static final double ABOVE_LINE = 0.96;
    private static final double TALL = 1.25;
    private static final double OPAQUE = 255;

    private final Canvas canvas;
    private final Measures measures;

    Plates(Canvas canvas, Measures measures) {
        this.canvas = canvas;
        this.measures = measures;
    }

    void picture(String source, Box box) {
        Optional<Svg> drawing = measures.drawing(source);
        if (drawing.isEmpty()) {
            canvas.picture(source, box);
            return;
        }
        List<Layer> layers =
                drawing.orElseThrow().layers(box.size(), canvas.density(), measures::width);
        draw(new Drawings.Drawn(box.size(), layers), box);
    }

    void draw(Drawings.Drawn drawn, Box box) {
        boolean cuts = drawn.layers().size() > 1;
        if (cuts) {
            canvas.clip(Outline.square(box));
        }
        Matrix place =
                Matrix.move(box.x(), box.y())
                        .around(
                                Matrix.grow(
                                        box.width() / Math.max(1, drawn.size().width()),
                                        box.height() / Math.max(1, drawn.size().height())));
        for (Layer layer : drawn.layers()) {
            switch (layer) {
                case Layer.Pixels pixels -> canvas.pixels(pixels.sprite(), box);
                case Layer.Words words -> words(words, place);
                case Layer.Image image -> image(image, place);
            }
        }
        if (cuts) {
            canvas.release();
        }
    }

    private void words(Layer.Words words, Matrix place) {
        Font font = words.look().font();
        Point start = words.start();
        Box box =
                new Box(
                        start.x(),
                        start.y() - font.size() * ABOVE_LINE,
                        measures.width(words.text(), font),
                        font.size() * TALL);
        canvas.bend(place.around(words.look().matrix()));
        canvas.words(words.text(), box, font, words.look().colour());
        canvas.straighten();
    }

    private void image(Layer.Image image, Matrix place) {
        double strong = image.look().colour().alpha() / OPAQUE;
        canvas.bend(place.around(image.look().matrix()));
        if (strong < 1) {
            canvas.fade(strong, image.seen());
        }
        canvas.clip(Outline.square(image.seen()));
        picture(image.source(), image.box());
        canvas.release();
        if (strong < 1) {
            canvas.restore();
        }
        canvas.straighten();
    }
}
