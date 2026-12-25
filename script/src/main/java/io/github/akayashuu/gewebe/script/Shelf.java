package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.svg.Svg;
import io.github.akayashuu.gewebe.vector.Easel;
import io.github.akayashuu.gewebe.vector.Layer;
import io.github.akayashuu.gewebe.vector.Sprite;
import io.github.akayashuu.gewebe.view.View;
import java.util.List;
import java.util.Optional;

final class Shelf {
    private static final double LARGEST = 2048;

    record Found(Sprite sprite, Size natural) {
        Matrix unit() {
            return Matrix.grow(
                    natural.width() / sprite.width(), natural.height() / sprite.height());
        }
    }

    private final View view;
    private final Nodes nodes;

    Shelf(View view, Nodes nodes) {
        this.view = view;
        this.nodes = nodes;
    }

    Size size(String source) {
        Measures measures = view.measures();
        return measures.drawing(source).map(Svg::size).orElseGet(() -> measures.picture(source));
    }

    Optional<Found> find(Json source, Size wanted) throws RefusalException {
        String name = source.text();
        if (source instanceof Json.Numeric) {
            if (nodes.node(source.number()) instanceof Element canvas) {
                Easel easel = view.easel(canvas);
                return Optional.of(new Found(easel.seen().flat(), easel.size()));
            }
            return Optional.empty();
        }
        Measures measures = view.measures();
        Optional<Svg> drawing = measures.drawing(name);
        if (drawing.isPresent()) {
            return Optional.of(drawn(drawing.orElseThrow(), wanted));
        }
        return measures.sprite(name)
                .map(sprite -> new Found(sprite, new Size(sprite.width(), sprite.height())));
    }

    private Found drawn(Svg drawing, Size wanted) {
        Size natural = drawing.size();
        double grown =
                Math.max(
                        1,
                        Math.max(
                                wanted.width() / natural.width(),
                                wanted.height() / natural.height()));
        double most = Math.max(natural.width(), natural.height());
        double density = Math.min(LARGEST / most, 2 * grown);
        List<Layer> layers = drawing.layers(natural, density, view.measures()::width);
        Sprite first =
                layers.getFirst() instanceof Layer.Pixels pixels
                        ? pixels.sprite()
                        : new Sprite(1, 1);
        return new Found(first, natural);
    }
}
