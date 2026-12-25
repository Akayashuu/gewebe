package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.sheet.Cascade;
import io.github.akayashuu.gewebe.sheet.Stylesheet;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Font;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.vector.Written;
import io.github.akayashuu.gewebe.view.View;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

final class CanvasCalls {
    private static final Json NOTHING = Json.Literal.NOTHING;
    private static final Colour STRANGE = new Colour(1, 2, 3, 4);
    private static final String STRANGE_COLOUR = "color: #01020304; color: ";
    private static final String STRANGE_FONT = "font: 1.2345px none; font: ";
    private static final String STRANGE_FAMILY = "none";
    private static final int MOST_PIXELS = 4096;
    private static final int MOST_FONTS = 256;

    private final View view;
    private final Shelf shelf;
    private final Map<String, Font> fonts = new HashMap<>();
    private final Map<Element, Strokes> canvases = new WeakHashMap<>();

    CanvasCalls(View view, Nodes nodes) {
        this.view = view;
        this.shelf = new Shelf(view, nodes);
    }

    Map<String, Call> all() {
        Map<String, Call> all = new HashMap<>();
        all.put(
                "paint",
                given -> {
                    Strokes strokes = strokes(given.element(0));
                    for (Json step : given.at(1).list()) {
                        strokes.add(step.list());
                    }
                    return NOTHING;
                });
        all.put("pixels", this::pixels);
        all.put("colour", given -> colour(given.text(0)));
        all.put(
                "font",
                given -> {
                    Font font = font(given.text(0));
                    return font.family().equals(STRANGE_FAMILY)
                            ? NOTHING
                            : Json.of(List.of(Json.of(font.size())));
                });
        all.put(
                "wide",
                given -> Json.of(view.measures().width(given.text(1), font(given.text(0)))));
        reading(all);
        return all;
    }

    private void reading(Map<String, Call> all) {
        all.put("trail", given -> Trails.written(Written.path(given.text(0))));
        all.put(
                "within",
                given -> {
                    int rank = 1;
                    Point place = new Point(given.number(rank++), given.number(rank++));
                    return Json.of(
                            Trails.within(
                                    Trails.path(given.at(0)), place, Trails.rule(given.at(rank))));
                });
        all.put(
                "picture",
                given -> {
                    Size size = shelf.size(given.text(0));
                    return Json.of(List.of(Json.of(size.width()), Json.of(size.height())));
                });
    }

    private Strokes strokes(Element canvas) {
        return canvases.computeIfAbsent(
                canvas, one -> new Strokes(view.easel(one), shelf, this::font));
    }

    private Json pixels(Call.Given given) throws RefusalException {
        int rank = 1;
        Bytes.Part part =
                new Bytes.Part(
                        (int) given.number(rank++),
                        (int) given.number(rank++),
                        (int) given.number(rank++),
                        (int) given.number(rank));
        boolean fits =
                Math.min(part.width(), part.height()) > 0
                        && Math.max(part.width(), part.height()) <= MOST_PIXELS;
        if (!fits) {
            throw new RefusalException("these pixels cannot be read");
        }
        return Json.of(Bytes.written(view.easel(given.element(0)).seen(), part));
    }

    private static Json colour(String written) {
        Colour colour = styled(STRANGE_COLOUR + written).colour(Property.COLOR);
        return colour.equals(STRANGE) ? NOTHING : Json.of(colour.packed());
    }

    private Font font(String written) {
        if (fonts.size() > MOST_FONTS) {
            fonts.clear();
        }
        return fonts.computeIfAbsent(written, one -> styled(STRANGE_FONT + one).font());
    }

    private static Style styled(String declarations) {
        Element element = Element.of("i").set("style", declarations);
        try {
            Cascade cascade = new Cascade(Stylesheet.parse(""), List.of(), new Size(1, 1));
            return Objects.requireNonNull(cascade.styles(element).styles().get(element));
        } catch (SyntaxException wrong) {
            throw new IllegalStateException(wrong);
        }
    }
}
