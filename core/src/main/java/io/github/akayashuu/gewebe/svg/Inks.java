package io.github.akayashuu.gewebe.svg;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.sheet.Cascade;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Gradient;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.vector.Fade;
import io.github.akayashuu.gewebe.vector.Shade;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

final class Inks {
    private static final int DEEPEST = 8;
    private static final double HALF = 0.5;

    private final Function<String, Optional<Element>> named;
    private final Function<Element, Style> styles;
    private final Size size;

    Inks(Function<String, Optional<Element>> named, Function<Element, Style> styles, Size size) {
        this.named = named;
        this.styles = styles;
        this.size = size;
    }

    Optional<Shade> shade(String source, Box around) {
        return named.apply(source).flatMap(gradient -> shade(gradient, around));
    }

    private Optional<Shade> shade(Element gradient, Box around) {
        List<Element> chain = chain(gradient);
        List<Gradient.Stop> stops = stops(chain);
        if (stops.isEmpty()) {
            return Optional.empty();
        }
        boolean page = written(chain, "gradientunits").filter("userSpaceOnUse"::equals).isPresent();
        Size whole = page ? size : new Size(1, 1);
        Gradient colours = new Gradient(Gradient.Shape.LINEAR, 0, stops);
        Fade.Past past =
                switch (written(chain, "spreadmethod").orElse("")) {
                    case "repeat" -> Fade.Past.AGAIN;
                    case "reflect" -> Fade.Past.BACK;
                    default -> Fade.Past.SAME;
                };
        Source source = new Source(chain, whole);
        Fade fade =
                gradient.tag().equals("radialgradient")
                        ? round(source, colours, past)
                        : Fade.along(
                                colours,
                                past,
                                source.point("x1", "y1", Point.ZERO),
                                source.point("x2", "y2", new Point(whole.width(), 0)));
        Matrix matrix =
                page
                        ? Matrix.NONE
                        : new Matrix(around.width(), 0, 0, around.height(), around.x(), around.y());
        Matrix own = own(chain);
        return Optional.of(fade.bent(matrix.around(own)));
    }

    private static Fade round(Source source, Gradient colours, Fade.Past past) {
        Size whole = source.whole;
        Point middle = new Point(whole.width() / 2, whole.height() / 2);
        Point centre = source.point("cx", "cy", middle);
        Point focus = source.point("fx", "fy", centre);
        double radius = source.length("r", Attributes.Way.BOTH.of(whole), HALF);
        return Fade.between(colours, past, new Fade.Ring(focus, 0), new Fade.Ring(centre, radius));
    }

    private record Source(List<Element> chain, Size whole) {
        double length(String name, double space, double share) {
            for (Element element : chain) {
                if (element.has(name)) {
                    return Attributes.length(element, name, space, space * share);
                }
            }
            return space * share;
        }

        Point point(String across, String down, Point usual) {
            return new Point(
                    length(across, whole.width(), usual.x() / whole.width()),
                    length(down, whole.height(), usual.y() / whole.height()));
        }
    }

    private Matrix own(List<Element> chain) {
        for (Element element : chain) {
            if (element.has("gradienttransform")) {
                return Cascade.matrix(element.attribute("gradienttransform").orElse(""));
            }
        }
        return Matrix.NONE;
    }

    private static Optional<String> written(List<Element> chain, String name) {
        return chain.stream().flatMap(element -> element.attribute(name).stream()).findFirst();
    }

    private List<Element> chain(Element gradient) {
        List<Element> chain = new ArrayList<>(List.of(gradient));
        Optional<Element> next = linked(gradient);
        while (next.isPresent() && chain.size() < DEEPEST) {
            chain.add(next.orElseThrow());
            next = linked(chain.getLast());
        }
        return chain;
    }

    private Optional<Element> linked(Element element) {
        return element.attribute("href").or(() -> element.attribute("xlink:href")).flatMap(named);
    }

    private List<Gradient.Stop> stops(List<Element> chain) {
        List<Gradient.Stop> stops = new ArrayList<>();
        for (Element element : chain) {
            double last = 0;
            for (Element stop : element.elements()) {
                if (stop.tag().equals("stop")) {
                    Style style = styles.apply(stop);
                    Colour colour = style.colour(Property.STOP_COLOR);
                    double strong = Math.clamp(style.amount(Property.STOP_OPACITY), 0, 1);
                    double at = Math.clamp(Attributes.number(stop, "offset", 0), last, 1);
                    int alpha = (int) Math.round(colour.alpha() * strong);
                    stops.add(new Gradient.Stop(colour.strength(alpha), at));
                    last = at;
                }
            }
            if (!stops.isEmpty()) {
                return stops;
            }
        }
        return stops;
    }
}
