package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Gradient;
import io.github.akayashuu.gewebe.vector.Fade;
import io.github.akayashuu.gewebe.vector.Shade;
import io.github.akayashuu.gewebe.vector.Texture;
import java.util.List;
import java.util.Optional;

final class Inks {
    private static final int PARTS = 3;

    private final Shelf shelf;

    Inks(Shelf shelf) {
        this.shelf = shelf;
    }

    Shade shade(Json written, Texture.Grain grain) throws RefusalException {
        List<Json> parts = written.list();
        if (parts.isEmpty()) {
            return Shade.even((int) written.number());
        }
        return switch (parts.getFirst().text()) {
            case "line" -> line(parts);
            case "rings" -> rings(parts);
            default -> pattern(parts, grain);
        };
    }

    static Colour colour(Json written) {
        List<Json> parts = written.list();
        boolean blends = parts.size() == PARTS;
        return blends ? stops(parts).at(1.0 / 2) : Colour.unpacked((int) written.number());
    }

    private static Shade line(List<Json> parts) {
        Numbers places = new Numbers(parts.get(1).list());
        return Fade.along(stops(parts), Fade.Past.SAME, places.point(), places.point());
    }

    private static Shade rings(List<Json> parts) {
        Numbers places = new Numbers(parts.get(1).list());
        Fade.Ring from = new Fade.Ring(places.point(), places.next());
        Fade.Ring to = new Fade.Ring(places.point(), places.next());
        return Fade.between(stops(parts), Fade.Past.SAME, from, to);
    }

    private static Gradient stops(List<Json> parts) {
        List<Gradient.Stop> stops =
                parts.getLast().list().stream()
                        .map(stop -> new Numbers(stop.list()))
                        .map(Inks::stop)
                        .toList();
        return new Gradient(Gradient.Shape.LINEAR, 0, stops);
    }

    private static Gradient.Stop stop(Numbers numbers) {
        double at = numbers.next();
        return new Gradient.Stop(Colour.unpacked((int) numbers.next()), at);
    }

    private Shade pattern(List<Json> parts, Texture.Grain grain) throws RefusalException {
        Optional<Shelf.Found> found = shelf.find(parts.get(1), new Size(0, 0));
        Texture.Tiling tiling =
                switch (parts.get(2).text()) {
                    case "repeat-x" -> Texture.Tiling.ACROSS;
                    case "repeat-y" -> Texture.Tiling.DOWN;
                    case "no-repeat" -> Texture.Tiling.NONE;
                    default -> Texture.Tiling.BOTH;
                };
        Matrix matrix = Trails.matrix(parts.getLast());
        return found.map(one ->
                        new Texture(one.sprite(), tiling, grain).placed(matrix.around(one.unit())))
                .orElseGet(() -> Shade.even(0));
    }
}
