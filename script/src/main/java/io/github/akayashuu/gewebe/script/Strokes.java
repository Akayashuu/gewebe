package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Font;
import io.github.akayashuu.gewebe.vector.Easel;
import io.github.akayashuu.gewebe.vector.Layer;
import io.github.akayashuu.gewebe.vector.Mode;
import io.github.akayashuu.gewebe.vector.Path;
import io.github.akayashuu.gewebe.vector.Rule;
import io.github.akayashuu.gewebe.vector.Shade;
import io.github.akayashuu.gewebe.vector.Sprite;
import io.github.akayashuu.gewebe.vector.Texture;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

final class Strokes {
    private static final int OPAQUE = 0xFF;
    private static final int ALPHA = 24;

    private final Easel easel;
    private final Shelf shelf;
    private final Inks inks;
    private final Function<String, Font> fonts;
    private final Map<Integer, Clip> clips = new HashMap<>();

    Strokes(Easel easel, Shelf shelf, Function<String, Font> fonts) {
        this.easel = easel;
        this.shelf = shelf;
        this.inks = new Inks(shelf);
        this.fonts = fonts;
    }

    void add(List<Json> all) throws RefusalException {
        Step step = new Step(all);
        switch (step.next().text()) {
            case "fill" -> fill(step);
            case "stroke" -> stroke(step);
            case "wipe" -> wipe(step);
            case "clip" -> clip(step);
            case "text" -> words(step);
            case "image" -> image(step);
            case "put" -> put(step);
            default -> {
                easel.clear();
                clips.clear();
            }
        }
    }

    private static final class Step {
        private final List<Json> all;
        private int at;

        private Step(List<Json> all) {
            this.all = all;
        }

        private Json next() {
            at++;
            return at <= all.size() ? all.get(at - 1) : Json.Literal.NOTHING;
        }

        private double number() {
            return next().number();
        }
    }

    private void fill(Step step) throws RefusalException {
        Path path = Trails.path(step.next());
        Matrix matrix = Trails.matrix(step.next());
        Rule rule = Trails.rule(step.next());
        Json ink = step.next();
        Way way = way(step.next());
        boolean solid = ink.list().isEmpty() && (int) ink.number() >>> ALPHA == OPAQUE;
        if (solid && way.plain() && covers(path)) {
            easel.clear();
        }
        easel.add(way.fill(path, rule, inks.shade(ink, way.grain()).bent(matrix)));
    }

    private void stroke(Step step) throws RefusalException {
        Path path = Trails.path(step.next());
        Matrix matrix = Trails.matrix(step.next());
        var nib = Trails.nib(step.next().list());
        Json ink = step.next();
        Way way = way(step.next());
        if (matrix.surface() != 0) {
            Shade shade = inks.shade(ink, way.grain()).bent(matrix);
            easel.add(way.line(path, matrix, nib, shade));
        }
    }

    private void wipe(Step step) {
        Path path = Trails.path(step.next());
        Clip clip = clips.get((int) step.number());
        if (clip == null && covers(path)) {
            easel.clear();
            return;
        }
        Way way = new Way(1, Mode.WIPE, clip, Texture.Grain.SHARP);
        easel.add(way.everywhere(path, Shade.even(OPAQUE << ALPHA)));
    }

    private void clip(Step step) {
        int name = (int) step.number();
        Clip around = clips.get((int) step.number());
        Path path = Trails.path(step.next());
        clips.put(name, new Clip(path, Trails.rule(step.next()), around));
    }

    private void words(Step step) {
        String text = step.next().text();
        double x = step.number();
        Point start = new Point(x, step.number());
        Font font = fonts.apply(step.next().text());
        Colour colour = Inks.colour(step.next());
        int strong = (int) Math.round(colour.alpha() * step.number());
        Matrix matrix = Trails.matrix(step.next());
        Layer.Look look = new Layer.Look(font, colour.strength(strong), matrix);
        easel.add(surface -> surface.add(new Layer.Words(text, start, look)));
    }

    private void image(Step step) throws RefusalException {
        Json source = step.next();
        Box seen = Trails.box(step.next());
        Box box = Trails.box(step.next());
        Matrix matrix = Trails.matrix(step.next());
        Way way = way(step.next());
        double across = box.width() / seen.width();
        double down = box.height() / seen.height();
        Matrix place =
                Matrix.move(box.x() - seen.x() * across, box.y() - seen.y() * down)
                        .around(Matrix.grow(across, down));
        Optional<Shelf.Found> found = shelf.find(source, box.size());
        if (found.isPresent()) {
            Shelf.Found one = found.orElseThrow();
            Shade shade =
                    new Texture(one.sprite(), Texture.Tiling.EDGE, way.grain())
                            .placed(matrix.around(place).around(one.unit()));
            Path frame = new Path().append(new Path().box(box), matrix);
            easel.add(way.fill(frame, Rule.ALL, shade));
            return;
        }
        Size size = shelf.size(source.text());
        Box whole = place.around(new Box(0, 0, size.width(), size.height()));
        Colour strong = Colour.BLACK.strength((int) Math.round(OPAQUE * way.opacity()));
        Layer.Look look = new Layer.Look(fonts.apply(""), strong, matrix);
        easel.add(surface -> surface.add(new Layer.Image(source.text(), whole, box, look)));
    }

    private void put(Step step) {
        double x = step.number();
        double y = step.number();
        int width = (int) step.number();
        int height = (int) step.number();
        Sprite sprite = Bytes.sprite(new Sprite(width, height), step.next().text());
        Path frame = new Path().box(new Box(x, y, width, height));
        Way wiped = new Way(1, Mode.WIPE, null, Texture.Grain.SHARP);
        easel.add(wiped.everywhere(frame, Shade.even(OPAQUE << ALPHA)));
        Shade shade =
                new Texture(sprite, Texture.Tiling.EDGE, Texture.Grain.SHARP)
                        .placed(Matrix.move(x, y));
        easel.add(new Way(1, Mode.OVER, null, Texture.Grain.SHARP).fill(frame, Rule.ALL, shade));
    }

    private Way way(Json written) {
        Step step = new Step(written.list());
        double opacity = step.number();
        Mode mode = Mode.named(step.next().text());
        Clip clip = clips.get((int) step.number());
        Texture.Grain grain = step.next().yes() ? Texture.Grain.SMOOTH : Texture.Grain.SHARP;
        return new Way(opacity, mode, clip, grain);
    }

    private boolean covers(Path path) {
        Size size = easel.size();
        return Trails.square(path)
                && path.bounds()
                        .shared(new Box(0, 0, size.width(), size.height()))
                        .size()
                        .equals(size);
    }
}
